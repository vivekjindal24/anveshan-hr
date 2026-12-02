package com.example.hrms.modules.workflow;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/workflow/tasks")
public class ApprovalTaskController extends CrudController<ApprovalTask> {

    private final WorkflowService workflowService;
    private final ApprovalTaskRepository repository;

    public ApprovalTaskController(ApprovalTaskRepository repository, ObjectMapper objectMapper,
                                  WorkflowService workflowService) {
        super(ApprovalTask.class, repository, objectMapper);
        this.workflowService = workflowService;
        this.repository = repository;
    }

    @PostMapping("/{id}/action")
    public ApprovalTask action(@PathVariable Long id,
                               @RequestParam String action,
                               @RequestParam(required = false) Long assigneeId,
                               @RequestParam(required = false) String remarks) {
        return workflowService.action(id, action, assigneeId, remarks);
    }

    @PostMapping("/{id}/reassign")
    public ApprovalTask reassign(@PathVariable Long id, @RequestParam Long assigneeId) {
        return workflowService.reassign(id, assigneeId);
    }

    @GetMapping("/my")
    public Page<ApprovalTask> myTasks(@RequestParam Long employeeId,
                                      @RequestParam(required = false, defaultValue = "PENDING") String status,
                                      Pageable pageable) {
        return repository.findByTenantIdAndAssigneeIdAndStatus(
                com.example.hrms.common.TenantContext.currentTenant(), employeeId, status, pageable);
    }
}
