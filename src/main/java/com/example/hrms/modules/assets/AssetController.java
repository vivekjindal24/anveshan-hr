package com.example.hrms.modules.assets;

import com.example.hrms.common.CrudController;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assets")
public class AssetController extends CrudController<Asset> {

    private final AssetService assetService;

    public AssetController(AssetRepository repository, ObjectMapper objectMapper, AssetService assetService) {
        super(Asset.class, repository, objectMapper);
        this.assetService = assetService;
    }

    @PostMapping("/{assetId}/assign")
    public AssetAssignment assign(@PathVariable Long assetId,
                                  @RequestParam Long employeeId,
                                  @RequestParam(required = false) String remarks) {
        return assetService.assign(assetId, employeeId, remarks);
    }

    @GetMapping("/by-status")
    public List<Asset> byStatus(@RequestParam String status) {
        return assetService.byStatus(status);
    }
}
