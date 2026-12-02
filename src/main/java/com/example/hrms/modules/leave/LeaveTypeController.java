package com.example.hrms.modules.leave;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leave/types")
public class LeaveTypeController extends CrudController<LeaveType> {

    public LeaveTypeController(LeaveTypeRepository repository, ObjectMapper objectMapper) {
        super(LeaveType.class, repository, objectMapper);
    }
}
