package com.example.hrms.modules.workflow;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class WorkflowService {

    private final ApprovalTaskRepository repository;
    private final WorkflowDefinitionRepository definitionRepository;
    private final WorkflowInstanceRepository instanceRepository;

    public WorkflowService(ApprovalTaskRepository repository,
                           WorkflowDefinitionRepository definitionRepository,
                           WorkflowInstanceRepository instanceRepository) {
        this.repository = repository;
        this.definitionRepository = definitionRepository;
        this.instanceRepository = instanceRepository;
    }

    @Transactional
    public ApprovalTask create(ApprovalTask task) {
        task.setStatus("PENDING");
        return repository.save(task);
    }

    @Transactional
    public ApprovalTask action(Long id, String action, Long assigneeId, String remarks) {
        ApprovalTask task = require(id);
        if (!"PENDING".equalsIgnoreCase(task.getStatus())) {
            throw new ApiException("Task is already " + task.getStatus());
        }
        if ("APPROVE".equalsIgnoreCase(action)) {
            task.setStatus("APPROVED");
        } else if ("REJECT".equalsIgnoreCase(action)) {
            task.setStatus("REJECTED");
        } else {
            throw new ApiException("Unsupported workflow action: " + action);
        }
        if (assigneeId != null) {
            task.setAssigneeId(assigneeId);
        }
        task.setRemarks(remarks);
        task.setActionedAt(LocalDateTime.now());
        return repository.save(task);
    }

    @Transactional
    public ApprovalTask reassign(Long id, Long newAssigneeId) {
        ApprovalTask task = require(id);
        task.setAssigneeId(newAssigneeId);
        return repository.save(task);
    }

    @Transactional(readOnly = true)
    public ApprovalTask require(Long id) {
        ApprovalTask task = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Approval task not found"));
        if (!TenantContext.currentTenant().equals(task.getTenantId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Approval task not found");
        }
        return task;
    }

    @Transactional(readOnly = true)
    public List<ApprovalTask> forEmployee(Long employeeId) {
        return repository.findByTenantIdAndReferenceId(TenantContext.currentTenant(), employeeId);
    }

    @Transactional
    public WorkflowInstance startOfferApproval(Long offerId, String title, String startedBy, Long requesterId) {
        String tenant = TenantContext.currentTenant();
        WorkflowInstance existing = instanceRepository
                .findFirstByTenantIdAndBusinessTypeAndBusinessIdOrderByStartedAtDesc(tenant, "OFFER", offerId)
                .orElse(null);
        if (existing != null && "PENDING".equals(existing.getStatus())) {
            return existing;
        }
        WorkflowDefinition definition = definitionRepository
                .findFirstByTenantIdAndWorkflowKeyAndStatusOrderByWorkflowVersionDesc(
                        tenant, "OFFER_APPROVAL", "PUBLISHED")
                .orElse(null);
        List<Map<String, Object>> steps = steps(definition);
        if (steps.isEmpty()) {
            steps = List.of(Map.of("key", "HR_APPROVAL", "assigneeRole", "ROLE_HR"));
        }
        WorkflowInstance instance = new WorkflowInstance();
        instance.setTenantId(tenant);
        instance.setWorkflowKey("OFFER_APPROVAL");
        instance.setWorkflowVersion(definition == null ? 1 : definition.getWorkflowVersion());
        instance.setBusinessType("OFFER");
        instance.setBusinessId(offerId);
        instance.setStatus("PENDING");
        instance.setCurrentStep(string(steps.get(0).get("key")));
        instance.setStartedBy(startedBy);
        instance = instanceRepository.save(instance);
        createTask(instance, steps.get(0), title, requesterId);
        return instance;
    }

    @Transactional
    public ApprovalTask decideForBusiness(String businessType, Long businessId, String action,
                                          String username, Set<String> roles, String remarks) {
        String tenant = TenantContext.currentTenant();
        WorkflowInstance instance = instanceRepository
                .findFirstByTenantIdAndBusinessTypeAndBusinessIdOrderByStartedAtDesc(tenant, businessType, businessId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Workflow instance not found"));
        if (!"PENDING".equals(instance.getStatus())) {
            throw new ApiException("Workflow is already " + instance.getStatus());
        }
        List<ApprovalTask> pending = repository.findByTenantIdAndWorkflowInstanceIdAndStatus(
                tenant, instance.getId(), "PENDING");
        ApprovalTask task = pending.stream()
                .filter(candidate -> instance.getCurrentStep() == null
                        || instance.getCurrentStep().equals(candidate.getStepKey()))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Pending approval task not found"));
        boolean admin = roles.contains("ROLE_ADMIN");
        if (!admin && (task.getAssigneeRole() == null || !roles.contains(task.getAssigneeRole()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not the assigned approver for this step");
        }
        task.setActionedAt(LocalDateTime.now());
        task.setRemarks(remarks);
        if ("REJECT".equalsIgnoreCase(action)) {
            task.setStatus("REJECTED");
            instance.setStatus("REJECTED");
            instance.setCompletedAt(LocalDateTime.now());
        } else if ("APPROVE".equalsIgnoreCase(action)) {
            task.setStatus("APPROVED");
            WorkflowDefinition definition = definitionRepository
                    .findFirstByTenantIdAndWorkflowKeyAndStatusOrderByWorkflowVersionDesc(
                            tenant, instance.getWorkflowKey(), "PUBLISHED")
                    .orElse(null);
            Map<String, Object> next = nextStep(steps(definition), instance.getCurrentStep());
            if (next == null) {
                instance.setStatus("APPROVED");
                instance.setCompletedAt(LocalDateTime.now());
            } else {
                instance.setCurrentStep(string(next.get("key")));
                createTask(instance, next, "Offer approval: " + businessId, null);
            }
        } else {
            throw new ApiException("Unsupported workflow action: " + action);
        }
        repository.save(task);
        instanceRepository.save(instance);
        return task;
    }

    private void createTask(WorkflowInstance instance, Map<String, Object> step, String title, Long requesterId) {
        ApprovalTask task = new ApprovalTask();
        task.setTenantId(instance.getTenantId());
        task.setTitle(title);
        task.setModule(instance.getBusinessType());
        task.setReferenceId(instance.getBusinessId());
        task.setRequesterId(requesterId);
        task.setStatus("PENDING");
        task.setWorkflowInstanceId(instance.getId());
        task.setStepKey(string(step.get("key")));
        task.setAssigneeRole(string(step.getOrDefault("assigneeRole", "ROLE_HR")));
        repository.save(task);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> steps(WorkflowDefinition definition) {
        if (definition == null || definition.getDefinition() == null) {
            return List.of();
        }
        Object value = definition.getDefinition().get("steps");
        if (value instanceof List<?> list) {
            return list.stream()
                    .filter(Map.class::isInstance)
                    .map(item -> (Map<String, Object>) item)
                    .toList();
        }
        return List.of();
    }

    private Map<String, Object> nextStep(List<Map<String, Object>> steps, String currentStep) {
        for (int index = 0; index < steps.size(); index++) {
            if (string(steps.get(index).get("key")).equals(currentStep)) {
                return index + 1 < steps.size() ? steps.get(index + 1) : null;
            }
        }
        return null;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
