package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends BaseRepository<Employee>, JpaSpecificationExecutor<Employee> {

    Page<Employee> findByTenantIdAndStatus(String tenantId, String status, Pageable pageable);

    Optional<Employee> findByTenantIdAndEmployeeCode(String tenantId, String employeeCode);

    Optional<Employee> findByTenantIdAndPublicId(String tenantId, UUID publicId);

    List<Employee> findByTenantIdAndManagerId(String tenantId, Long managerId);

    Optional<Employee> findByTenantIdAndId(String tenantId, Long id);

    List<Employee> findByTenantIdAndDepartmentId(String tenantId, Long departmentId);

    long countByTenantIdAndStatus(String tenantId, String status);

    long countByTenantId(String tenantId);
}
