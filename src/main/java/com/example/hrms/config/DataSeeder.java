package com.example.hrms.config;

import com.example.hrms.common.TenantContext;
import com.example.hrms.common.records.GenericRecord;
import com.example.hrms.common.records.GenericRecordRepository;
import com.example.hrms.modules.attendance.Shift;
import com.example.hrms.modules.attendance.ShiftRepository;
import com.example.hrms.modules.employee.Employee;
import com.example.hrms.modules.employee.EmployeeRepository;
import com.example.hrms.modules.integrations.IntegrationConfig;
import com.example.hrms.modules.integrations.IntegrationConfigRepository;
import com.example.hrms.modules.leave.LeaveBalance;
import com.example.hrms.modules.leave.LeaveBalanceRepository;
import com.example.hrms.modules.leave.LeaveType;
import com.example.hrms.modules.leave.LeaveTypeRepository;
import com.example.hrms.modules.offboarding.OffboardingService;
import com.example.hrms.modules.offboarding.ResignationRequest;
import com.example.hrms.modules.offboarding.ResignationRequestRepository;
import com.example.hrms.modules.organization.Holiday;
import com.example.hrms.modules.organization.HolidayRepository;
import com.example.hrms.modules.organization.OrgUnit;
import com.example.hrms.modules.organization.OrgUnitRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Component
@Profile("web")
public class DataSeeder implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DataSeeder.class);

    private final OrgUnitRepository orgUnitRepository;
    private final HolidayRepository holidayRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository balanceRepository;
    private final ShiftRepository shiftRepository;
    private final IntegrationConfigRepository integrationRepository;
    private final GenericRecordRepository recordRepository;
    private final OffboardingService offboardingService;
    private final ResignationRequestRepository resignationRepository;
    private final TransactionTemplate transactionTemplate;

    private final boolean seedEnabled;

    public DataSeeder(@org.springframework.beans.factory.annotation.Value("${app.seed.enabled:false}") boolean seedEnabled,
                      OrgUnitRepository orgUnitRepository, HolidayRepository holidayRepository,
                      LeaveTypeRepository leaveTypeRepository, EmployeeRepository employeeRepository,
                      LeaveBalanceRepository balanceRepository, ShiftRepository shiftRepository,
                       IntegrationConfigRepository integrationRepository,
                       GenericRecordRepository recordRepository,
                       OffboardingService offboardingService,
                       ResignationRequestRepository resignationRepository,
                       PlatformTransactionManager transactionManager) {

        this.seedEnabled = seedEnabled;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.orgUnitRepository = orgUnitRepository;
        this.holidayRepository = holidayRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.employeeRepository = employeeRepository;
        this.balanceRepository = balanceRepository;
        this.shiftRepository = shiftRepository;
        this.integrationRepository = integrationRepository;
        this.recordRepository = recordRepository;
        this.offboardingService = offboardingService;
        this.resignationRepository = resignationRepository;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        TenantContext.set(TenantContext.DEFAULT_TENANT);
        try {
            transactionTemplate.executeWithoutResult(status -> seedDefaultTenant());
        } finally {
            TenantContext.clear();
        }
    }

    private void seedDefaultTenant() {
        String tenant = TenantContext.DEFAULT_TENANT;
        Map<String, Long> departments = seedOrgUnits(tenant);
        seedHolidays(tenant);
        Map<String, Long> leaveTypes = seedLeaveTypes(tenant);
        seedShifts(tenant);
        seedEmployees(tenant, departments, leaveTypes);
        seedIntegrations(tenant);
        seedGenericRecords(tenant);
        seedOffboarding(tenant);
        LOG.info("HRMS seed data completed for tenant {}", tenant);
    }

    private Map<String, Long> seedOrgUnits(String tenant) {
        Map<String, Long> ids = new HashMap<>();
        if (orgUnitRepository.countByTenantId(tenant) > 0) {
            for (OrgUnit unit : orgUnitRepository.findByTenantId(tenant)) {
                ids.put(unit.getType() + ":" + unit.getName(), unit.getId());
            }
            return ids;
        }
        ids.put("create", createOrgUnit(tenant, "DEPARTMENT", "Engineering", "ENG"));
        ids.put("hr", createOrgUnit(tenant, "DEPARTMENT", "Human Resources", "HR"));
        ids.put("finance", createOrgUnit(tenant, "DEPARTMENT", "Finance", "FIN"));
        createOrgUnit(tenant, "DESIGNATION", "Software Engineer", "SWE");
        createOrgUnit(tenant, "DESIGNATION", "HR Manager", "HRM");
        createOrgUnit(tenant, "BRANCH", "Head Office", "HQ");
        return ids;
    }

    private Long createOrgUnit(String tenant, String type, String name, String code) {
        OrgUnit unit = new OrgUnit();
        unit.setTenantId(tenant);
        unit.setType(type);
        unit.setName(name);
        unit.setCode(code);
        return orgUnitRepository.save(unit).getId();
    }

    private void seedHolidays(String tenant) {
        if (holidayRepository.countByTenantId(tenant) > 0) {
            return;
        }
        Holiday holiday = new Holiday();
        holiday.setTenantId(tenant);
        holiday.setName("New Year");
        holiday.setHolidayDate(LocalDate.of(LocalDate.now().getYear(), 1, 1));
        holiday.setHolidayType("PUBLIC");
        holidayRepository.save(holiday);
    }

    private Map<String, Long> seedLeaveTypes(String tenant) {
        Map<String, Long> ids = new HashMap<>();
        if (leaveTypeRepository.countByTenantId(tenant) > 0) {
            for (LeaveType type : leaveTypeRepository.findByTenantId(tenant)) {
                ids.put(type.getCode(), type.getId());
            }
            return ids;
        }
        ids.put("CL", createLeaveType(tenant, "Casual Leave", "CL", 12));
        ids.put("SL", createLeaveType(tenant, "Sick Leave", "SL", 10));
        ids.put("EL", createLeaveType(tenant, "Earned Leave", "EL", 15));
        return ids;
    }

    private Long createLeaveType(String tenant, String name, String code, int quota) {
        LeaveType type = new LeaveType();
        type.setTenantId(tenant);
        type.setName(name);
        type.setCode(code);
        type.setAnnualQuota(BigDecimal.valueOf(quota));
        return leaveTypeRepository.save(type).getId();
    }

    private void seedShifts(String tenant) {
        if (shiftRepository.countByTenantId(tenant) > 0) {
            return;
        }
        Shift shift = new Shift();
        shift.setTenantId(tenant);
        shift.setName("General Shift");
        shift.setStartTime(LocalTime.of(9, 0));
        shift.setEndTime(LocalTime.of(18, 0));
        shift.setGraceMinutes(15);
        shiftRepository.save(shift);
    }

    private void seedEmployees(String tenant, Map<String, Long> departments, Map<String, Long> leaveTypes) {
        if (employeeRepository.countByTenantId(tenant) > 0) {
            return;
        }
        String[][] people = {
                {"EMP001", "Aarav", "Sharma", "aarav@example.com"},
                {"EMP002", "Diya", "Verma", "diya@example.com"},
                {"EMP003", "Kabir", "Mehta", "kabir@example.com"}
        };
        int index = 0;
        for (String[] person : people) {
            Employee employee = new Employee();
            employee.setTenantId(tenant);
            employee.setEmployeeCode(person[0]);
            employee.setFirstName(person[1]);
            employee.setLastName(person[2]);
            employee.setEmail(person[3]);
            employee.setPhone("990000000" + index);
            employee.setDateOfJoining(LocalDate.now().minusMonths(6 + index));
            employee.setStatus("ACTIVE");
            employee.setEmploymentType("FULL_TIME");
            employee.setDepartmentId(departments.get(index == 0 ? "create" : "hr"));
            employee.setBasicSalary(BigDecimal.valueOf(50000 + index * 5000));
            employee.setAllowances(BigDecimal.valueOf(10000));
            employee.setDeductions(BigDecimal.valueOf(2000));
            Employee saved = employeeRepository.save(employee);

            for (Map.Entry<String, Long> entry : leaveTypes.entrySet()) {
                LeaveBalance balance = new LeaveBalance();
                balance.setTenantId(tenant);
                balance.setEmployeeId(saved.getId());
                balance.setLeaveTypeId(entry.getValue());
                balance.setYear(LocalDate.now().getYear());
                balance.setAccrued(BigDecimal.valueOf(entry.getKey().equals("CL") ? 12 : entry.getKey().equals("SL") ? 10 : 15));
                balanceRepository.save(balance);
            }
            index++;
        }
    }

    private void seedIntegrations(String tenant) {
        if (integrationRepository.countByTenantId(tenant) > 0) {
            return;
        }
        IntegrationConfig config = new IntegrationConfig();
        config.setTenantId(tenant);
        config.setName("Biometric Device Sync");
        config.setType("BIOMETRIC");
        config.setEnabled(true);
        config.setAuthType("API_KEY");
        config.setCredentialsRef("ENV:BIOMETRIC_API_KEY");
        config.setEndpoint("https://example.invalid/biometric/sync");
        integrationRepository.save(config);
    }

    private void seedGenericRecords(String tenant) {
        if (recordRepository.countByTenantId(tenant) > 0) {
            return;
        }
        GenericRecord bulletin = new GenericRecord();
        bulletin.setTenantId(tenant);
        bulletin.setModule("communication");
        bulletin.setRecordType("BULLETIN");
        bulletin.setTitle("Welcome to the HRMS");
        bulletin.setStatus("PUBLISHED");
        bulletin.setAttributes(Collections.singletonMap("body", "Please update your profile and documents."));
        recordRepository.save(bulletin);

        GenericRecord policy = new GenericRecord();
        policy.setTenantId(tenant);
        policy.setModule("settings");
        policy.setRecordType("POLICY");
        policy.setTitle("Leave Policy");
        policy.setStatus("ACTIVE");
        policy.setAttributes(Collections.singletonMap("description", "Casual, sick and earned leaves are available."));
        recordRepository.save(policy);
    }

    private void seedOffboarding(String tenant) {
        if (resignationRepository.countByTenantId(tenant) > 0) {
            return;
        }
        Employee employee = employeeRepository.findByTenantIdAndEmployeeCode(tenant, "EMP003").orElse(null);
        if (employee == null) {
            return;
        }
        ResignationRequest request = new ResignationRequest();
        request.setTenantId(tenant);
        request.setEmployeeId(employee.getId());
        request.setResignationDate(LocalDate.now().minusDays(2));
        request.setLastWorkingDate(LocalDate.now().plusDays(28));
        request.setNoticePeriodDays(30);
        request.setReason("Career move");
        offboardingService.submit(request);
    }
}
