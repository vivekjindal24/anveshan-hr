package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface GradeRepository extends BaseRepository<Grade> {

    Optional<Grade> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
