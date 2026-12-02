package com.example.hrms.modules.employee;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController extends CrudController<Employee> {

    private final EmployeeRepository employeeRepository;

    public EmployeeController(EmployeeRepository repository, ObjectMapper objectMapper) {
        super(Employee.class, repository, objectMapper);
        this.employeeRepository = repository;
    }

    @GetMapping("/by-status")
    public Page<Employee> byStatus(@RequestParam String status, Pageable pageable) {
        return employeeRepository.findByTenantIdAndStatus(
                com.example.hrms.common.TenantContext.currentTenant(), status, pageable);
    }
}
