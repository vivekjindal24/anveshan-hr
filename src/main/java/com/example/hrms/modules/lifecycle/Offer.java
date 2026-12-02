package com.example.hrms.modules.lifecycle;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "offers")
public class Offer extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "candidate_name", nullable = false, length = 160)
    private String candidateName;

    @Column(name = "candidate_email", length = 200)
    private String candidateEmail;

    @Column(name = "candidate_phone", length = 40)
    private String candidatePhone;

    @Column(name = "legal_entity_id")
    private Long legalEntityId;

    @Column(name = "job_profile_id")
    private Long jobProfileId;

    @Column(name = "position_id")
    private Long positionId;

    @Column(name = "location_id")
    private Long locationId;

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @Column(name = "offered_ctc", nullable = false, precision = 14, scale = 2)
    private BigDecimal offeredCtc;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Column(name = "approved_by", length = 120)
    private String approvedBy;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "declined_at")
    private LocalDateTime declinedAt;

    @Column(name = "document_instance_id")
    private Long documentInstanceId;

    @Column(name = "onboarding_case_id")
    private Long onboardingCaseId;
}
