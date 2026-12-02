package com.example.hrms.modules.leave;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends BaseRepository<LeaveBalance> {

    Optional<LeaveBalance> findByTenantIdAndEmployeeIdAndLeaveTypeIdAndYear(
            String tenantId, Long employeeId, Long leaveTypeId, Integer year);

    List<LeaveBalance> findByTenantIdAndEmployeeIdAndYear(String tenantId, Long employeeId, Integer year);
}
