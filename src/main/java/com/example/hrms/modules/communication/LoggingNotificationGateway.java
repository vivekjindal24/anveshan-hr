package com.example.hrms.modules.communication;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingNotificationGateway implements NotificationGateway {

    private static final Logger LOG = LoggerFactory.getLogger(LoggingNotificationGateway.class);

    @Override
    public void send(String channel, String recipient, String subject, String message) {
        LOG.info("[{}] to={} subject={} message={}", channel, recipient, subject, message);
    }
}
