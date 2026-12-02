package com.example.hrms.modules.analytics;

import com.example.hrms.common.TenantContext;
import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.ess.HelpdeskTicketRepository;
import com.example.hrms.modules.leave.LeaveRequestRepository;
import com.example.hrms.modules.attendance.AttendanceRecordRepository;
import com.example.hrms.modules.organization.OrgUnit;
import com.example.hrms.modules.organization.OrgUnitRepository;
import com.example.hrms.modules.payroll.PayrollRunRepository;
import com.example.hrms.modules.workflow.ApprovalTaskRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final EmployeeRepository employeeRepository;
    private final OrgUnitRepository orgUnitRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final HelpdeskTicketRepository ticketRepository;
    private final ApprovalTaskRepository approvalTaskRepository;
    private final GenericRecordRepository recordRepository;

    public AnalyticsController(EmployeeRepository employeeRepository,
                               OrgUnitRepository orgUnitRepository,
                               LeaveRequestRepository leaveRequestRepository,
                               AttendanceRecordRepository attendanceRecordRepository,
                               PayrollRunRepository payrollRunRepository,
                               HelpdeskTicketRepository ticketRepository,
                               ApprovalTaskRepository approvalTaskRepository,
                               GenericRecordRepository recordRepository) {
        this.employeeRepository = employeeRepository;
        this.orgUnitRepository = orgUnitRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.payrollRunRepository = payrollRunRepository;
        this.ticketRepository = ticketRepository;
        this.approvalTaskRepository = approvalTaskRepository;
        this.recordRepository = recordRepository;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        String tenant = TenantContext.currentTenant();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalEmployees", employeeRepository.countByTenantId(tenant));
        result.put("activeEmployees", employeeRepository.countByTenantIdAndStatus(tenant, "ACTIVE"));
        result.put("pendingLeaves", leaveRequestRepository.countByTenantIdAndStatus(tenant, "PENDING"));
        result.put("approvedLeaves", leaveRequestRepository.countByTenantIdAndStatus(tenant, "APPROVED"));
        result.put("todayAttendance", attendanceRecordRepository
                .findByTenantIdAndAttendanceDateBetween(tenant, LocalDate.now(), LocalDate.now()).size());
        result.put("openTickets", ticketRepository.countByTenantIdAndStatus(tenant, "OPEN"));
        result.put("pendingApprovals", approvalTaskRepository.countByTenantIdAndStatus(tenant, "PENDING"));
        result.put("payrollRuns", payrollRunRepository.countByTenantId(tenant));
        result.put("genericRecords", recordRepository.countByTenantId(tenant));
        return result;
    }

    @GetMapping("/headcount-by-department")
    public Map<String, Long> headcountByDepartment() {
        String tenant = TenantContext.currentTenant();
        Map<Long, String> names = orgUnitRepository.findByTenantIdAndTypeAndStatus(tenant, "DEPARTMENT", "ACTIVE")
                .stream().collect(Collectors.toMap(OrgUnit::getId, OrgUnit::getName, (a, b) -> a));
        List<Employee> employees = employeeRepository.findByTenantIdAndStatus(
                tenant, "ACTIVE", PageRequest.of(0, 10000)).getContent();
        Map<String, Long> counts = employees.stream().collect(Collectors.groupingBy(
                employee -> names.getOrDefault(employee.getDepartmentId(), "UNASSIGNED"), Collectors.counting()));
        return counts;
    }

    @GetMapping("/leave-status")
    public Map<String, Long> leaveStatus() {
        String tenant = TenantContext.currentTenant();
        Map<String, Long> result = new LinkedHashMap<>();
        for (String status : new String[]{"PENDING", "APPROVED", "REJECTED", "CANCELLED"}) {
            result.put(status, leaveRequestRepository.countByTenantIdAndStatus(tenant, status));
        }
        return result;
    }

    @GetMapping("/modules")
    public Map<String, Long> recordsByModule() {
        return recordRepository.countByTenantIdAndModule(TenantContext.currentTenant()).stream()
                .collect(Collectors.toMap(row -> String.valueOf(row[0]), row -> ((Number) row[1]).longValue()));
    }
}
