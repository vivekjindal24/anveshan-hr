package com.example.hrms.modules.analytics;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics/reports")
public class ReportDefinitionController extends RecordCrudController {

    public ReportDefinitionController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "analytics", "REPORT");
    }
}
