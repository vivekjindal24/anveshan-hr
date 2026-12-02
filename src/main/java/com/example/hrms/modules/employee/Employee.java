package com.example.hrms.modules.employee;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "employees")
public class Employee extends BaseEntity {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId = UUID.randomUUID();

    @Column(name = "employee_code", nullable = false, length = 40)
    private String employeeCode;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", length = 100)
    private String lastName;

    @Column(length = 150)
    private String email;

    @Column(length = 40)
    private String phone;

    @Column(length = 20)
    private String gender;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "date_of_joining")
    private LocalDate dateOfJoining;

    @Column(name = "date_of_confirmation")
    private LocalDate dateOfConfirmation;

    @Column(name = "probation_end_date")
    private LocalDate probationEndDate;

    @Column(name = "employment_type", length = 40)
    private String employmentType = "FULL_TIME";

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "designation_id")
    private Long designationId;

    @Column(name = "branch_id")
    private Long branchId;

    @Column(name = "manager_id")
    private Long managerId;

    @Column(name = "legal_entity_id")
    private Long legalEntityId;

    @Column(name = "position_id")
    private Long positionId;

    @Column(name = "job_profile_id")
    private Long jobProfileId;

    @Column(name = "cost_center_id")
    private Long costCenterId;

    @Column(name = "work_location", length = 120)
    private String workLocation;

    @Column(name = "basic_salary", precision = 14, scale = 2)
    private BigDecimal basicSalary = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal deductions = BigDecimal.ZERO;

    @Column(name = "bank_account", length = 60)
    private String bankAccount;

    @Column(name = "pan_number", length = 30)
    private String panNumber;

    @Column(length = 500)
    private String address;
}
