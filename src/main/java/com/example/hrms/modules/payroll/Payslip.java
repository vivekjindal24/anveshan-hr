package com.example.hrms.modules.payroll;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "payslips")
public class Payslip extends BaseEntity {

    @Column(name = "payroll_run_id")
    private Long payrollRunId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private Integer month;

    @Column(nullable = false)
    private Integer year;

    @Column(precision = 14, scale = 2)
    private BigDecimal basic = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal deductions = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal tax = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal gross = BigDecimal.ZERO;

    @Column(precision = 14, scale = 2)
    private BigDecimal net = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = "GENERATED";

    @Column(name = "document_key", length = 200)
    private String documentKey;
}
