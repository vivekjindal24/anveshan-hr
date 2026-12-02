package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface PositionRepository extends BaseRepository<Position> {

    Optional<Position> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
