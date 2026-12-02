package com.example.hrms.modules.leave;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/leave/balances")
public class LeaveBalanceController extends CrudController<LeaveBalance> {

    public LeaveBalanceController(LeaveBalanceRepository repository, ObjectMapper objectMapper) {
        super(LeaveBalance.class, repository, objectMapper);
    }
}
