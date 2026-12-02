package com.example.hrms.modules.settings;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/settings/policies")
public class PolicyController extends RecordCrudController {

    public PolicyController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "settings", "POLICY");
    }
}
