package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface CostCenterRepository extends BaseRepository<CostCenter> {

    Optional<CostCenter> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
