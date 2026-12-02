package com.example.hrms.modules.leave;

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
@Table(name = "leave_balances")
public class LeaveBalance extends BaseEntity {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "leave_type_id", nullable = false)
    private Long leaveTypeId;

    @Column(nullable = false)
    private Integer year;

    @Column(precision = 8, scale = 2)
    private BigDecimal opening = BigDecimal.ZERO;

    @Column(precision = 8, scale = 2)
    private BigDecimal accrued = BigDecimal.ZERO;

    @Column(precision = 8, scale = 2)
    private BigDecimal used = BigDecimal.ZERO;

    @Column(precision = 8, scale = 2)
    private BigDecimal pending = BigDecimal.ZERO;

    public BigDecimal available() {
        return opening.add(accrued).subtract(used).subtract(pending);
    }
}
