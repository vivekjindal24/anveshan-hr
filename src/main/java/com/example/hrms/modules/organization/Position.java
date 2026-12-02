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
@Table(name = "positions")
public class Position extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "legal_entity_id")
    private Long legalEntityId;

    @Column(name = "org_unit_id")
    private Long orgUnitId;

    @Column(name = "job_profile_id")
    private Long jobProfileId;

    @Column(name = "location_id")
    private Long locationId;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false)
    private Integer headcount = 1;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";
}
