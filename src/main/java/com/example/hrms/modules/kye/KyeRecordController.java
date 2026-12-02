package com.example.hrms.modules.kye;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/kye/records")
public class KyeRecordController extends RecordCrudController {

    public KyeRecordController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "kye", "RECORD");
    }
}
