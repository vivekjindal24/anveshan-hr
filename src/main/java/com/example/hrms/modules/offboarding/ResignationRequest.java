package com.example.hrms.modules.offboarding;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "resignation_requests", indexes = {
        @Index(name = "idx_resignation_tenant_status", columnList = "tenant_id, status"),
        @Index(name = "idx_resignation_tenant_employee", columnList = "tenant_id, employee_id")
})
public class ResignationRequest extends BaseEntity {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "manager_id")
    private Long managerId;

    @Column(name = "resignation_date", nullable = false)
    private LocalDate resignationDate;

    @Column(name = "last_working_date", nullable = false)
    private LocalDate lastWorkingDate;

    @Column(name = "notice_period_days")
    private Integer noticePeriodDays;

    @Column(length = 1000)
    private String reason;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "approver_id")
    private Long approverId;

    @Column(name = "actioned_at")
    private LocalDateTime actionedAt;

    @Column(length = 1000)
    private String remarks;

    @Column(name = "last_salary", precision = 14, scale = 2)
    private BigDecimal lastSalary = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal gratuity = BigDecimal.ZERO;

    @Column(name = "leave_encashment", precision = 14, scale = 2)
    private BigDecimal leaveEncashment = BigDecimal.ZERO;

    @Column(name = "notice_pay_recovery", precision = 14, scale = 2)
    private BigDecimal noticePayRecovery = BigDecimal.ZERO;

    @Column(name = "other_deductions", precision = 14, scale = 2)
    private BigDecimal otherDeductions = BigDecimal.ZERO;

    @Column(name = "net_payable", precision = 14, scale = 2)
    private BigDecimal netPayable = BigDecimal.ZERO;

    @Column(name = "settlement_remarks", length = 1000)
    private String settlementRemarks;

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
