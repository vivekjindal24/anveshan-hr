package com.example.hrms.modules.payroll;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/payroll/runs")
public class PayrollRunController extends CrudController<PayrollRun> {

    private final PayrollService payrollService;

    public PayrollRunController(PayrollRunRepository repository, ObjectMapper objectMapper,
                                PayrollService payrollService) {
        super(PayrollRun.class, repository, objectMapper);
        this.payrollService = payrollService;
    }

    @PostMapping("/process")
    public PayrollRun process(@RequestParam Integer month,
                              @RequestParam Integer year,
                              @RequestParam(required = false) String name) {
        return payrollService.run(month, year, name);
    }
}
