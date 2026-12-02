package com.example.hrms.modules.offboarding;

import com.example.hrms.common.BaseRepository;

import java.util.List;
import java.util.Optional;

public interface ResignationRequestRepository extends BaseRepository<ResignationRequest> {

    List<ResignationRequest> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);

    List<ResignationRequest> findByTenantIdAndStatus(String tenantId, String status);

    Optional<ResignationRequest> findByTenantIdAndEmployeeIdAndStatus(String tenantId, Long employeeId, String status);
}
