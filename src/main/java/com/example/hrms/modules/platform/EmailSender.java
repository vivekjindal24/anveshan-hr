package com.example.hrms.modules.platform;

public interface EmailSender {

    void send(String recipient, String subject, String body, String attachmentName, byte[] attachment);
}
