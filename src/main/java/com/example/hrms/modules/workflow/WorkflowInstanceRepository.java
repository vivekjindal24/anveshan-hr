package com.example.hrms.modules.workflow;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;

public interface WorkflowInstanceRepository extends BaseRepository<WorkflowInstance> {

    Optional<WorkflowInstance> findFirstByTenantIdAndBusinessTypeAndBusinessIdOrderByStartedAtDesc(
            String tenantId, String businessType, Long businessId);
}
