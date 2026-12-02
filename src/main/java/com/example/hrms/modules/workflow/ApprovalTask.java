package com.example.hrms.modules.workflow;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "approval_tasks")
public class ApprovalTask extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 80)
    private String module;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "requester_id")
    private Long requesterId;

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "actioned_at")
    private LocalDateTime actionedAt;

    @Column(length = 1000)
    private String remarks;

    private Integer priority = 3;

    @Column(name = "workflow_instance_id")
    private Long workflowInstanceId;

    @Column(name = "step_key", length = 80)
    private String stepKey;

    @Column(name = "assignee_role", length = 80)
    private String assigneeRole;
}
