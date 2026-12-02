package com.example.hrms.common.records;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class RecordCrudController {

    private final GenericRecordRepository repository;
    private final ObjectMapper objectMapper;
    private final String module;
    private final String recordType;

    protected RecordCrudController(GenericRecordRepository repository, ObjectMapper objectMapper,
                                   String module, String recordType) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.module = module;
        this.recordType = recordType;
    }

    @PostMapping
    public GenericRecord create(@RequestBody JsonNode body) {
        GenericRecord record = new GenericRecord();
        record.setModule(module);
        record.setRecordType(recordType);
        applyBody(record, body);
        record.setTenantId(TenantContext.currentTenant());
        return repository.save(record);
    }

    @GetMapping
    public Page<GenericRecord> list(Pageable pageable) {
        return repository.findByTenantIdAndModuleAndRecordType(
                TenantContext.currentTenant(), module, recordType, pageable);
    }

    @GetMapping("/{id}")
    public GenericRecord get(@PathVariable Long id) {
        return require(id);
    }

    @PutMapping("/{id}")
    public GenericRecord update(@PathVariable Long id, @RequestBody JsonNode body) {
        GenericRecord record = require(id);
        applyBody(record, body);
        record.setTenantId(TenantContext.currentTenant());
        return repository.save(record);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        repository.delete(require(id));
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("deleted", id);
        return response;
    }

    protected GenericRecord require(Long id) {
        GenericRecord record = repository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Record not found"));
        if (!TenantContext.currentTenant().equals(record.getTenantId())
                || !module.equals(record.getModule())
                || !recordType.equals(record.getRecordType())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Record not found");
        }
        return record;
    }

    private void applyBody(GenericRecord record, JsonNode body) {
        if (body == null || !body.isObject()) {
            throw new ApiException("Request body must be a JSON object");
        }
        Map<String, Object> attributes = new LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> fields = body.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> field = fields.next();
            String key = field.getKey();
            JsonNode value = field.getValue();
            if ("title".equals(key)) {
                record.setTitle(value.asText());
            } else if ("status".equals(key)) {
                record.setStatus(value.asText());
            } else if (!"id".equals(key) && !"tenantId".equals(key)) {
                attributes.put(key, objectMapper.convertValue(value, Object.class));
            }
        }
        record.setAttributes(attributes);
    }
}
