package com.example.hrms.modules.assets;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assets/assignments")
public class AssetAssignmentController extends CrudController<AssetAssignment> {

    private final AssetService assetService;
    private final AssetAssignmentRepository repository;

    public AssetAssignmentController(AssetAssignmentRepository repository, ObjectMapper objectMapper,
                                     AssetService assetService) {
        super(AssetAssignment.class, repository, objectMapper);
        this.assetService = assetService;
        this.repository = repository;
    }

    @PostMapping("/{id}/return")
    public AssetAssignment returnAsset(@PathVariable Long id,
                                       @RequestParam(required = false) String remarks) {
        return assetService.returnAsset(id, remarks);
    }

    @GetMapping("/employee/{employeeId}")
    public List<AssetAssignment> byEmployee(@PathVariable Long employeeId) {
        return repository.findByTenantIdAndEmployeeId(
                com.example.hrms.common.TenantContext.currentTenant(), employeeId);
    }
}
