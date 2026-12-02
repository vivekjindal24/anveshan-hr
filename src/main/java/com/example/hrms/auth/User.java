package com.example.hrms.auth;

import com.example.hrms.common.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "app_users",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_app_users_tenant_username", columnNames = {"tenant_id", "username"}),
                @UniqueConstraint(name = "uk_app_users_subject", columnNames = {"keycloak_subject"})
        })
public class User extends BaseEntity {

    @Column(name = "keycloak_subject", nullable = false, length = 120)
    private String subject;

    @Column(nullable = false, length = 100)
    private String username;

    @Column(length = 150)
    private String email;

    @Column(name = "full_name", length = 150)
    private String fullName;

    @Column(name = "employee_code", length = 50)
    private String employeeCode;

    @Column(length = 30, nullable = false)
    private String status = "ACTIVE";

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role", nullable = false, length = 80)
    private Set<String> roles = new HashSet<>();
}
