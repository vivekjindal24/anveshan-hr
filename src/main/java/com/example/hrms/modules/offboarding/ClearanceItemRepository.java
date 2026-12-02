package com.example.hrms.modules.offboarding;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;

public interface ClearanceItemRepository extends BaseRepository<ClearanceItem> {

    List<ClearanceItem> findByTenantIdAndResignationIdOrderBySequence(String tenantId, Long resignationId);

    Optional<ClearanceItem> findByTenantIdAndResignationIdAndId(String tenantId, Long resignationId, Long id);

    long countByTenantIdAndResignationId(String tenantId, Long resignationId);

    long countByTenantIdAndResignationIdAndStatus(String tenantId, Long resignationId, String status);
}
