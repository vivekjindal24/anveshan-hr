package com.example.hrms.common;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;

@NoRepositoryBean
public interface BaseRepository<T extends BaseEntity> extends JpaRepository<T, Long> {

    Page<T> findByTenantId(String tenantId, Pageable pageable);

    List<T> findByTenantId(String tenantId);

    long countByTenantId(String tenantId);
}
