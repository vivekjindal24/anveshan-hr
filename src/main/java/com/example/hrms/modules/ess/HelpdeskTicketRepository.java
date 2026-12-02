package com.example.hrms.modules.ess;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface HelpdeskTicketRepository extends BaseRepository<HelpdeskTicket> {

    List<HelpdeskTicket> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);

    long countByTenantIdAndStatus(String tenantId, String status);
}
