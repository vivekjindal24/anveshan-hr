package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.UUID;

public interface OfferRepository extends BaseRepository<Offer> {

    Optional<Offer> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    Optional<Offer> findByTenantIdAndId(String tenantId, Long id);

    Page<Offer> findByTenantIdAndStatus(String tenantId, String status, Pageable pageable);

    long countByTenantIdAndStatus(String tenantId, String status);
}
