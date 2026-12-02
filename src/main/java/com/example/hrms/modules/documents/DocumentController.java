package com.example.hrms.modules.documents;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentController extends CrudController<Document> {

    private final DocumentRepository repository;

    public DocumentController(DocumentRepository repository, ObjectMapper objectMapper) {
        super(Document.class, repository, objectMapper);
        this.repository = repository;
    }

    @GetMapping("/employee/{employeeId}")
    public List<Document> byEmployee(@PathVariable Long employeeId) {
        return repository.findByTenantIdAndEmployeeId(
                com.example.hrms.common.TenantContext.currentTenant(), employeeId);
    }
}
