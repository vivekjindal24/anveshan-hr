package com.example.hrms.modules.workflow;

import com.example.hrms.common.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ApprovalTaskRepository extends BaseRepository<ApprovalTask> {

    Page<ApprovalTask> findByTenantIdAndAssigneeIdAndStatus(String tenantId, Long assigneeId, String status, Pageable pageable);

    List<ApprovalTask> findByTenantIdAndReferenceId(String tenantId, Long referenceId);

    List<ApprovalTask> findByTenantIdAndModuleAndReferenceId(String tenantId, String module, Long referenceId);

    List<ApprovalTask> findByTenantIdAndWorkflowInstanceIdAndStatus(
            String tenantId, Long workflowInstanceId, String status);

    long countByTenantIdAndStatus(String tenantId, String status);
}
