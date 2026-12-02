package com.example.hrms.modules.documents;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "documents")
public class Document extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "employee_id")
    private Long employeeId;

    @Column(length = 80)
    private String category;

    @Column(name = "file_name", length = 250)
    private String fileName;

    @Column(name = "content_type", length = 120)
    private String contentType;

    private Long size;

    @Column(name = "storage_key", length = 300)
    private String storageKey;

    @Column(name = "document_version")
    private Integer documentVersion = 1;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "issued_on")
    private LocalDate issuedOn;

    @Column(name = "expires_on")
    private LocalDate expiresOn;
}
