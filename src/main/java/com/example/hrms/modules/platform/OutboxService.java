package com.example.hrms.modules.platform;

import com.example.hrms.common.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class OutboxService {

    private final OutboxEventRepository repository;

    public OutboxService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public OutboxEvent enqueue(String aggregateType, String aggregateId, String eventType,
                               Map<String, Object> payload) {
        OutboxEvent event = new OutboxEvent();
        event.setTenantId(TenantContext.currentTenant());
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setPayload(payload);
        return repository.save(event);
    }
}
