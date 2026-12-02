package com.example.hrms.modules.documents;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface DocumentRepository extends BaseRepository<Document> {

    List<Document> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);
}
