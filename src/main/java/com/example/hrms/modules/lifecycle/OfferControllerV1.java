package com.example.hrms.modules.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/offers")
public class OfferControllerV1 {

    private final OfferService service;

    public OfferControllerV1(OfferService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("@permissions.has('offer:read')")
    public Page<Map<String, Object>> list(@RequestParam(required = false) String status, Pageable pageable) {
        return service.list(status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permissions.has('offer:read')")
    public Map<String, Object> get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("@permissions.has('offer:create')")
    public ResponseEntity<Map<String, Object>> create(@RequestBody OfferService.OfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("@permissions.has('offer:create')")
    public Map<String, Object> submit(@PathVariable UUID id) {
        return service.submit(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("@permissions.has('offer:approve')")
    public Map<String, Object> approve(@PathVariable UUID id,
                                       @RequestBody(required = false) Map<String, String> body) {
        return service.approve(id, body == null ? null : body.get("remarks"));
    }

    @PostMapping("/{id}/send")
    @PreAuthorize("@permissions.has('offer:send')")
    public Map<String, Object> send(@PathVariable UUID id) {
        return service.send(id);
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("@permissions.has('offer:send')")
    public Map<String, Object> accept(@PathVariable UUID id) {
        return service.accept(id);
    }

    @PostMapping("/{id}/decline")
    @PreAuthorize("@permissions.has('offer:send')")
    public Map<String, Object> decline(@PathVariable UUID id,
                                       @RequestBody(required = false) Map<String, String> body) {
        return service.decline(id, body == null ? null : body.get("reason"));
    }

    @PostMapping("/{id}/convert")
    @PreAuthorize("@permissions.has('onboarding:manage')")
    public Map<String, Object> convert(@PathVariable UUID id) {
        return service.convert(id);
    }
}
