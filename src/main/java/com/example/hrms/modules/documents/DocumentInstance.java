package com.example.hrms.modules.documents;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "document_instances")
public class DocumentInstance extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "template_id")
    private Long templateId;

    @Column(name = "template_version")
    private Integer templateVersion;

    @Column(name = "document_type", nullable = false, length = 80)
    private String documentType;

    @Column(name = "employee_id")
    private Long employeeId;

    @Column(name = "offer_id")
    private Long offerId;

    @Column(name = "offboarding_case_id")
    private Long offboardingCaseId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "merge_data_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> mergeData = new HashMap<>();

    @Column(name = "storage_key", nullable = false, length = 300)
    private String storageKey;

    @Column(name = "original_name", nullable = false, length = 250)
    private String originalName;

    @Column(name = "content_type", nullable = false, length = 120)
    private String contentType = "application/pdf";

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(nullable = false, length = 30)
    private String status = "GENERATED";

    @Column(name = "issued_on", nullable = false)
    private LocalDate issuedOn;

    @Column(name = "signed_at")
    private LocalDateTime signedAt;

    @Column(name = "voided_at")
    private LocalDateTime voidedAt;

    @Column(name = "verification_nonce")
    private UUID verificationNonce;

    @Column(name = "verification_expires_at")
    private LocalDateTime verificationExpiresAt;
}
