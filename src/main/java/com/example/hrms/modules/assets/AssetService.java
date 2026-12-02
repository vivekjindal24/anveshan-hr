package com.example.hrms.modules.assets;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final AssetAssignmentRepository assignmentRepository;

    public AssetService(AssetRepository assetRepository, AssetAssignmentRepository assignmentRepository) {
        this.assetRepository = assetRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Asset> byStatus(String status) {
        return assetRepository.findByTenantIdAndStatus(TenantContext.currentTenant(), status);
    }

    @Transactional
    public AssetAssignment assign(Long assetId, Long employeeId, String remarks) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new ApiException("Asset not found"));
        if (!"AVAILABLE".equalsIgnoreCase(asset.getStatus())) {
            throw new ApiException("Asset is not available");
        }
        AssetAssignment assignment = new AssetAssignment();
        assignment.setAssetId(assetId);
        assignment.setEmployeeId(employeeId);
        assignment.setRemarks(remarks);
        AssetAssignment saved = assignmentRepository.save(assignment);
        asset.setStatus("ASSIGNED");
        asset.setCustodianId(employeeId);
        assetRepository.save(asset);
        return saved;
    }

    @Transactional
    public AssetAssignment returnAsset(Long assignmentId, String remarks) {
        AssetAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ApiException("Assignment not found"));
        if (!TenantContext.currentTenant().equals(assignment.getTenantId())) {
            throw new ApiException("Assignment not found");
        }
        assignment.setStatus("RETURNED");
        assignment.setReturnedOn(LocalDate.now());
        assignment.setRemarks(remarks);
        AssetAssignment saved = assignmentRepository.save(assignment);
        assetRepository.findById(assignment.getAssetId()).ifPresent(asset -> {
            asset.setStatus("AVAILABLE");
            asset.setCustodianId(null);
            assetRepository.save(asset);
        });
        return saved;
    }
}
