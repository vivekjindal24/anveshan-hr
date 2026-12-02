package com.example.hrms.modules.assets;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface AssetAssignmentRepository extends BaseRepository<AssetAssignment> {

    List<AssetAssignment> findByTenantIdAndEmployeeId(String tenantId, Long employeeId);

    List<AssetAssignment> findByTenantIdAndAssetId(String tenantId, Long assetId);
}
