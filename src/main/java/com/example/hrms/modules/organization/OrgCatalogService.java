package com.example.hrms.modules.organization;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class OrgCatalogService {

    private final OrgUnitRepository orgUnitRepository;
    private final PositionRepository positionRepository;
    private final JobFamilyRepository jobFamilyRepository;
    private final GradeRepository gradeRepository;
    private final JobProfileRepository jobProfileRepository;
    private final LocationRepository locationRepository;
    private final CostCenterRepository costCenterRepository;

    public OrgCatalogService(OrgUnitRepository orgUnitRepository,
                             PositionRepository positionRepository,
                             JobFamilyRepository jobFamilyRepository,
                             GradeRepository gradeRepository,
                             JobProfileRepository jobProfileRepository,
                             LocationRepository locationRepository,
                             CostCenterRepository costCenterRepository) {
        this.orgUnitRepository = orgUnitRepository;
        this.positionRepository = positionRepository;
        this.jobFamilyRepository = jobFamilyRepository;
        this.gradeRepository = gradeRepository;
        this.jobProfileRepository = jobProfileRepository;
        this.locationRepository = locationRepository;
        this.costCenterRepository = costCenterRepository;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listOrgUnits() {
        return orgUnitRepository.findByTenantId(tenant()).stream().map(this::orgUnitView).toList();
    }

    @Transactional
    public Map<String, Object> createOrgUnit(OrgUnitRequest request) {
        if (request.name() == null || request.name().isBlank() || request.type() == null || request.type().isBlank()) {
            throw new ApiException("Org unit type and name are required");
        }
        OrgUnit unit = new OrgUnit();
        unit.setTenantId(tenant());
        unit.setType(request.type().toUpperCase());
        unit.setName(request.name().trim());
        unit.setCode(request.code());
        unit.setParentId(resolveOrgUnit(request.parentId()));
        unit.setHeadEmployeeId(request.headEmployeeId());
        unit.setCostCenter(request.costCenter());
        unit.setLegalEntityId(request.legalEntityId());
        unit.setEffectiveFrom(request.effectiveFrom());
        unit.setEffectiveTo(request.effectiveTo());
        unit.setStatus(request.status() == null ? "ACTIVE" : request.status().toUpperCase());
        return orgUnitView(orgUnitRepository.save(unit));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPositions() {
        return positionRepository.findByTenantId(tenant()).stream().map(this::positionView).toList();
    }

    @Transactional
    public Map<String, Object> createPosition(PositionRequest request) {
        if (request.code() == null || request.code().isBlank() || request.title() == null || request.title().isBlank()) {
            throw new ApiException("Position code and title are required");
        }
        Position position = new Position();
        position.setTenantId(tenant());
        position.setCode(request.code().trim());
        position.setTitle(request.title().trim());
        position.setLegalEntityId(request.legalEntityId());
        position.setOrgUnitId(resolveOrgUnit(request.orgUnitId()));
        position.setJobProfileId(resolveJobProfile(request.jobProfileId()));
        position.setLocationId(resolveLocation(request.locationId()));
        position.setHeadcount(request.headcount() == null || request.headcount() < 1 ? 1 : request.headcount());
        position.setStatus(request.status() == null ? "OPEN" : request.status().toUpperCase());
        return positionView(positionRepository.save(position));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listJobFamilies() {
        return jobFamilyRepository.findByTenantId(tenant()).stream().map(item -> simple(item.getPublicId(),
                item.getCode(), item.getName(), item.getStatus())).toList();
    }

    @Transactional
    public Map<String, Object> createJobFamily(SimpleRequest request) {
        JobFamily item = new JobFamily();
        item.setTenantId(tenant());
        item.setCode(required(request.code(), "Job family code"));
        item.setName(required(request.name(), "Job family name"));
        item.setDescription(request.description());
        item.setStatus(status(request.status()));
        item = jobFamilyRepository.save(item);
        return simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listGrades() {
        return gradeRepository.findByTenantId(tenant()).stream().map(item -> {
            Map<String, Object> view = simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus());
            view.put("level", item.getLevel());
            return view;
        }).toList();
    }

    @Transactional
    public Map<String, Object> createGrade(GradeRequest request) {
        Grade item = new Grade();
        item.setTenantId(tenant());
        item.setCode(required(request.code(), "Grade code"));
        item.setName(required(request.name(), "Grade name"));
        item.setLevel(request.level());
        item.setStatus(status(request.status()));
        item = gradeRepository.save(item);
        Map<String, Object> view = simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus());
        view.put("level", item.getLevel());
        return view;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listJobProfiles() {
        return jobProfileRepository.findByTenantId(tenant()).stream().map(this::jobProfileView).toList();
    }

    @Transactional
    public Map<String, Object> createJobProfile(JobProfileRequest request) {
        JobProfile item = new JobProfile();
        item.setTenantId(tenant());
        item.setCode(required(request.code(), "Job profile code"));
        item.setTitle(required(request.title(), "Job profile title"));
        item.setJobFamilyId(resolveJobFamily(request.jobFamilyId()));
        item.setGradeId(resolveGrade(request.gradeId()));
        item.setDescription(request.description());
        item.setStatus(status(request.status()));
        return jobProfileView(jobProfileRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listLocations() {
        return locationRepository.findByTenantId(tenant()).stream().map(this::locationView).toList();
    }

    @Transactional
    public Map<String, Object> createLocation(LocationRequest request) {
        Location item = new Location();
        item.setTenantId(tenant());
        item.setCode(required(request.code(), "Location code"));
        item.setName(required(request.name(), "Location name"));
        item.setLegalEntityId(request.legalEntityId());
        item.setAddress(request.address());
        item.setStateCode(request.stateCode());
        item.setCountry(request.country() == null ? "India" : request.country());
        item.setTimezone(request.timezone() == null ? "Asia/Kolkata" : request.timezone());
        item.setStatus(status(request.status()));
        return locationView(locationRepository.save(item));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCostCenters() {
        return costCenterRepository.findByTenantId(tenant()).stream().map(item ->
                simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus())).toList();
    }

    @Transactional
    public Map<String, Object> createCostCenter(SimpleRequest request) {
        CostCenter item = new CostCenter();
        item.setTenantId(tenant());
        item.setCode(required(request.code(), "Cost center code"));
        item.setName(required(request.name(), "Cost center name"));
        item.setStatus(status(request.status()));
        item = costCenterRepository.save(item);
        return simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus());
    }

    public Long resolveOrgUnit(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return orgUnitRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Org unit not found"))
                .getId();
    }

    public Long resolvePosition(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return positionRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Position not found"))
                .getId();
    }

    public Long resolveJobProfile(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return jobProfileRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job profile not found"))
                .getId();
    }

    public Long resolveLocation(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return locationRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Location not found"))
                .getId();
    }

    public Long resolveCostCenter(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return costCenterRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cost center not found"))
                .getId();
    }

    private Long resolveJobFamily(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return jobFamilyRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Job family not found"))
                .getId();
    }

    private Long resolveGrade(UUID publicId) {
        if (publicId == null) {
            return null;
        }
        return gradeRepository.findByTenantIdAndPublicId(tenant(), publicId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Grade not found"))
                .getId();
    }

    private Map<String, Object> orgUnitView(OrgUnit item) {
        Map<String, Object> view = simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus());
        view.put("type", item.getType());
        view.put("parentId", item.getParentId());
        view.put("headEmployeeId", item.getHeadEmployeeId());
        view.put("effectiveFrom", item.getEffectiveFrom());
        view.put("effectiveTo", item.getEffectiveTo());
        return view;
    }

    private Map<String, Object> positionView(Position item) {
        Map<String, Object> view = simple(item.getPublicId(), item.getCode(), item.getTitle(), item.getStatus());
        view.put("title", item.getTitle());
        view.put("headcount", item.getHeadcount());
        view.put("orgUnitId", item.getOrgUnitId());
        view.put("jobProfileId", item.getJobProfileId());
        view.put("locationId", item.getLocationId());
        return view;
    }

    private Map<String, Object> jobProfileView(JobProfile item) {
        Map<String, Object> view = simple(item.getPublicId(), item.getCode(), item.getTitle(), item.getStatus());
        view.put("title", item.getTitle());
        view.put("jobFamilyId", item.getJobFamilyId());
        view.put("gradeId", item.getGradeId());
        return view;
    }

    private Map<String, Object> locationView(Location item) {
        Map<String, Object> view = simple(item.getPublicId(), item.getCode(), item.getName(), item.getStatus());
        view.put("country", item.getCountry());
        view.put("stateCode", item.getStateCode());
        view.put("timezone", item.getTimezone());
        return view;
    }

    private Map<String, Object> simple(UUID publicId, String code, String name, String status) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", publicId);
        view.put("code", code);
        view.put("name", name);
        view.put("status", status);
        return view;
    }

    private String required(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new ApiException(label + " is required");
        }
        return value.trim();
    }

    private String status(String value) {
        return value == null ? "ACTIVE" : value.toUpperCase();
    }

    private String tenant() {
        return TenantContext.currentTenant();
    }

    public record OrgUnitRequest(String type, String name, String code, UUID parentId, Long legalEntityId,
                                 Long headEmployeeId, String costCenter, LocalDate effectiveFrom,
                                 LocalDate effectiveTo, String status) {
    }

    public record PositionRequest(String code, String title, Integer headcount, UUID orgUnitId,
                                  UUID jobProfileId, UUID locationId, Long legalEntityId, String status) {
    }

    public record SimpleRequest(String code, String name, String description, String status) {
    }

    public record GradeRequest(String code, String name, Integer level, String status) {
    }

    public record JobProfileRequest(String code, String title, UUID jobFamilyId, UUID gradeId,
                                    String description, String status) {
    }

    public record LocationRequest(String code, String name, Long legalEntityId, String address,
                                  String stateCode, String country, String timezone, String status) {
    }
}
