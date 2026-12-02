package com.example.hrms.modules.attendance;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance/records")
public class AttendanceRecordController extends CrudController<AttendanceRecord> {

    private final AttendanceService attendanceService;

    public AttendanceRecordController(AttendanceRecordRepository repository, ObjectMapper objectMapper,
                                      AttendanceService attendanceService) {
        super(AttendanceRecord.class, repository, objectMapper);
        this.attendanceService = attendanceService;
    }

    @PostMapping("/check-in")
    public AttendanceRecord checkIn(@RequestParam Long employeeId,
                                    @RequestParam(required = false) String source,
                                    @RequestParam(required = false) String location) {
        return attendanceService.checkIn(employeeId, source, location);
    }

    @PostMapping("/check-out")
    public AttendanceRecord checkOut(@RequestParam Long employeeId) {
        return attendanceService.checkOut(employeeId);
    }

    @GetMapping("/range")
    public List<AttendanceRecord> range(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return attendanceService.range(from, to);
    }
}
