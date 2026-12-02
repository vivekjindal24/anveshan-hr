package com.example.hrms.modules.employee;

import com.example.hrms.auth.PermissionService;
import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import com.example.hrms.modules.organization.CostCenterRepository;
import com.example.hrms.modules.organization.JobProfileRepository;
import com.example.hrms.modules.organization.OrgCatalogService;
import com.example.hrms.modules.organization.OrgUnitRepository;
import com.example.hrms.modules.organization.PositionRepository;
import com.example.hrms.modules.platform.AuditService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class EmployeeV1Service {

    private final EmployeeRepository employeeRepository;
    private final EmployeeJobHistoryRepository jobHistoryRepository;
    private final EmployeeCompensationHistoryRepository compensationRepository;
    private final EmployeeImportJobRepository importJobRepository;
    private final OrgUnitRepository orgUnitRepository;
    private final PositionRepository positionRepository;
    private final JobProfileRepository jobProfileRepository;
    private final CostCenterRepository costCenterRepository;
    private final OrgCatalogService orgCatalogService;
    private final PermissionService permissions;
    private final AuditService auditService;
    private final TransactionTemplate transactionTemplate;

    public EmployeeV1Service(EmployeeRepository employeeRepository,
                             EmployeeJobHistoryRepository jobHistoryRepository,
                             EmployeeCompensationHistoryRepository compensationRepository,
                             EmployeeImportJobRepository importJobRepository,
                             OrgUnitRepository orgUnitRepository,
                             PositionRepository positionRepository,
                             JobProfileRepository jobProfileRepository,
                             CostCenterRepository costCenterRepository,
                             OrgCatalogService orgCatalogService,
                             PermissionService permissions,
                             AuditService auditService,
                             TransactionTemplate transactionTemplate) {
        this.employeeRepository = employeeRepository;
        this.jobHistoryRepository = jobHistoryRepository;
        this.compensationRepository = compensationRepository;
        this.importJobRepository = importJobRepository;
        this.orgUnitRepository = orgUnitRepository;
        this.positionRepository = positionRepository;
        this.jobProfileRepository = jobProfileRepository;
        this.costCenterRepository = costCenterRepository;
        this.orgCatalogService = orgCatalogService;
        this.permissions = permissions;
        this.auditService = auditService;
        this.transactionTemplate = transactionTemplate;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> list(String search, String status, Pageable pageable) {
        String tenant = tenant();
        Specification<Employee> specification = (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("tenantId"), tenant));
            if (status != null && !status.isBlank()) {
                predicates.add(builder.equal(builder.upper(root.get("status")), status.toUpperCase()));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("employeeCode")), pattern),
                        builder.like(builder.lower(root.get("firstName")), pattern),
                        builder.like(builder.lower(root.get("lastName")), pattern),
                        builder.like(builder.lower(root.get("email")), pattern)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        return employeeRepository.findAll(specification, pageable).map(this::view);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> get(UUID publicId) {
        return view(require(publicId));
    }

    @Transactional
    public Map<String, Object> create(EmployeeRequest request) {
        Map<String, Object> result = transactionTemplate.execute(status -> createOne(request));
        auditService.record("employee.create", "EMPLOYEE", String.valueOf(result.get("id")), "SUCCESS",
                Map.of("employeeCode", result.get("employeeCode")));
        return result;
    }

    @Transactional
    public Map<String, Object> update(UUID publicId, EmployeeRequest request) {
        Employee employee = require(publicId);
        boolean jobChanged = request.departmentId() != null || request.positionId() != null
                || request.jobProfileId() != null || request.managerId() != null;
        boolean compensationChanged = request.basicSalary() != null || request.allowances() != null;
        apply(employee, request, false);
        employee = employeeRepository.save(employee);
        if (jobChanged) {
            recordJobHistory(employee, LocalDate.now());
        }
        if (compensationChanged) {
            recordCompensationHistory(employee, LocalDate.now());
        }
        auditService.record("employee.update", "EMPLOYEE", employee.getPublicId().toString(), "SUCCESS",
                Map.of("employeeCode", employee.getEmployeeCode()));
        return view(employee);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> jobHistory(UUID publicId) {
        Employee employee = require(publicId);
        return jobHistoryRepository.findByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(
                tenant(), employee.getId()).stream().map(item -> {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("id", item.getId());
            view.put("effectiveFrom", item.getEffectiveFrom());
            view.put("effectiveTo", item.getEffectiveTo());
            view.put("status", item.getStatus());
            view.put("orgUnitId", publicId(item.getOrgUnitId(), "ORG_UNIT"));
            view.put("positionId", publicId(item.getPositionId(), "POSITION"));
            view.put("jobProfileId", publicId(item.getJobProfileId(), "JOB_PROFILE"));
            view.put("managerId", publicId(item.getManagerId(), "EMPLOYEE"));
            return view;
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> compensationHistory(UUID publicId) {
        Employee employee = require(publicId);
        return compensationRepository.findByTenantIdAndEmployeeIdOrderByEffectiveFromDesc(
                tenant(), employee.getId()).stream().map(item -> {
            Map<String, Object> view = new LinkedHashMap<>();
            view.put("id", item.getId());
            view.put("currency", item.getCurrency());
            view.put("annualCtc", item.getAnnualCtc());
            view.put("effectiveFrom", item.getEffectiveFrom());
            view.put("effectiveTo", item.getEffectiveTo());
            view.put("status", item.getStatus());
            return view;
        }).toList();
    }

    public Map<String, Object> importEmployees(List<EmployeeRequest> requests) {
        List<Map<String, Object>> created = new ArrayList<>();
        List<Map<String, Object>> errors = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            EmployeeRequest request = requests.get(index);
            try {
                Map<String, Object> result = transactionTemplate.execute(status -> createOne(request));
                created.add(Map.of("row", index + 1, "id", result.get("id")));
            } catch (RuntimeException exception) {
                errors.add(Map.of("row", index + 1, "message", exception.getMessage()));
            }
        }
        EmployeeImportJob job = new EmployeeImportJob();
        job.setTenantId(tenant());
        job.setStatus(errors.isEmpty() ? "COMPLETED" : (created.isEmpty() ? "FAILED" : "PARTIAL"));
        job.setTotalRows(requests.size());
        job.setSuccessRows(created.size());
        job.setFailedRows(errors.size());
        job.setResults(Map.of("created", created, "errors", errors));
        job = importJobRepository.save(job);
        auditService.record("employee.import", "EMPLOYEE_IMPORT", job.getPublicId().toString(),
                errors.isEmpty() ? "SUCCESS" : "PARTIAL",
                Map.of("total", requests.size(), "success", created.size(), "failed", errors.size()));
        return Map.of("id", job.getPublicId(), "status", job.getStatus(),
                "totalRows", job.getTotalRows(), "successRows", job.getSuccessRows(),
                "failedRows", job.getFailedRows(), "results", job.getResults());
    }

    private Map<String, Object> createOne(EmployeeRequest request) {
        if (request.employeeCode() == null || request.employeeCode().isBlank()
                || request.firstName() == null || request.firstName().isBlank()) {
            throw new ApiException("Employee code and first name are required");
        }
        if (employeeRepository.findByTenantIdAndEmployeeCode(tenant(), request.employeeCode().trim()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Employee code already exists");
        }
        Employee employee = new Employee();
        employee.setTenantId(tenant());
        employee.setStatus("ACTIVE");
        employee.setEmploymentType("FULL_TIME");
        employee.setDateOfJoining(LocalDate.now());
        apply(employee, request, true);
        employee = employeeRepository.save(employee);
        recordJobHistory(employee, employee.getDateOfJoining());
        recordCompensationHistory(employee, employee.getDateOfJoining());
        return view(employee);
    }

    private void apply(Employee employee, EmployeeRequest request, boolean creating) {
        if (request.employeeCode() != null) {
            employee.setEmployeeCode(request.employeeCode().trim());
        }
        if (request.firstName() != null) {
            employee.setFirstName(request.firstName().trim());
        }
        if (request.lastName() != null) {
            employee.setLastName(request.lastName());
        }
        if (request.email() != null) {
            employee.setEmail(request.email());
        }
        if (request.phone() != null) {
            employee.setPhone(request.phone());
        }
        if (request.gender() != null) {
            employee.setGender(request.gender());
        }
        if (request.dateOfBirth() != null) {
            employee.setDateOfBirth(request.dateOfBirth());
        }
        if (request.dateOfJoining() != null) {
            employee.setDateOfJoining(request.dateOfJoining());
        }
        if (request.dateOfConfirmation() != null) {
            employee.setDateOfConfirmation(request.dateOfConfirmation());
        }
        if (request.probationEndDate() != null) {
            employee.setProbationEndDate(request.probationEndDate());
        }
        if (request.employmentType() != null) {
            employee.setEmploymentType(request.employmentType());
        }
        if (request.status() != null) {
            employee.setStatus(request.status().toUpperCase());
        }
        if (request.departmentId() != null) {
            employee.setDepartmentId(orgCatalogService.resolveOrgUnit(request.departmentId()));
        }
        if (request.positionId() != null) {
            employee.setPositionId(orgCatalogService.resolvePosition(request.positionId()));
        }
        if (request.jobProfileId() != null) {
            employee.setJobProfileId(orgCatalogService.resolveJobProfile(request.jobProfileId()));
        }
        if (request.costCenterId() != null) {
            employee.setCostCenterId(orgCatalogService.resolveCostCenter(request.costCenterId()));
        }
        if (request.managerId() != null) {
            employee.setManagerId(resolveEmployee(request.managerId()).getId());
        }
        if (request.workLocation() != null) {
            employee.setWorkLocation(request.workLocation());
        }
        if (request.basicSalary() != null) {
            employee.setBasicSalary(request.basicSalary());
        }
        if (request.allowances() != null) {
            employee.setAllowances(request.allowances());
        }
        if (request.deductions() != null) {
            employee.setDeductions(request.deductions());
        }
        if (request.bankAccount() != null) {
            employee.setBankAccount(request.bankAccount());
        }
        if (request.panNumber() != null) {
            employee.setPanNumber(request.panNumber());
        }
        if (request.address() != null) {
            employee.setAddress(request.address());
        }
        if (creating) {
            if (employee.getBasicSalary() == null) {
                employee.setBasicSalary(BigDecimal.ZERO);
            }
            if (employee.getAllowances() == null) {
                employee.setAllowances(BigDecimal.ZERO);
            }
            if (employee.getDeductions() == null) {
                employee.setDeductions(BigDecimal.ZERO);
            }
        }
    }

    private void recordJobHistory(Employee employee, LocalDate effectiveFrom) {
        jobHistoryRepository.findFirstByTenantIdAndEmployeeIdAndEffectiveToIsNullOrderByEffectiveFromDesc(
                tenant(), employee.getId()).ifPresent(active -> {
            active.setEffectiveTo(effectiveFrom.minusDays(1));
            active.setStatus("SUPERSEDED");
            jobHistoryRepository.save(active);
        });
        EmployeeJobHistory history = new EmployeeJobHistory();
        history.setTenantId(tenant());
        history.setEmployeeId(employee.getId());
        history.setOrgUnitId(employee.getDepartmentId());
        history.setPositionId(employee.getPositionId());
        history.setJobProfileId(employee.getJobProfileId());
        history.setManagerId(employee.getManagerId());
        history.setEffectiveFrom(effectiveFrom == null ? LocalDate.now() : effectiveFrom);
        jobHistoryRepository.save(history);
    }

    private void recordCompensationHistory(Employee employee, LocalDate effectiveFrom) {
        compensationRepository.findFirstByTenantIdAndEmployeeIdAndEffectiveToIsNullOrderByEffectiveFromDesc(
                tenant(), employee.getId()).ifPresent(active -> {
            active.setEffectiveTo(effectiveFrom.minusDays(1));
            active.setStatus("SUPERSEDED");
            compensationRepository.save(active);
        });
        EmployeeCompensationHistory history = new EmployeeCompensationHistory();
        history.setTenantId(tenant());
        history.setEmployeeId(employee.getId());
        history.setAnnualCtc(nvl(employee.getBasicSalary()).add(nvl(employee.getAllowances())));
        history.setEffectiveFrom(effectiveFrom == null ? LocalDate.now() : effectiveFrom);
        compensationRepository.save(history);
    }

    private Map<String, Object> view(Employee employee) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", employee.getPublicId());
        view.put("employeeCode", employee.getEmployeeCode());
        view.put("firstName", employee.getFirstName());
        view.put("lastName", employee.getLastName());
        view.put("email", employee.getEmail());
        view.put("phone", employee.getPhone());
        view.put("gender", employee.getGender());
        view.put("dateOfBirth", employee.getDateOfBirth());
        view.put("dateOfJoining", employee.getDateOfJoining());
        view.put("dateOfConfirmation", employee.getDateOfConfirmation());
        view.put("probationEndDate", employee.getProbationEndDate());
        view.put("employmentType", employee.getEmploymentType());
        view.put("status", employee.getStatus());
        view.put("departmentId", publicId(employee.getDepartmentId(), "ORG_UNIT"));
        view.put("positionId", publicId(employee.getPositionId(), "POSITION"));
        view.put("jobProfileId", publicId(employee.getJobProfileId(), "JOB_PROFILE"));
        view.put("costCenterId", publicId(employee.getCostCenterId(), "COST_CENTER"));
        view.put("managerId", publicId(employee.getManagerId(), "EMPLOYEE"));
        view.put("workLocation", employee.getWorkLocation());
        view.put("basicSalary", employee.getBasicSalary());
        view.put("allowances", employee.getAllowances());
        view.put("deductions", employee.getDeductions());
        boolean sensitive = permissions.has("employee:read_sensitive");
        view.put("bankAccount", sensitive ? employee.getBankAccount() : mask(employee.getBankAccount()));
        view.put("panNumber", sensitive ? employee.getPanNumber() : mask(employee.getPanNumber()));
        view.put("address", sensitive ? employee.getAddress() : null);
        return view;
    }

    private Employee require(UUID publicId) {
        return employeeRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private Employee resolveEmployee(UUID publicId) {
        return require(publicId);
    }

    private UUID publicId(Long id, String type) {
        if (id == null) {
            return null;
        }
        return switch (type) {
            case "ORG_UNIT" -> orgUnitRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                    .map(item -> item.getPublicId()).orElse(null);
            case "POSITION" -> positionRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                    .map(item -> item.getPublicId()).orElse(null);
            case "JOB_PROFILE" -> jobProfileRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                    .map(item -> item.getPublicId()).orElse(null);
            case "COST_CENTER" -> costCenterRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                    .map(item -> item.getPublicId()).orElse(null);
            case "EMPLOYEE" -> employeeRepository.findById(id).filter(item -> tenant().equals(item.getTenantId()))
                    .map(item -> item.getPublicId()).orElse(null);
            default -> null;
        };
    }

    private String mask(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return value.length() <= 4 ? "****" : "*".repeat(value.length() - 4) + value.substring(value.length() - 4);
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String tenant() {
        return TenantContext.currentTenant();
    }

    public record EmployeeRequest(String employeeCode, String firstName, String lastName, String email,
                                  String phone, String gender, LocalDate dateOfBirth, LocalDate dateOfJoining,
                                  LocalDate dateOfConfirmation, LocalDate probationEndDate, String employmentType,
                                  String status, UUID departmentId, UUID positionId, UUID jobProfileId,
                                  UUID costCenterId, UUID managerId, String workLocation, BigDecimal basicSalary,
                                  BigDecimal allowances, BigDecimal deductions, String bankAccount,
                                  String panNumber, String address) {
    }
}
