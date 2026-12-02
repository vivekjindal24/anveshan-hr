package com.example.hrms.modules.payroll;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface PayslipRepository extends BaseRepository<Payslip> {

    List<Payslip> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);

    List<Payslip> findByTenantIdAndPayrollRunId(String tenantId, Long payrollRunId);
}
