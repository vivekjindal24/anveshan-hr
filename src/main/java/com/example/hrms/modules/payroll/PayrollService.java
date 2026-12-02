package com.example.hrms.modules.payroll;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PayrollService {

    private final PayrollRunRepository runRepository;
    private final PayslipRepository payslipRepository;
    private final EmployeeRepository employeeRepository;

    public PayrollService(PayrollRunRepository runRepository, PayslipRepository payslipRepository,
                          EmployeeRepository employeeRepository) {
        this.runRepository = runRepository;
        this.payslipRepository = payslipRepository;
        this.employeeRepository = employeeRepository;
    }

    @Transactional
    public PayrollRun run(Integer month, Integer year, String name) {
        if (month == null || month < 1 || month > 12 || year == null) {
            throw new ApiException("Valid month and year are required");
        }
        PayrollRun run = new PayrollRun();
        run.setName(name == null ? String.format("Payroll %02d-%d", month, year) : name);
        run.setMonth(month);
        run.setYear(year);
        run.setStatus("PROCESSED");
        run.setProcessedAt(LocalDateTime.now());
        PayrollRun saved = runRepository.save(run);

        List<Employee> employees = employeeRepository.findByTenantIdAndStatus(
                TenantContext.currentTenant(), "ACTIVE",
                org.springframework.data.domain.PageRequest.of(0, 10000)).getContent();
        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalNet = BigDecimal.ZERO;
        for (Employee employee : employees) {
            BigDecimal basic = nullToZero(employee.getBasicSalary());
            BigDecimal allowances = nullToZero(employee.getAllowances());
            BigDecimal deductions = nullToZero(employee.getDeductions());
            BigDecimal gross = basic.add(allowances);
            BigDecimal net = gross.subtract(deductions);
            Payslip slip = new Payslip();
            slip.setPayrollRunId(saved.getId());
            slip.setEmployeeId(employee.getId());
            slip.setMonth(month);
            slip.setYear(year);
            slip.setBasic(basic);
            slip.setAllowances(allowances);
            slip.setDeductions(deductions);
            slip.setGross(gross);
            slip.setNet(net);
            payslipRepository.save(slip);
            totalGross = totalGross.add(gross);
            totalNet = totalNet.add(net);
        }
        saved.setEmployeeCount(employees.size());
        saved.setTotalGross(totalGross);
        saved.setTotalNet(totalNet);
        return runRepository.save(saved);
    }

    @Transactional(readOnly = true)
    public List<Payslip> byEmployee(Long employeeId) {
        return payslipRepository.findByTenantIdAndEmployeeId(TenantContext.currentTenant(), employeeId);
    }

    @Transactional(readOnly = true)
    public List<Payslip> byRun(Long runId) {
        return payslipRepository.findByTenantIdAndPayrollRunId(TenantContext.currentTenant(), runId);
    }

    private BigDecimal nullToZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
