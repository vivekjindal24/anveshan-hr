package com.example.hrms.modules.communication;

public interface NotificationGateway {

    void send(String channel, String recipient, String subject, String message);
}
