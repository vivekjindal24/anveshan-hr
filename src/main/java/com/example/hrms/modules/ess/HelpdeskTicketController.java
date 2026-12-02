package com.example.hrms.modules.ess;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ess/tickets")
public class HelpdeskTicketController extends CrudController<HelpdeskTicket> {

    private final HelpdeskTicketRepository repository;

    public HelpdeskTicketController(HelpdeskTicketRepository repository, ObjectMapper objectMapper) {
        super(HelpdeskTicket.class, repository, objectMapper);
        this.repository = repository;
    }

    @GetMapping("/employee/{employeeId}")
    public List<HelpdeskTicket> byEmployee(@org.springframework.web.bind.annotation.PathVariable Long employeeId) {
        return repository.findByTenantIdAndEmployeeId(
                com.example.hrms.common.TenantContext.currentTenant(), employeeId);
    }
}
