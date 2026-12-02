package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/lifecycle/onboarding")
public class OnboardingController extends RecordCrudController {

    public OnboardingController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "lifecycle", "ONBOARDING");
    }
}
