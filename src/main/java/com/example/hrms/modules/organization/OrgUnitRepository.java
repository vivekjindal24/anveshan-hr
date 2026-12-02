package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrgUnitRepository extends BaseRepository<OrgUnit> {

    List<OrgUnit> findByTenantIdAndTypeAndStatus(String tenantId, String type, String status);

    Optional<OrgUnit> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
