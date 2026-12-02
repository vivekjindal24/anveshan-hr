package com.example.hrms.modules.organization;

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
@Table(name = "org_units")
public class OrgUnit extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(nullable = false, length = 40)
    private String type;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 40)
    private String code;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "head_employee_id")
    private Long headEmployeeId;

    @Column(name = "cost_center", length = 60)
    private String costCenter;

    @Column(name = "legal_entity_id")
    private Long legalEntityId;

    @Column(name = "effective_from")
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";
}
