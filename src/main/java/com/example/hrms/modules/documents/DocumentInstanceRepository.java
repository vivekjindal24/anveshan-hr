package com.example.hrms.modules.documents;

import com.example.hrms.common.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentInstanceRepository extends BaseRepository<DocumentInstance> {

    Optional<DocumentInstance> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    Optional<DocumentInstance> findByTenantIdAndId(String tenantId, Long id);

    Page<DocumentInstance> findByTenantIdAndDocumentType(String tenantId, String documentType, Pageable pageable);

    List<DocumentInstance> findByTenantIdAndEmployeeIdOrderByIssuedOnDesc(String tenantId, Long employeeId);

    long countByTenantIdAndStatus(String tenantId, String status);
}
