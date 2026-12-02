package com.example.hrms.common;

public final class TenantContext {

    public static final String DEFAULT_TENANT = "DEFAULT";

    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(String tenantId) {
        if (tenantId == null || tenantId.trim().isEmpty()) {
            CURRENT.remove();
        } else {
            CURRENT.set(tenantId.trim());
        }
    }

    public static String currentTenant() {
        String tenantId = CURRENT.get();
        if (tenantId == null || tenantId.isBlank()) {
            throw new IllegalStateException("Tenant context is required for this operation");
        }
        return tenantId;
    }

    public static String currentTenantOrDefault() {
        String tenantId = CURRENT.get();
        return tenantId == null || tenantId.isBlank() ? DEFAULT_TENANT : tenantId;
    }

    public static boolean hasTenant() {
        String tenantId = CURRENT.get();
        return tenantId != null && !tenantId.isBlank();
    }

    public static void clear() {
        CURRENT.remove();
    }
}
