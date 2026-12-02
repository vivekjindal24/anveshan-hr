package com.example.hrms.modules.workflow;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "workflow_instances")
public class WorkflowInstance extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "workflow_key", nullable = false, length = 80)
    private String workflowKey;

    @Column(name = "workflow_version", nullable = false)
    private Integer workflowVersion;

    @Column(name = "business_type", nullable = false, length = 80)
    private String businessType;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "current_step", length = 80)
    private String currentStep;

    @Column(name = "started_by", length = 120)
    private String startedBy;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
