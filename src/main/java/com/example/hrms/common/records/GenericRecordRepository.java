package com.example.hrms.common.records;

import com.example.hrms.common.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GenericRecordRepository extends BaseRepository<GenericRecord> {

    Page<GenericRecord> findByTenantIdAndModuleAndRecordType(String tenantId, String module, String recordType, Pageable pageable);

    List<GenericRecord> findByTenantIdAndModuleAndRecordType(String tenantId, String module, String recordType);

    long countByTenantIdAndModuleAndRecordType(String tenantId, String module, String recordType);

    long countByTenantId(String tenantId);

    @Query("select r.module, count(r) from GenericRecord r where r.tenantId = :tenantId group by r.module")
    List<Object[]> countByTenantIdAndModule(@Param("tenantId") String tenantId);
}
