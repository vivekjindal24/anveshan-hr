package com.example.hrms.modules.attendance;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/attendance/shifts")
public class ShiftController extends CrudController<Shift> {

    public ShiftController(ShiftRepository repository, ObjectMapper objectMapper) {
        super(Shift.class, repository, objectMapper);
    }
}
