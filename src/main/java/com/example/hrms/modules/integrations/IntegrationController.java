package com.example.hrms.modules.integrations;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.CrudController;
import com.example.hrms.common.TenantContext;
import com.example.hrms.common.records.GenericRecord;
import com.example.hrms.common.records.GenericRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrations")
public class IntegrationController extends CrudController<IntegrationConfig> {

    private final IntegrationConfigRepository repository;
    private final List<IntegrationConnector> connectors;
    private final GenericRecordRepository recordRepository;

    public IntegrationController(IntegrationConfigRepository repository, ObjectMapper objectMapper,
                                 List<IntegrationConnector> connectors,
                                 GenericRecordRepository recordRepository) {
        super(IntegrationConfig.class, repository, objectMapper);
        this.repository = repository;
        this.connectors = connectors;
        this.recordRepository = recordRepository;
    }

    @PostMapping("/{id}/sync")
    public Map<String, Object> sync(@PathVariable Long id) {
        IntegrationConfig config = require(id);
        if (!config.isEnabled()) {
            throw new ApiException("Integration is disabled");
        }
        IntegrationConnector connector = connectors.stream()
                .filter(candidate -> candidate.supports(config.getType()))
                .findFirst()
                .orElseThrow(() -> new ApiException("No connector available for type " + config.getType()));
        String outcome = connector.sync(config);
        config.setLastSyncedAt(LocalDateTime.now());
        config.setStatus(outcome);
        repository.save(config);
        logSync(config, outcome);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("integrationId", id);
        response.put("outcome", outcome);
        return response;
    }

    private void logSync(IntegrationConfig config, String outcome) {
        GenericRecord log = new GenericRecord();
        log.setModule("integrations");
        log.setRecordType("SYNC_LOG");
        log.setTitle(config.getName());
        log.setStatus(outcome);
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("integrationId", config.getId());
        attributes.put("type", config.getType());
        attributes.put("executedAt", LocalDateTime.now().toString());
        log.setAttributes(attributes);
        log.setTenantId(TenantContext.currentTenant());
        recordRepository.save(log);
    }
}
