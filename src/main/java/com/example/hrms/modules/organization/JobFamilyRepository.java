package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface JobFamilyRepository extends BaseRepository<JobFamily> {

    Optional<JobFamily> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
