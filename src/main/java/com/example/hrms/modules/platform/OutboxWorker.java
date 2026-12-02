package com.example.hrms.modules.platform;

import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.documents.DocumentInstance;
import com.example.hrms.modules.documents.DocumentInstanceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Profile("worker")
public class OutboxWorker {

    private static final Logger log = LoggerFactory.getLogger(OutboxWorker.class);

    private final JdbcTemplate jdbcTemplate;
    private final OutboxEventRepository outboxEventRepository;
    private final EmailSender emailSender;
    private final DocumentInstanceRepository documentInstanceRepository;
    private final LocalFileStorage fileStorage;
    private final TransactionTemplate transactionTemplate;

    public OutboxWorker(JdbcTemplate jdbcTemplate,
                        OutboxEventRepository outboxEventRepository,
                        EmailSender emailSender,
                        DocumentInstanceRepository documentInstanceRepository,
                        LocalFileStorage fileStorage,
                        TransactionTemplate transactionTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.outboxEventRepository = outboxEventRepository;
        this.emailSender = emailSender;
        this.documentInstanceRepository = documentInstanceRepository;
        this.fileStorage = fileStorage;
        this.transactionTemplate = transactionTemplate;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:5000}",
            initialDelayString = "${app.outbox.initial-delay-ms:5000}")
    public void dispatchPending() {
        List<String> tenants = jdbcTemplate.queryForList("select code from tenants order by code", String.class);
        for (String tenant : tenants) {
            TenantContext.set(tenant);
            try {
                dispatchTenant(tenant);
            } catch (RuntimeException exception) {
                log.error("Outbox dispatch failed for tenant {}", tenant, exception);
            } finally {
                TenantContext.clear();
            }
        }
    }

    private void dispatchTenant(String tenant) {
        List<OutboxEvent> events = outboxEventRepository
                .findByTenantIdAndStatusOrderByCreatedAtAsc(tenant, "PENDING");
        for (OutboxEvent event : events) {
            if (event.getAvailableAt() != null && event.getAvailableAt().isAfter(LocalDateTime.now())) {
                continue;
            }
            try {
                transactionTemplate.executeWithoutResult(status -> process(event.getId()));
            } catch (RuntimeException exception) {
                log.warn("Outbox event {} failed: {}", event.getId(), exception.getMessage());
                transactionTemplate.executeWithoutResult(status -> markFailed(event.getId(), exception));
            }
        }
    }

    private void process(UUID eventId) {
        OutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null || !"PENDING".equals(event.getStatus())) {
            return;
        }
        if (!"EMAIL".equals(event.getEventType())) {
            throw new IllegalStateException("Unsupported outbox event type " + event.getEventType());
        }
        Map<String, Object> payload = event.getPayload();
        String recipient = string(payload.get("to"));
        if (recipient == null || recipient.isBlank()) {
            throw new IllegalStateException("Email recipient is missing");
        }
        byte[] attachment = null;
        String attachmentName = string(payload.get("attachmentName"));
        String attachmentDocumentId = string(payload.get("attachmentDocumentId"));
        if (attachmentDocumentId != null && !attachmentDocumentId.isBlank()) {
            DocumentInstance document = documentInstanceRepository
                    .findByTenantIdAndPublicId(event.getTenantId(), UUID.fromString(attachmentDocumentId))
                    .orElseThrow(() -> new IllegalStateException("Attachment document not found"));
            attachment = fileStorage.read(document.getStorageKey());
            attachmentName = document.getOriginalName();
        }
        emailSender.send(recipient, string(payload.getOrDefault("subject", "HRMS notification")),
                string(payload.getOrDefault("body", "")), attachmentName, attachment);
        event.setStatus("SENT");
        event.setProcessedAt(LocalDateTime.now());
        event.setLastError(null);
        outboxEventRepository.save(event);
    }

    private void markFailed(UUID eventId, RuntimeException exception) {
        OutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null) {
            return;
        }
        int attempts = event.getAttempts() == null ? 1 : event.getAttempts() + 1;
        event.setAttempts(attempts);
        event.setLastError(truncate(exception.getMessage()));
        event.setAvailableAt(LocalDateTime.now().plusMinutes(Math.min(30, attempts)));
        if (attempts >= 10) {
            event.setStatus("FAILED");
            event.setProcessedAt(LocalDateTime.now());
        }
        outboxEventRepository.save(event);
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String truncate(String value) {
        if (value == null) {
            return "Unknown error";
        }
        return value.length() <= 2000 ? value : value.substring(0, 2000);
    }
}
