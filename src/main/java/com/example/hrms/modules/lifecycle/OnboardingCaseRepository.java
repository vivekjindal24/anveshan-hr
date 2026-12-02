package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface OnboardingCaseRepository extends BaseRepository<OnboardingCase> {

    Optional<OnboardingCase> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    Optional<OnboardingCase> findByTenantIdAndOfferId(String tenantId, Long offerId);

    long countByTenantIdAndStatus(String tenantId, String status);
}
