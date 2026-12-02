package com.example.hrms.modules.payroll;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface PayrollRunRepository extends BaseRepository<PayrollRun> {

    List<PayrollRun> findByTenantIdAndYear(String tenantId, Integer year);

    long countByTenantId(String tenantId);
}
