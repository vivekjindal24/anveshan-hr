package com.example.hrms.modules.benefits;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/benefits/claims")
public class BenefitClaimController extends RecordCrudController {

    public BenefitClaimController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "benefits", "CLAIM");
    }
}
