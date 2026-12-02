package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeJobHistoryRepository extends BaseRepository<EmployeeJobHistory> {

    List<EmployeeJobHistory> findByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(String tenantId, Long employeeId);

    Optional<EmployeeJobHistory> findFirstByTenantIdAndEmployeeIdAndEffectiveToIsNullOrderByEffectiveFromDesc(String tenantId, Long employeeId);
}
