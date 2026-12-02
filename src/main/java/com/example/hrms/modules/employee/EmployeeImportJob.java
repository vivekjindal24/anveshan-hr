package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseEntity;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "employee_import_jobs")
public class EmployeeImportJob extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(nullable = false, length = 30)
    private String status = "COMPLETED";

    @Column(name = "total_rows", nullable = false)
    private Integer totalRows = 0;

    @Column(name = "success_rows", nullable = false)
    private Integer successRows = 0;

    @Column(name = "failed_rows", nullable = false)
    private Integer failedRows = 0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "results_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> results = new HashMap<>();

    @Column(name = "error_message", length = 2000)
    private String errorMessage;
}
