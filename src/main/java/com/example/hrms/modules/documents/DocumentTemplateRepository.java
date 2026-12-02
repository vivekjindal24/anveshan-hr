package com.example.hrms.modules.documents;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface DocumentTemplateRepository extends BaseRepository<DocumentTemplate> {

    Optional<DocumentTemplate> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    Optional<DocumentTemplate> findFirstByTenantIdAndTemplateKeyAndStatusOrderByTemplateVersionDesc(
            String tenantId, String templateKey, String status);

    Optional<DocumentTemplate> findFirstByTenantIdAndTemplateKeyOrderByTemplateVersionDesc(
            String tenantId, String templateKey);
}
