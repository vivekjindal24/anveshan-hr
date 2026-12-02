package com.example.hrms.modules.communication;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {

    @Column(name = "recipient_id")
    private Long recipientId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String message;

    @Column(length = 40)
    private String type = "INFO";

    @Column(nullable = false, length = 20)
    private String status = "UNREAD";

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @Column(length = 300)
    private String link;
}
