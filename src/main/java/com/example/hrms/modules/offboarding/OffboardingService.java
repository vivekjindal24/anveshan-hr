package com.example.hrms.modules.offboarding;

import com.example.hrms.auth.User;
import com.example.hrms.auth.UserRepository;
import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.leave.LeaveBalance;
import com.example.hrms.modules.leave.LeaveBalanceRepository;
import com.example.hrms.modules.workflow.ApprovalTask;
import com.example.hrms.modules.workflow.ApprovalTaskRepository;
import com.example.hrms.modules.workflow.WorkflowService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class OffboardingService {

    private static final String MODULE = "offboarding";
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final ResignationRequestRepository resignationRepository;
    private final ClearanceItemRepository clearanceRepository;
    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final ApprovalTaskRepository approvalTaskRepository;
    private final WorkflowService workflowService;

    public OffboardingService(ResignationRequestRepository resignationRepository,
                              ClearanceItemRepository clearanceRepository,
                              EmployeeRepository employeeRepository,
                              UserRepository userRepository,
                              LeaveBalanceRepository leaveBalanceRepository,
                              ApprovalTaskRepository approvalTaskRepository,
                              WorkflowService workflowService) {
        this.resignationRepository = resignationRepository;
        this.clearanceRepository = clearanceRepository;
        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.approvalTaskRepository = approvalTaskRepository;
        this.workflowService = workflowService;
    }

    @Transactional
    public ResignationRequest submit(ResignationRequest request) {
        if (request == null || request.getEmployeeId() == null) {
            throw new ApiException("Choose an employee before submitting a resignation");
        }
        String tenant = TenantContext.currentTenant();
        Employee employee = employee(tenant, request.getEmployeeId());
        if (!"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new ApiException("Only active employees can submit a resignation");
        }
        if (resignationRepository.findByTenantIdAndEmployeeIdAndStatus(tenant, employee.getId(), "PENDING").isPresent()) {
            throw new ApiException("This employee already has a pending resignation request");
        }
        if (request.getResignationDate() == null) {
            request.setResignationDate(LocalDate.now());
        }
        if (request.getLastWorkingDate() == null || request.getLastWorkingDate().isBefore(request.getResignationDate())) {
            throw new ApiException("Last working date must be on or after the resignation date");
        }
        int noticeDays = request.getNoticePeriodDays() == null
                ? (int) ChronoUnit.DAYS.between(request.getResignationDate(), request.getLastWorkingDate()) + 1
                : request.getNoticePeriodDays();
        if (noticeDays < 1) {
            throw new ApiException("Notice period must be at least one day");
        }
        request.setId(null);
        request.setTenantId(tenant);
        request.setEmployeeId(employee.getId());
        request.setManagerId(employee.getManagerId());
        request.setNoticePeriodDays(noticeDays);
        request.setStatus("PENDING");
        request.setApproverId(null);
        request.setActionedAt(null);
        request.setRemarks(null);
        request.setLastSalary(nullToZero(employee.getBasicSalary()).add(nullToZero(employee.getAllowances())));
        ResignationRequest saved = resignationRepository.save(request);
        seedClearance(tenant, saved);
        createApprovalTask(tenant, saved, employee);
        return saved;
    }

    @Transactional
    public ResignationRequest approve(Long id, Long approverId, String remarks) {
        ResignationRequest request = require(id);
        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Only pending resignations can be approved");
        }
        request.setStatus("APPROVED");
        request.setApproverId(approverId);
        request.setRemarks(remarks);
        request.setActionedAt(LocalDateTime.now());
        ResignationRequest saved = resignationRepository.save(request);
        actionTask(saved, "APPROVE", approverId, remarks);
        return saved;
    }

    @Transactional
    public ResignationRequest reject(Long id, Long approverId, String remarks) {
        ResignationRequest request = require(id);
        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Only pending resignations can be rejected");
        }
        request.setStatus("REJECTED");
        request.setApproverId(approverId);
        request.setRemarks(remarks);
        request.setActionedAt(LocalDateTime.now());
        ResignationRequest saved = resignationRepository.save(request);
        actionTask(saved, "REJECT", approverId, remarks);
        return saved;
    }

    @Transactional
    public ResignationRequest withdraw(Long id, String remarks) {
        ResignationRequest request = require(id);
        if (!"PENDING".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Only pending resignations can be withdrawn");
        }
        request.setStatus("WITHDRAWN");
        request.setRemarks(remarks == null || remarks.trim().isEmpty() ? "Withdrawn by employee" : remarks);
        request.setActionedAt(LocalDateTime.now());
        ResignationRequest saved = resignationRepository.save(request);
        actionTask(saved, "REJECT", request.getApproverId(), request.getRemarks());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ResignationRequest> byEmployee(Long employeeId) {
        return resignationRepository.findByTenantIdAndEmployeeId(TenantContext.currentTenant(), employeeId);
    }

    @Transactional(readOnly = true)
    public List<ResignationRequest> byStatus(String status) {
        String tenant = TenantContext.currentTenant();
        if (status == null || status.trim().isEmpty() || "ALL".equalsIgnoreCase(status)) {
            return resignationRepository.findByTenantId(tenant);
        }
        return resignationRepository.findByTenantIdAndStatus(tenant, status.trim().toUpperCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public List<ClearanceItem> clearanceItems(Long id) {
        ResignationRequest request = require(id);
        return clearanceRepository.findByTenantIdAndResignationIdOrderBySequence(request.getTenantId(), request.getId());
    }

    @Transactional
    public ClearanceItem completeClearanceItem(Long id, Long itemId, String remarks) {
        ResignationRequest request = require(id);
        if (!Arrays.asList("APPROVED", "CLEARANCE_IN_PROGRESS").contains(request.getStatus())) {
            throw new ApiException("Resignation must be approved before clearance can be completed");
        }
        ClearanceItem item = clearanceItem(request, itemId);
        if ("DONE".equalsIgnoreCase(item.getStatus())) {
            throw new ApiException("Clearance item is already complete");
        }
        item.setStatus("DONE");
        item.setRemarks(remarks);
        item.setCompletedAt(LocalDateTime.now());
        ClearanceItem saved = clearanceRepository.save(item);
        if (clearanceRepository.countByTenantIdAndResignationIdAndStatus(request.getTenantId(), request.getId(), "PENDING") == 0) {
            request.setStatus("CLEARANCE_COMPLETE");
            resignationRepository.save(request);
        } else if (!"CLEARANCE_IN_PROGRESS".equals(request.getStatus())) {
            request.setStatus("CLEARANCE_IN_PROGRESS");
            resignationRepository.save(request);
        }
        return saved;
    }

    @Transactional
    public ClearanceItem reopenClearanceItem(Long id, Long itemId, String remarks) {
        ResignationRequest request = require(id);
        if (!Arrays.asList("APPROVED", "CLEARANCE_IN_PROGRESS", "CLEARANCE_COMPLETE").contains(request.getStatus())) {
            throw new ApiException("This resignation cannot be reopened for clearance");
        }
        ClearanceItem item = clearanceItem(request, itemId);
        if ("PENDING".equalsIgnoreCase(item.getStatus())) {
            throw new ApiException("Clearance item is already pending");
        }
        item.setStatus("PENDING");
        item.setRemarks(remarks);
        item.setCompletedAt(null);
        ClearanceItem saved = clearanceRepository.save(item);
        if ("CLEARANCE_COMPLETE".equals(request.getStatus())) {
            request.setStatus("CLEARANCE_IN_PROGRESS");
            resignationRepository.save(request);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> settlementPreview(Long id) {
        ResignationRequest request = require(id);
        Employee employee = employee(request.getTenantId(), request.getEmployeeId());
        LocalDate joiningDate = employee.getDateOfJoining() == null
                ? request.getResignationDate().minusYears(1)
                : employee.getDateOfJoining();
        long completedYears = Math.max(0, ChronoUnit.YEARS.between(joiningDate, request.getLastWorkingDate()));
        BigDecimal monthlySalary = nullToZero(employee.getBasicSalary()).add(nullToZero(employee.getAllowances()));
        BigDecimal gratuity = completedYears >= 5
                ? monthlySalary.divide(BigDecimal.valueOf(26), 2, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(15)).multiply(BigDecimal.valueOf(completedYears)).setScale(2, RoundingMode.HALF_UP)
                : ZERO;
        BigDecimal leaveDays = ZERO;
        for (LeaveBalance balance : leaveBalanceRepository.findByTenantIdAndEmployeeIdAndYear(
                request.getTenantId(), employee.getId(), request.getLastWorkingDate().getYear())) {
            BigDecimal available = balance.available();
            if (available.compareTo(ZERO) > 0) {
                leaveDays = leaveDays.add(available);
            }
        }
        BigDecimal dailySalary = monthlySalary.divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP);
        BigDecimal leaveEncashment = leaveDays.multiply(dailySalary).setScale(2, RoundingMode.HALF_UP);
        long actualNoticeDays = ChronoUnit.DAYS.between(request.getResignationDate(), request.getLastWorkingDate()) + 1;
        long shortfallDays = request.getNoticePeriodDays() == null || actualNoticeDays >= request.getNoticePeriodDays()
                ? 0
                : request.getNoticePeriodDays() - actualNoticeDays;
        BigDecimal noticePayRecovery = dailySalary.multiply(BigDecimal.valueOf(shortfallDays)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal netPayable = gratuity.add(leaveEncashment).subtract(noticePayRecovery).max(ZERO);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("resignationId", request.getId());
        result.put("employeeId", employee.getId());
        result.put("employeeCode", employee.getEmployeeCode());
        result.put("lastSalary", monthlySalary);
        result.put("joiningDate", joiningDate);
        result.put("lastWorkingDate", request.getLastWorkingDate());
        result.put("completedYears", completedYears);
        result.put("gratuityEligible", completedYears >= 5);
        result.put("gratuity", gratuity);
        result.put("leaveBalanceDays", leaveDays);
        result.put("leaveEncashment", leaveEncashment);
        result.put("noticeShortfallDays", shortfallDays);
        result.put("noticePayRecovery", noticePayRecovery);
        result.put("estimatedNetPayable", netPayable);
        return result;
    }

    @Transactional
    public ResignationRequest settle(Long id, Map<String, Object> body) {
        ResignationRequest request = require(id);
        if (!"CLEARANCE_COMPLETE".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Clearance must be complete before final settlement");
        }
        Map<String, Object> preview = settlementPreview(id);
        Map<String, Object> payload = body == null ? new LinkedHashMap<String, Object>() : body;
        request.setGratuity(payload.containsKey("gratuity")
                ? decimal(payload, "gratuity")
                : (BigDecimal) preview.get("gratuity"));
        request.setLeaveEncashment(payload.containsKey("leaveEncashment")
                ? decimal(payload, "leaveEncashment")
                : (BigDecimal) preview.get("leaveEncashment"));
        request.setNoticePayRecovery(payload.containsKey("noticePayRecovery")
                ? decimal(payload, "noticePayRecovery")
                : (BigDecimal) preview.get("noticePayRecovery"));
        request.setOtherDeductions(decimal(payload, "otherDeductions"));
        request.setLastSalary(payload.containsKey("lastSalary")
                ? decimal(payload, "lastSalary")
                : (BigDecimal) preview.get("lastSalary"));
        request.setNetPayable(request.getGratuity()
                .add(request.getLeaveEncashment())
                .subtract(request.getNoticePayRecovery())
                .subtract(request.getOtherDeductions())
                .max(ZERO)
                .setScale(2, RoundingMode.HALF_UP));
        request.setSettlementRemarks(text(payload.get("remarks")));
        request.setStatus("SETTLED");
        request.setSettledAt(LocalDateTime.now());
        return resignationRepository.save(request);
    }

    @Transactional
    public ResignationRequest complete(Long id) {
        ResignationRequest request = require(id);
        if (!"SETTLED".equalsIgnoreCase(request.getStatus())) {
            throw new ApiException("Final settlement must be released before offboarding can be completed");
        }
        request.setStatus("COMPLETED");
        request.setCompletedAt(LocalDateTime.now());
        ResignationRequest saved = resignationRepository.save(request);
        Employee employee = employee(request.getTenantId(), request.getEmployeeId());
        employee.setStatus("EXITED");
        employeeRepository.save(employee);
        if (employee.getEmployeeCode() != null) {
            User user = userRepository.findByTenantIdAndEmployeeCode(request.getTenantId(), employee.getEmployeeCode()).orElse(null);
            if (user != null) {
                user.setStatus("INACTIVE");
                userRepository.save(user);
            }
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary() {
        String tenant = TenantContext.currentTenant();
        String[] statuses = {"PENDING", "APPROVED", "CLEARANCE_IN_PROGRESS", "CLEARANCE_COMPLETE", "SETTLED", "COMPLETED", "REJECTED", "WITHDRAWN"};
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String status : statuses) {
            counts.put(status, 0L);
        }
        List<ResignationRequest> requests = resignationRepository.findByTenantId(tenant);
        for (ResignationRequest request : requests) {
            String status = request.getStatus();
            if (counts.containsKey(status)) {
                counts.put(status, counts.get(status) + 1);
            }
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", requests.size());
        for (String status : statuses) {
            result.put(status.toLowerCase(Locale.ROOT), counts.get(status));
        }
        result.put("active", counts.get("APPROVED") + counts.get("CLEARANCE_IN_PROGRESS")
                + counts.get("CLEARANCE_COMPLETE") + counts.get("SETTLED"));
        result.put("pendingApprovals", counts.get("PENDING"));
        return result;
    }

    @Transactional(readOnly = true)
    public ResignationRequest require(Long id) {
        ResignationRequest request = resignationRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Resignation request not found"));
        if (!TenantContext.currentTenant().equals(request.getTenantId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Resignation request not found");
        }
        return request;
    }

    private void seedClearance(String tenant, ResignationRequest request) {
        if (clearanceRepository.countByTenantIdAndResignationId(tenant, request.getId()) > 0) {
            return;
        }
        String[][] templates = {
                {"Resignation acknowledgement", "HR"},
                {"Manager handover", "Manager"},
                {"Asset return", "IT"},
                {"Access revocation", "IT"},
                {"Leave and attendance closure", "HR"},
                {"Final salary and gratuity", "Payroll"},
                {"Exit interview", "HR"},
                {"Alumni and records update", "HR"}
        };
        for (int index = 0; index < templates.length; index++) {
            ClearanceItem item = new ClearanceItem();
            item.setTenantId(tenant);
            item.setResignationId(request.getId());
            item.setEmployeeId(request.getEmployeeId());
            item.setSequence(index + 1);
            item.setTitle(templates[index][0]);
            item.setOwnerName(templates[index][1]);
            item.setStatus("PENDING");
            long offset = (templates.length - index - 1) * 3L + 1L;
            item.setDueDate(later(request.getResignationDate(), request.getLastWorkingDate().minusDays(offset)));
            clearanceRepository.save(item);
        }
    }

    private void createApprovalTask(String tenant, ResignationRequest request, Employee employee) {
        ApprovalTask task = new ApprovalTask();
        task.setTenantId(tenant);
        task.setTitle("Resignation approval - " + (employee.getEmployeeCode() == null ? employee.getId() : employee.getEmployeeCode()));
        task.setModule(MODULE);
        task.setReferenceId(request.getId());
        task.setRequesterId(employee.getId());
        task.setAssigneeId(employee.getManagerId());
        task.setStatus("PENDING");
        task.setDueDate(request.getResignationDate().plusDays(2).atStartOfDay());
        task.setPriority(2);
        workflowService.create(task);
    }

    private void actionTask(ResignationRequest request, String action, Long approverId, String remarks) {
        List<ApprovalTask> tasks = approvalTaskRepository.findByTenantIdAndModuleAndReferenceId(
                request.getTenantId(), MODULE, request.getId());
        if (!tasks.isEmpty()) {
            workflowService.action(tasks.get(0).getId(), action, approverId, remarks);
        }
    }

    private ClearanceItem clearanceItem(ResignationRequest request, Long itemId) {
        return clearanceRepository.findByTenantIdAndResignationIdAndId(request.getTenantId(), request.getId(), itemId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Clearance item not found"));
    }

    private Employee employee(String tenant, Long employeeId) {
        return employeeRepository.findByTenantIdAndId(tenant, employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private LocalDate later(LocalDate first, LocalDate second) {
        return first.isAfter(second) ? first : second;
    }

    private BigDecimal decimal(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
        if (value == null || "".equals(value)) {
            return ZERO;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue()).setScale(2, RoundingMode.HALF_UP);
        }
        try {
            return new BigDecimal(String.valueOf(value)).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException exception) {
            throw new ApiException(key + " must be a number");
        }
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    private String text(Object value) {
        return value == null ? null : String.valueOf(value).trim();
    }
}
