package com.example.hrms.modules.workflow;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowDefinitionRepository extends BaseRepository<WorkflowDefinition> {

    Optional<WorkflowDefinition> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    Optional<WorkflowDefinition> findFirstByTenantIdAndWorkflowKeyAndStatusOrderByWorkflowVersionDesc(
            String tenantId, String workflowKey, String status);

    List<WorkflowDefinition> findByTenantIdOrderByWorkflowKeyAscVersionDesc(String tenantId);
}
