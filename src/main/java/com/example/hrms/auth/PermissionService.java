package com.example.hrms.auth;

import com.example.hrms.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component("permissions")
public class PermissionService {

    private static final Set<String> ADMIN = Set.of("*");
    private static final Set<String> HR = Set.of(
            "employee:read", "employee:create", "employee:update", "employee:import", "employee:export",
            "employee:read_sensitive", "org:read", "org:manage", "position:manage", "job:manage",
            "offer:read", "offer:create", "offer:approve", "offer:send", "onboarding:read",
            "onboarding:manage", "onboarding:complete", "document:read", "document:generate",
            "document:template_manage", "document:download", "document:void", "esign:create",
            "esign:send", "esign:sign", "workflow:manage", "report:read", "audit:read",
            "leave:approve", "document:write", "employee:write", "admin:manage"
    );
    private static final Set<String> MANAGER = Set.of(
            "employee:read", "org:read", "onboarding:read", "document:read", "document:download",
            "esign:sign", "leave:approve", "report:read"
    );
    private static final Set<String> EMPLOYEE = Set.of(
            "employee:self", "document:self", "document:read", "document:download", "esign:sign",
            "onboarding:read", "leave:self", "attendance:self", "payroll:self"
    );
    private static final Set<String> PAYROLL_ADMIN = Set.of(
            "employee:read", "payroll:prepare", "payroll:read", "report:read", "document:read"
    );
    private static final Set<String> PAYROLL_APPROVER = Set.of(
            "employee:read", "payroll:approve", "payroll:release", "payroll:read", "report:read",
            "document:read"
    );

    private final CurrentUserService currentUserService;

    public PermissionService(CurrentUserService currentUserService) {
        this.currentUserService = currentUserService;
    }

    public boolean has(String permission) {
        try {
            Set<String> roles = currentUserService.roles();
            if (roles.contains("ROLE_ADMIN")) {
                return true;
            }
            for (String role : roles) {
                if (permissionsForRole(role).contains(permission)) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public void require(String permission) {
        if (!has(permission)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to perform this action");
        }
    }

    public List<String> permissionsFor(Set<String> roles) {
        LinkedHashSet<String> permissions = new LinkedHashSet<>();
        if (roles.contains("ROLE_ADMIN")) {
            permissions.addAll(HR);
            permissions.addAll(MANAGER);
            permissions.addAll(EMPLOYEE);
            permissions.addAll(PAYROLL_ADMIN);
            permissions.addAll(PAYROLL_APPROVER);
            permissions.addAll(Set.of("admin:manage", "user:manage", "role:manage",
                    "audit:read", "workflow:manage", "document:template_manage",
                    "employee:read_sensitive", "payroll:self"));
        }
        for (String role : roles) {
            permissions.addAll(permissionsForRole(role));
        }
        return new ArrayList<>(permissions);
    }

    public Set<String> permissionsForRole(String role) {
        return switch (role) {
            case "ROLE_ADMIN" -> ADMIN;
            case "ROLE_HR" -> HR;
            case "ROLE_MANAGER" -> MANAGER;
            case "ROLE_PAYROLL_ADMIN" -> PAYROLL_ADMIN;
            case "ROLE_PAYROLL_APPROVER" -> PAYROLL_APPROVER;
            case "ROLE_EMPLOYEE" -> EMPLOYEE;
            default -> Set.of();
        };
    }
}
