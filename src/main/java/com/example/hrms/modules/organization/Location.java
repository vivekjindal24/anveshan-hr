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
@Table(name = "locations")
public class Location extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "legal_entity_id")
    private Long legalEntityId;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(nullable = false, length = 40)
    private String code;

    @Column(length = 500)
    private String address;

    @Column(name = "state_code", length = 8)
    private String stateCode;

    @Column(nullable = false, length = 80)
    private String country = "India";

    @Column(nullable = false, length = 80)
    private String timezone = "Asia/Kolkata";

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
