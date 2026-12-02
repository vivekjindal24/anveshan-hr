package com.example.hrms.modules.leave;

import com.example.hrms.common.BaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface LeaveRequestRepository extends BaseRepository<LeaveRequest> {

    Page<LeaveRequest> findByTenantIdAndStatus(String tenantId, String status, Pageable pageable);

    List<LeaveRequest> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);

    long countByTenantIdAndStatus(String tenantId, String status);
}
