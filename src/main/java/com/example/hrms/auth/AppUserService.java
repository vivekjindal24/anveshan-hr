package com.example.hrms.auth;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AppUserService {

    private static final Map<String, String> ROLE_MAP = Map.of(
            "platform-admin", "ROLE_ADMIN",
            "hr-admin", "ROLE_HR",
            "payroll-admin", "ROLE_PAYROLL_ADMIN",
            "payroll-approver", "ROLE_PAYROLL_APPROVER",
            "manager", "ROLE_MANAGER",
            "employee", "ROLE_EMPLOYEE"
    );

    private final UserRepository userRepository;
    private final Set<String> allowedTenants;

    public AppUserService(UserRepository userRepository,
                          @Value("${app.tenancy.allowed-tenant-ids:DEFAULT}") String allowedTenants) {
        this.userRepository = userRepository;
        this.allowedTenants = Arrays.stream(allowedTenants.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    @Transactional
    public User syncFromOidc(OidcUser oidcUser) {
        String tenantId = tenantFrom(oidcUser);
        if (!allowedTenants.contains(tenantId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tenant is not provisioned");
        }

        User user = userRepository.findBySubject(oidcUser.getSubject())
                .orElseGet(() -> newUser(oidcUser, tenantId));

        if (!tenantId.equals(user.getTenantId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tenant mismatch");
        }

        user.setUsername(uniqueUsername(tenantId, preferredUsername(oidcUser), oidcUser.getSubject(), user));
        user.setEmail(oidcUser.getEmail());
        user.setFullName(displayName(oidcUser));
        user.setRoles(new HashSet<>(appRoles(oidcUser.getAuthorities())));
        if (user.getRoles().isEmpty()) {
            user.getRoles().add("ROLE_EMPLOYEE");
        }
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User requireActive(String subject) {
        User user = userRepository.findBySubject(subject)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User is not provisioned"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "User is inactive");
        }
        if (!user.getTenantId().equals(TenantContext.currentTenant())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tenant mismatch");
        }
        return user;
    }

    public String tenantFrom(OidcUser oidcUser) {
        String tenant = oidcUser.getClaimAsString("tenant_id");
        return tenant == null || tenant.isBlank() ? TenantContext.DEFAULT_TENANT : tenant.trim();
    }

    private User newUser(OidcUser oidcUser, String tenantId) {
        User user = new User();
        user.setTenantId(tenantId);
        user.setSubject(oidcUser.getSubject());
        user.setStatus("ACTIVE");
        return user;
    }

    private String uniqueUsername(String tenantId, String preferred, String subject, User current) {
        String candidate = preferred == null || preferred.isBlank()
                ? subject.substring(0, Math.min(subject.length(), 100))
                : preferred.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByTenantIdAndUsername(tenantId, candidate)
                .filter(existing -> !java.util.Objects.equals(existing.getSubject(), current.getSubject()))
                .map(existing -> candidate + "-" + subject.substring(0, Math.min(subject.length(), 6)))
                .orElse(candidate);
    }

    private String preferredUsername(OidcUser oidcUser) {
        String username = oidcUser.getPreferredUsername();
        if (username != null && !username.isBlank()) {
            return username;
        }
        String email = oidcUser.getEmail();
        if (email == null) {
            return null;
        }
        int separator = email.indexOf('@');
        return separator > 0 ? email.substring(0, separator) : email;
    }

    private String displayName(OidcUser oidcUser) {
        String name = oidcUser.getFullName();
        return name == null || name.isBlank() ? oidcUser.getPreferredUsername() : name;
    }

    private Set<String> appRoles(Iterable<? extends GrantedAuthority> authorities) {
        Set<String> roles = new HashSet<>();
        for (GrantedAuthority authority : authorities) {
            String value = authority.getAuthority();
            if (value.startsWith("ROLE_")) {
                String mapped = ROLE_MAP.get(value.substring(5));
                if (mapped != null) {
                    roles.add(mapped);
                }
            }
        }
        return roles;
    }
}
