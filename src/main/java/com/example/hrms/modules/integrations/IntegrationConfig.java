package com.example.hrms.modules.integrations;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "integration_configs")
public class IntegrationConfig extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 60)
    private String type;

    @Column(name = "enabled")
    private boolean enabled = false;

    @Column(length = 500)
    private String endpoint;

    @Column(name = "auth_type", length = 40)
    private String authType = "NONE";

    @Column(name = "credentials_ref", length = 200)
    private String credentialsRef;

    @Column(name = "sync_frequency", length = 40)
    private String syncFrequency = "MANUAL";

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    @Column(length = 20)
    private String status = "IDLE";
}
