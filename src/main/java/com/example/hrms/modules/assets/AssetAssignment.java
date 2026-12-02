package com.example.hrms.modules.assets;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "asset_assignments")
public class AssetAssignment extends BaseEntity {

    @Column(name = "asset_id", nullable = false)
    private Long assetId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "assigned_on", nullable = false)
    private LocalDate assignedOn = LocalDate.now();

    @Column(name = "returned_on")
    private LocalDate returnedOn;

    @Column(nullable = false, length = 20)
    private String status = "ASSIGNED";

    @Column(length = 500)
    private String remarks;
}
