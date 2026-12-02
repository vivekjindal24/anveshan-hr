package com.example.hrms.modules.leave;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/leave/requests")
public class LeaveRequestController extends CrudController<LeaveRequest> {

    private final LeaveService leaveService;

    public LeaveRequestController(LeaveRequestRepository repository, ObjectMapper objectMapper,
                                  LeaveService leaveService) {
        super(LeaveRequest.class, repository, objectMapper);
        this.leaveService = leaveService;
    }

    @PostMapping("/apply")
    public LeaveRequest apply(@RequestBody LeaveRequest request) {
        return leaveService.apply(request);
    }

    @PostMapping("/{id}/approve")
    public LeaveRequest approve(@PathVariable Long id,
                                @RequestParam(required = false) Long approverId,
                                @RequestParam(required = false) String remarks) {
        return leaveService.approve(id, approverId, remarks);
    }

    @PostMapping("/{id}/reject")
    public LeaveRequest reject(@PathVariable Long id,
                               @RequestParam(required = false) Long approverId,
                               @RequestParam(required = false) String remarks) {
        return leaveService.reject(id, approverId, remarks);
    }

    @GetMapping("/employee/{employeeId}")
    public java.util.List<LeaveRequest> byEmployee(@PathVariable Long employeeId) {
        return leaveService.byEmployee(employeeId);
    }
}
