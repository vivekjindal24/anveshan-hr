package com.example.hrms.modules.assets;

import com.example.hrms.common.BaseRepository;

import java.util.List;

public interface AssetRepository extends BaseRepository<Asset> {
    List<Asset> findByTenantIdAndStatus(String tenantId, String status);
}
