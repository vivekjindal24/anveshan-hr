package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.platform.AuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OnboardingService {

    private final OnboardingCaseRepository caseRepository;
    private final OnboardingTaskRepository taskRepository;
    private final EmployeeRepository employeeRepository;
    private final OfferRepository offerRepository;
    private final AuditService auditService;

    public OnboardingService(OnboardingCaseRepository caseRepository,
                             OnboardingTaskRepository taskRepository,
                             EmployeeRepository employeeRepository,
                             OfferRepository offerRepository,
                             AuditService auditService) {
        this.caseRepository = caseRepository;
        this.taskRepository = taskRepository;
        this.employeeRepository = employeeRepository;
        this.offerRepository = offerRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> list(Pageable pageable) {
        return caseRepository.findByTenantId(tenant(), pageable).map(this::view);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(UUID publicId) {
        OnboardingCase onboardingCase = requireCase(publicId);
        Map<String, Object> view = view(onboardingCase);
        view.put("tasks", taskRepository
                .findByTenantIdAndOnboardingCaseIdOrderByDueDateAsc(tenant(), onboardingCase.getId())
                .stream().map(this::taskView).toList());
        return view;
    }

    @Transactional
    public Map<String, Object> completeTask(UUID taskPublicId, String remarks) {
        OnboardingTask task = taskRepository.findByTenantIdAndPublicId(tenant(), taskPublicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Onboarding task not found"));
        if ("COMPLETED".equals(task.getStatus())) {
            return taskView(task);
        }
        task.setStatus("COMPLETED");
        task.setCompletedAt(LocalDateTime.now());
        task.setRemarks(remarks);
        task = taskRepository.save(task);
        auditService.record("onboarding.task.complete", "ONBOARDING_TASK", task.getPublicId().toString(),
                "SUCCESS", Map.of());
        return taskView(task);
    }

    @Transactional
    public Map<String, Object> completeCase(UUID publicId) {
        OnboardingCase onboardingCase = requireCase(publicId);
        if ("COMPLETED".equals(onboardingCase.getStatus())) {
            return view(onboardingCase);
        }
        long pending = taskRepository.countByTenantIdAndOnboardingCaseIdAndStatus(
                tenant(), onboardingCase.getId(), "PENDING");
        if (pending > 0) {
            throw new ApiException("All onboarding tasks must be completed first");
        }
        onboardingCase.setStatus("COMPLETED");
        onboardingCase.setCompletedAt(LocalDateTime.now());
        onboardingCase = caseRepository.save(onboardingCase);
        Employee employee = employeeRepository.findById(onboardingCase.getEmployeeId())
                .filter(item -> tenant().equals(item.getTenantId()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        employee.setStatus("ACTIVE");
        if (employee.getDateOfConfirmation() == null) {
            employee.setDateOfConfirmation(LocalDate.now());
        }
        employeeRepository.save(employee);
        auditService.record("onboarding.complete", "ONBOARDING_CASE", onboardingCase.getPublicId().toString(),
                "SUCCESS", Map.of("employeeId", employee.getPublicId().toString()));
        return view(onboardingCase);
    }

    public Map<String, Object> view(OnboardingCase onboardingCase) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", onboardingCase.getPublicId());
        view.put("status", onboardingCase.getStatus());
        view.put("startDate", onboardingCase.getStartDate());
        view.put("targetCompletionDate", onboardingCase.getTargetCompletionDate());
        view.put("completedAt", onboardingCase.getCompletedAt());
        view.put("employeeId", onboardingCase.getEmployeeId() == null ? null
                : employeeRepository.findById(onboardingCase.getEmployeeId())
                .map(Employee::getPublicId).orElse(null));
        view.put("offerId", onboardingCase.getOfferId() == null ? null
                : offerRepository.findById(onboardingCase.getOfferId())
                .map(Offer::getPublicId).orElse(null));
        long total = taskRepository.findByTenantIdAndOnboardingCaseIdOrderByDueDateAsc(
                tenant(), onboardingCase.getId()).size();
        long completed = taskRepository.countByTenantIdAndOnboardingCaseIdAndStatus(
                tenant(), onboardingCase.getId(), "COMPLETED");
        view.put("taskCount", total);
        view.put("completedTaskCount", completed);
        return view;
    }

    public Map<String, Object> taskView(OnboardingTask task) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", task.getPublicId());
        view.put("title", task.getTitle());
        view.put("assigneeType", task.getAssigneeType());
        view.put("assigneeId", task.getAssigneeId());
        view.put("status", task.getStatus());
        view.put("dueDate", task.getDueDate());
        view.put("completedAt", task.getCompletedAt());
        view.put("remarks", task.getRemarks());
        return view;
    }

    private OnboardingCase requireCase(UUID publicId) {
        return caseRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Onboarding case not found"));
    }

    private String tenant() {
        return TenantContext.currentTenant();
    }
}
