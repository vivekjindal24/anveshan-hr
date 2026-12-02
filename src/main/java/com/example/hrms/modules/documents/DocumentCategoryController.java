package com.example.hrms.modules.documents;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/documents/categories")
public class DocumentCategoryController extends RecordCrudController {

    public DocumentCategoryController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "documents", "CATEGORY");
    }
}
