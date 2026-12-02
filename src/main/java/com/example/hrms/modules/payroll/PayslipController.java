package com.example.hrms.modules.payroll;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payroll/payslips")
public class PayslipController extends CrudController<Payslip> {

    private final PayrollService payrollService;

    public PayslipController(PayslipRepository repository, ObjectMapper objectMapper,
                             PayrollService payrollService) {
        super(Payslip.class, repository, objectMapper);
        this.payrollService = payrollService;
    }

    @GetMapping("/employee/{employeeId}")
    public List<Payslip> byEmployee(@PathVariable Long employeeId) {
        return payrollService.byEmployee(employeeId);
    }

    @GetMapping("/run/{runId}")
    public List<Payslip> byRun(@PathVariable Long runId) {
        return payrollService.byRun(runId);
    }
}
