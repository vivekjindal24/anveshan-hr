package com.example.hrms.modules.organization;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/organization/holidays")
public class HolidayController extends CrudController<Holiday> {

    public HolidayController(HolidayRepository repository, ObjectMapper objectMapper) {
        super(Holiday.class, repository, objectMapper);
    }
}
