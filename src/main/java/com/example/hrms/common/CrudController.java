package com.example.hrms.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

public abstract class CrudController<T extends BaseEntity> {

    private final Class<T> type;
    private final BaseRepository<T> repository;
    private final ObjectMapper objectMapper;

    protected CrudController(Class<T> type, BaseRepository<T> repository, ObjectMapper objectMapper) {
        this.type = type;
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public T create(@RequestBody JsonNode body) throws Exception {
        T entity = objectMapper.treeToValue(body, type);
        entity.setId(null);
        entity.setTenantId(TenantContext.currentTenant());
        return repository.save(entity);
    }

    @GetMapping
    public Page<T> list(Pageable pageable) {
        return repository.findByTenantId(TenantContext.currentTenant(), pageable);
    }

    @GetMapping("/{id}")
    public T get(@PathVariable Long id) {
        return require(id);
    }

    @PutMapping("/{id}")
    public T update(@PathVariable Long id, @RequestBody JsonNode body) throws Exception {
        T existing = require(id);
        T merged = objectMapper.readerForUpdating(existing).readValue(body);
        merged.setId(id);
        merged.setTenantId(TenantContext.currentTenant());
        return repository.save(merged);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long id) {
        repository.delete(require(id));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("deleted", id);
        return ResponseEntity.ok(response);
    }

    protected T require(Long id) {
        T entity = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, type.getSimpleName() + " not found"));
        if (!TenantContext.currentTenant().equals(entity.getTenantId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, type.getSimpleName() + " not found");
        }
        return entity;
    }
}
