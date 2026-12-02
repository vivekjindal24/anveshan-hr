package com.example.hrms.modules.payroll;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payroll/salary-revisions")
public class SalaryRevisionController extends RecordCrudController {

    public SalaryRevisionController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "payroll", "SALARY_REVISION");
    }
}
