package com.example.hrms.modules.organization;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "job_profiles")
public class JobProfile extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "job_family_id")
    private Long jobFamilyId;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(name = "grade_id")
    private Long gradeId;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
