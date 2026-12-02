package com.example.hrms.modules.integrations;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/integrations/logs")
public class IntegrationLogController extends RecordCrudController {

    public IntegrationLogController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "integrations", "SYNC_LOG");
    }
}
