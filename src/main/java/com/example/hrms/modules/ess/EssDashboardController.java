package com.example.hrms.modules.ess;

import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.attendance.AttendanceRecord;
import com.example.hrms.modules.attendance.AttendanceRecordRepository;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.leave.LeaveBalance;
import com.example.hrms.modules.leave.LeaveBalanceRepository;
import com.example.hrms.modules.payroll.Payslip;
import com.example.hrms.modules.payroll.PayslipRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.hrms.common.ApiException;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ess")
public class EssDashboardController {

    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository balanceRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final PayslipRepository payslipRepository;

    public EssDashboardController(EmployeeRepository employeeRepository,
                                  LeaveBalanceRepository balanceRepository,
                                  AttendanceRecordRepository attendanceRepository,
                                  PayslipRepository payslipRepository) {
        this.employeeRepository = employeeRepository;
        this.balanceRepository = balanceRepository;
        this.attendanceRepository = attendanceRepository;
        this.payslipRepository = payslipRepository;
    }

    @GetMapping("/dashboard/{employeeId}")
    public Map<String, Object> dashboard(@PathVariable Long employeeId) {
        String tenant = TenantContext.currentTenant();
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        List<LeaveBalance> balances = balanceRepository.findByTenantIdAndEmployeeIdAndYear(
                tenant, employeeId, LocalDate.now().getYear());
        List<AttendanceRecord> attendance = attendanceRepository.findByTenantIdAndEmployeeId(tenant, employeeId);
        List<Payslip> payslips = payslipRepository.findByTenantIdAndEmployeeId(tenant, employeeId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("employee", employee);
        result.put("leaveBalances", balances);
        result.put("recentAttendance", attendance.size() > 10
                ? attendance.subList(attendance.size() - 10, attendance.size()) : attendance);
        result.put("payslips", payslips);
        return result;
    }
}
