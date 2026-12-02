package com.example.hrms.modules.lifecycle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
@RequestMapping("/api/v1/onboarding")
public class OnboardingControllerV1 {

    private final OnboardingService service;

    public OnboardingControllerV1(OnboardingService service) {
        this.service = service;
    }

    @GetMapping("/cases")
    @PreAuthorize("@permissions.has('onboarding:read')")
    public Page<Map<String, Object>> list(Pageable pageable) {
        return service.list(pageable);
    }

    @GetMapping("/cases/{id}")
    @PreAuthorize("@permissions.has('onboarding:read')")
    public Map<String, Object> get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/tasks/{id}/complete")
    @PreAuthorize("@permissions.has('onboarding:manage')")
    public Map<String, Object> completeTask(@PathVariable UUID id,
                                            @RequestBody(required = false) Map<String, String> body) {
        return service.completeTask(id, body == null ? null : body.get("remarks"));
    }

    @PostMapping("/cases/{id}/complete")
    @PreAuthorize("@permissions.has('onboarding:complete')")
    public Map<String, Object> completeCase(@PathVariable UUID id) {
        return service.completeCase(id);
    }
}
