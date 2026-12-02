package com.example.hrms.modules.attendance;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "attendance_records")
public class AttendanceRecord extends BaseEntity {

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(nullable = false)
    private LocalDate attendanceDate;

    @Column(name = "check_in")
    private LocalDateTime checkIn;

    @Column(name = "check_out")
    private LocalDateTime checkOut;

    @Column(precision = 6, scale = 2)
    private BigDecimal hours = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = "PRESENT";

    @Column(length = 40)
    private String source = "WEB";

    @Column(length = 200)
    private String location;

    @Column(length = 500)
    private String remarks;
}
