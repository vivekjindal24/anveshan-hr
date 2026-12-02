package com.example.hrms.modules.attendance;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AttendanceService {

    private final AttendanceRecordRepository repository;

    public AttendanceService(AttendanceRecordRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AttendanceRecord checkIn(Long employeeId, String source, String location) {
        LocalDate today = LocalDate.now();
        AttendanceRecord record = repository.findByTenantIdAndEmployeeIdAndAttendanceDate(
                TenantContext.currentTenant(), employeeId, today).orElseGet(AttendanceRecord::new);
        if (record.getCheckIn() != null) {
            throw new ApiException("Already checked in for today");
        }
        record.setEmployeeId(employeeId);
        record.setAttendanceDate(today);
        record.setCheckIn(LocalDateTime.now());
        record.setStatus("PRESENT");
        record.setSource(source == null ? "WEB" : source);
        record.setLocation(location);
        return repository.save(record);
    }

    @Transactional
    public AttendanceRecord checkOut(Long employeeId) {
        LocalDate today = LocalDate.now();
        AttendanceRecord record = repository.findByTenantIdAndEmployeeIdAndAttendanceDate(
                        TenantContext.currentTenant(), employeeId, today)
                .orElseThrow(() -> new ApiException("No check-in found for today"));
        if (record.getCheckOut() != null) {
            throw new ApiException("Already checked out for today");
        }
        record.setCheckOut(LocalDateTime.now());
        long minutes = Duration.between(record.getCheckIn(), record.getCheckOut()).toMinutes();
        record.setHours(BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP));
        return repository.save(record);
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecord> range(LocalDate from, LocalDate to) {
        return repository.findByTenantIdAndAttendanceDateBetween(TenantContext.currentTenant(), from, to);
    }
}
