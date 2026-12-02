package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface LocationRepository extends BaseRepository<Location> {

    Optional<Location> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
