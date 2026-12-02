package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmployeeImportJobRepository extends BaseRepository<EmployeeImportJob> {

    Optional<EmployeeImportJob> findByTenantIdAndPublicId(String tenantId, UUID publicId);
}
