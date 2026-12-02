package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeCompensationHistoryRepository extends BaseRepository<EmployeeCompensationHistory> {

    List<EmployeeCompensationHistory> findByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(String tenantId, Long employeeId);

    Optional<EmployeeCompensationHistory> findFirstByTenantIdAndEmployeeIdAndEffectiveToIsNullOrderByEffectiveFromDesc(String tenantId, Long employeeId);
}
