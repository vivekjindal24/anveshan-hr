package com.example.hrms.modules.organization;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class OrgCatalogController {

    private final OrgCatalogService service;

    public OrgCatalogController(OrgCatalogService service) {
        this.service = service;
    }

    @GetMapping("/org-units")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> orgUnits() {
        return service.listOrgUnits();
    }

    @PostMapping("/org-units")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createOrgUnit(@RequestBody OrgCatalogService.OrgUnitRequest request) {
        return service.createOrgUnit(request);
    }

    @GetMapping("/positions")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> positions() {
        return service.listPositions();
    }

    @PostMapping("/positions")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createPosition(@RequestBody OrgCatalogService.PositionRequest request) {
        return service.createPosition(request);
    }

    @GetMapping("/job-families")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> jobFamilies() {
        return service.listJobFamilies();
    }

    @PostMapping("/job-families")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createJobFamily(@RequestBody OrgCatalogService.SimpleRequest request) {
        return service.createJobFamily(request);
    }

    @GetMapping("/grades")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> grades() {
        return service.listGrades();
    }

    @PostMapping("/grades")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createGrade(@RequestBody OrgCatalogService.GradeRequest request) {
        return service.createGrade(request);
    }

    @GetMapping("/job-profiles")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> jobProfiles() {
        return service.listJobProfiles();
    }

    @PostMapping("/job-profiles")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createJobProfile(@RequestBody OrgCatalogService.JobProfileRequest request) {
        return service.createJobProfile(request);
    }

    @GetMapping("/locations")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> locations() {
        return service.listLocations();
    }

    @PostMapping("/locations")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createLocation(@RequestBody OrgCatalogService.LocationRequest request) {
        return service.createLocation(request);
    }

    @GetMapping("/cost-centers")
    @PreAuthorize("@permissions.has('org:read')")
    public List<Map<String, Object>> costCenters() {
        return service.listCostCenters();
    }

    @PostMapping("/cost-centers")
    @PreAuthorize("@permissions.has('org:manage')")
    public Map<String, Object> createCostCenter(@RequestBody OrgCatalogService.SimpleRequest request) {
        return service.createCostCenter(request);
    }
}
