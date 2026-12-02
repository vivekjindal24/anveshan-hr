package com.example.hrms.modules.ess;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "helpdesk_tickets")
public class HelpdeskTicket extends BaseEntity {

    @Column(name = "ticket_number", nullable = false, length = 40)
    private String ticketNumber;

    @Column(name = "employee_id")
    private Long employeeId;

    @Column(length = 80)
    private String category;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(length = 2000)
    private String description;

    @Column(length = 20)
    private String priority = "MEDIUM";

    @Column(nullable = false, length = 20)
    private String status = "OPEN";

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(length = 2000)
    private String resolution;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @PrePersist
    public void generateTicketNumber() {
        if (ticketNumber == null || ticketNumber.trim().isEmpty()) {
            ticketNumber = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
    }
}
