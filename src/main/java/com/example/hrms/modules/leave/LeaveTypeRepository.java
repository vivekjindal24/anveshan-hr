package com.example.hrms.modules.leave;

import com.example.hrms.common.BaseRepository;

import java.util.Optional;

public interface LeaveTypeRepository extends BaseRepository<LeaveType> {

    Optional<LeaveType> findByTenantIdAndCode(String tenantId, String code);
}
