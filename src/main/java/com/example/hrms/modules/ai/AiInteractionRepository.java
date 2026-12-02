package com.example.hrms.modules.ai;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface AiInteractionRepository extends BaseRepository<AiInteraction> {

    List<AiInteraction> findByTenantIdAndCapability(String tenantId, String capability);
}
