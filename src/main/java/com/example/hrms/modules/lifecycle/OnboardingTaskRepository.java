package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OnboardingTaskRepository extends BaseRepository<OnboardingTask> {

    List<OnboardingTask> findByTenantIdAndOnboardingCaseIdOrderByDueDateAsc(String tenantId, Long onboardingCaseId);

    Optional<OnboardingTask> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    long countByTenantIdAndOnboardingCaseIdAndStatus(String tenantId, Long onboardingCaseId, String status);
}
