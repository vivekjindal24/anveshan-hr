package com.example.hrms.auth;

import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class CurrentUserService {

    private final UserRepository userRepository;

    public CurrentUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User requireUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        String subject = authentication.getPrincipal() instanceof OidcUser oidcUser
                ? oidcUser.getSubject()
                : authentication.getName();
        User user = userRepository.findBySubject(subject)
                .or(() -> userRepository.findByTenantIdAndUsername(
                        TenantContext.currentTenantOrDefault(), subject))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User is not provisioned"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "User is inactive");
        }
        return user;
    }

    public String username() {
        return requireUser().getUsername();
    }

    public String subject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        return authentication.getPrincipal() instanceof OidcUser oidcUser
                ? oidcUser.getSubject() : authentication.getName();
    }

    public Set<String> roles() {
        return requireUser().getRoles();
    }

    public String employeeCode() {
        return requireUser().getEmployeeCode();
    }

    public boolean hasRole(String role) {
        return roles().contains(role);
    }
}
