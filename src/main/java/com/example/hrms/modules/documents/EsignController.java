package com.example.hrms.modules.documents;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class EsignController {

    private final EsignService service;

    public EsignController(EsignService service) {
        this.service = service;
    }

    @PostMapping("/esign/envelopes")
    @PreAuthorize("@permissions.has('esign:create')")
    public Map<String, Object> create(@RequestBody EsignService.CreateRequest request) {
        return service.createEnvelope(request);
    }

    @PostMapping("/esign/envelopes/{id}/send")
    @PreAuthorize("@permissions.has('esign:send')")
    public Map<String, Object> send(@PathVariable UUID id) {
        return service.send(id);
    }

    @GetMapping("/public/esign/{token}")
    public Map<String, Object> signInfo(@PathVariable String token) {
        return service.signInfo(token);
    }

    @PostMapping("/public/esign/{token}/sign")
    public Map<String, Object> sign(@PathVariable String token,
                                    @RequestBody EsignService.SignRequest request,
                                    HttpServletRequest httpRequest) {
        return service.sign(token, request, httpRequest);
    }
}
