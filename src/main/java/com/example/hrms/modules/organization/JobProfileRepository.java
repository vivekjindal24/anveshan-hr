package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface JobProfileRepository extends BaseRepository<JobProfile> {

    Optional<JobProfile> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
