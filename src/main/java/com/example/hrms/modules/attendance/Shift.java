package com.example.hrms.modules.attendance;

import com.example.hrms.common.BaseEntity;
import lombok.Getter;
import lombok.Setter;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalTime;

@Getter
@Setter
@Entity
@Table(name = "shifts")
public class Shift extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "grace_minutes")
    private Integer graceMinutes = 15;

    @Column(name = "weekly_off_days", length = 40)
    private String weeklyOffDays = "SAT,SUN";

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";
}
