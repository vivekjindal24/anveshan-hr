package com.example.hrms.modules.assets;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "assets")
public class Asset extends BaseEntity {

    @Column(name = "asset_code", nullable = false, length = 50)
    private String assetCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 80)
    private String category;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @Column(name = "purchase_date")
    private LocalDate purchaseDate;

    @Column(precision = 14, scale = 2)
    private BigDecimal value = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = "AVAILABLE";

    @Column(name = "custodian_id")
    private Long custodianId;
}
