package com.example.hrms.modules.attendance;

import com.example.hrms.common.BaseRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends BaseRepository<AttendanceRecord> {

    Optional<AttendanceRecord> findByTenantIdAndEmployeeIdAndAttendanceDate(
            String tenantId, Long employeeId, LocalDate attendanceDate);

    List<AttendanceRecord> findByTenantIdAndAttendanceDateBetween(
            String tenantId, LocalDate from, LocalDate to);

    List<AttendanceRecord> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);
}
