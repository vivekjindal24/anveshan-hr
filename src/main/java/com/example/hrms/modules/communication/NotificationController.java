package com.example.hrms.modules.communication;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.CrudController;
import com.example.hrms.common.TenantContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/communication/notifications")
public class NotificationController extends CrudController<Notification> {

    private final NotificationRepository repository;
    private final NotificationGateway notificationGateway;

    public NotificationController(NotificationRepository repository, ObjectMapper objectMapper,
                                  NotificationGateway notificationGateway) {
        super(Notification.class, repository, objectMapper);
        this.repository = repository;
        this.notificationGateway = notificationGateway;
    }

    @GetMapping("/unread/{recipientId}")
    public List<Notification> unread(@PathVariable Long recipientId) {
        return repository.findByTenantIdAndRecipientIdAndStatus(
                TenantContext.currentTenant(), recipientId, "UNREAD");
    }

    @PostMapping("/{id}/read")
    public Notification markRead(@PathVariable Long id) {
        Notification notification = require(id);
        notification.setStatus("READ");
        notification.setReadAt(LocalDateTime.now());
        return repository.save(notification);
    }

    @PostMapping("/send")
    public Map<String, Object> send(@RequestParam String channel,
                                    @RequestParam String recipient,
                                    @RequestParam String subject,
                                    @RequestParam String message) {
        notificationGateway.send(channel, recipient, subject, message);
        return java.util.Collections.singletonMap("sent", true);
    }
}
