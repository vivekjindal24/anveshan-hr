package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "onboarding_tasks")
public class OnboardingTask extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "onboarding_case_id", nullable = false)
    private Long onboardingCaseId;

    @Column(name = "template_key", length = 80)
    private String templateKey;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "assignee_type", nullable = false, length = 40)
    private String assigneeType = "HR";

    @Column(name = "assignee_id")
    private Long assigneeId;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "evidence_file_id")
    private Long evidenceFileId;

    @Column(length = 1000)
    private String remarks;
}
