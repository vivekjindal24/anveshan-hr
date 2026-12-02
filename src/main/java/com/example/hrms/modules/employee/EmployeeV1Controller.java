package com.example.hrms.modules.employee;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeV1Controller {

    private final EmployeeV1Service service;

    public EmployeeV1Controller(EmployeeV1Service service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("@permissions.has('employee:read')")
    public Page<Map<String, Object>> list(@RequestParam(required = false) String search,
                                          @RequestParam(required = false) String status,
                                          Pageable pageable) {
        return service.list(search, status, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@permissions.has('employee:read')")
    public Map<String, Object> get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @PreAuthorize("@permissions.has('employee:create')")
    public ResponseEntity<Map<String, Object>> create(@RequestBody EmployeeV1Service.EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("@permissions.has('employee:update')")
    public Map<String, Object> patch(@PathVariable UUID id,
                                     @RequestBody EmployeeV1Service.EmployeeRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@permissions.has('employee:update')")
    public Map<String, Object> update(@PathVariable UUID id,
                                      @RequestBody EmployeeV1Service.EmployeeRequest request) {
        return service.update(id, request);
    }

    @GetMapping("/{id}/job-history")
    @PreAuthorize("@permissions.has('employee:read')")
    public List<Map<String, Object>> jobHistory(@PathVariable UUID id) {
        return service.jobHistory(id);
    }

    @GetMapping("/{id}/compensation")
    @PreAuthorize("@permissions.has('employee:read_sensitive')")
    public List<Map<String, Object>> compensation(@PathVariable UUID id) {
        return service.compensationHistory(id);
    }

    @PostMapping("/import")
    @PreAuthorize("@permissions.has('employee:import')")
    public Map<String, Object> importEmployees(@RequestBody List<EmployeeV1Service.EmployeeRequest> requests) {
        return service.importEmployees(requests);
    }
}
