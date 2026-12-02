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
@Table(name = "leave_types")
public class LeaveType extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(name = "annual_quota", precision = 6, scale = 2)
    private BigDecimal annualQuota = BigDecimal.ZERO;

    @Column(name = "carry_forward")
    private boolean carryForward;

    @Column(name = "encashable")
    private boolean encashable;

    @Column(name = "requires_approval")
    private boolean requiresApproval = true;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";
}
