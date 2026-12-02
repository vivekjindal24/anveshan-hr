package com.example.hrms.modules.platform;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findByTenantIdAndStatusOrderByCreatedAtAsc(String tenantId, String status);
}
