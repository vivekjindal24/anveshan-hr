package com.example.hrms.modules.documents;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EsignEnvelopeRepository extends BaseRepository<EsignEnvelope> {

    Optional<EsignEnvelope> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    List<EsignEnvelope> findByTenantIdAndDocumentInstanceId(String tenantId, Long documentInstanceId);
}
