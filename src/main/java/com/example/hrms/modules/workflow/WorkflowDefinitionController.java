package com.example.hrms.modules.workflow;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/workflow/definitions")
public class WorkflowDefinitionController extends RecordCrudController {

    public WorkflowDefinitionController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "workflow", "DEFINITION");
    }
}
