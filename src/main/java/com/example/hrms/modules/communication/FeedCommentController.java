package com.example.hrms.modules.communication;

import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.common.records.RecordCrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/communication/feed/comments")
public class FeedCommentController extends RecordCrudController {

    public FeedCommentController(GenericRecordRepository repository, ObjectMapper objectMapper) {
        super(repository, objectMapper, "communication", "COMMENT");
    }
}
