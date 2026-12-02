package com.example.hrms.modules.offboarding;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "offboarding_clearance_items", indexes = {
        @Index(name = "idx_clearance_tenant_resignation", columnList = "tenant_id, resignation_id")
})
public class ClearanceItem extends BaseEntity {

    @Column(name = "resignation_id", nullable = false)
    private Long resignationId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    private Integer sequence;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "owner_name", length = 100)
    private String ownerName;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(length = 1000)
    private String remarks;
}
