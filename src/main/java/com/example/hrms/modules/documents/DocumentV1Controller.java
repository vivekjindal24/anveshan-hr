package com.example.hrms.modules.documents;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class DocumentV1Controller {

    private final DocumentService service;

    public DocumentV1Controller(DocumentService service) {
        this.service = service;
    }

    @GetMapping("/document-templates")
    @PreAuthorize("@permissions.has('document:read')")
    public List<Map<String, Object>> templates() {
        return service.listTemplates();
    }

    @PostMapping("/document-templates")
    @PreAuthorize("@permissions.has('document:template_manage')")
    public Map<String, Object> createTemplate(@RequestBody DocumentService.TemplateRequest request) {
        return service.createTemplate(request);
    }

    @PostMapping("/document-templates/{id}/publish")
    @PreAuthorize("@permissions.has('document:template_manage')")
    public Map<String, Object> publishTemplate(@PathVariable UUID id) {
        return service.publishTemplate(id);
    }

    @PostMapping("/documents/generate")
    @PreAuthorize("@permissions.has('document:generate')")
    public Map<String, Object> generate(@RequestBody DocumentService.GenerateRequest request) {
        return service.generate(request);
    }

    @GetMapping("/documents")
    @PreAuthorize("@permissions.has('document:read')")
    public Page<Map<String, Object>> list(@RequestParam(required = false) String documentType,
                                          Pageable pageable) {
        return service.list(documentType, pageable);
    }

    @GetMapping("/documents/{id}")
    @PreAuthorize("@permissions.has('document:read')")
    public Map<String, Object> get(@PathVariable UUID id) {
        return service.get(id);
    }

    @GetMapping("/documents/{id}/download")
    @PreAuthorize("@permissions.has('document:download')")
    public Map<String, Object> downloadLink(@PathVariable UUID id) {
        return service.downloadLink(id);
    }

    @GetMapping("/public/documents/download")
    public ResponseEntity<byte[]> download(@RequestParam String token) {
        DocumentService.Download download = service.download(token);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(download.filename(), StandardCharsets.UTF_8).build().toString())
                .body(download.content());
    }

    @GetMapping("/public/verify/{token}")
    public Map<String, Object> verify(@PathVariable String token) {
        return service.verify(token);
    }
}
