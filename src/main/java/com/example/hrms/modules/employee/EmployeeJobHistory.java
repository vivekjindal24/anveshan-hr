package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "employee_job_history")
public class EmployeeJobHistory extends BaseEntity {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "org_unit_id")
    private Long orgUnitId;

    @Column(name = "position_id")
    private Long positionId;

    @Column(name = "job_profile_id")
    private Long jobProfileId;

    @Column(name = "manager_id")
    private Long managerId;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;

    @Column(name = "effective_to")
    private LocalDate effectiveTo;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt = LocalDateTime.now();

    @Column(name = "supersedes_id")
    private Long supersedesId;

    @Column(nullable = false, length = 30)
    private String status = "ACTIVE";
}
