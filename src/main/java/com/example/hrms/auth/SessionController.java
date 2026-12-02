package com.example.hrms.auth;

import com.example.hrms.common.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/auth")
public class SessionController {

    private final AppUserService appUserService;
    private final PermissionService permissionService;

    public SessionController(AppUserService appUserService, PermissionService permissionService) {
        this.appUserService = appUserService;
        this.permissionService = permissionService;
    }

    @GetMapping("/session")
    public SessionResponse session(Authentication authentication) {
        OidcUser oidcUser = (OidcUser) authentication.getPrincipal();
        User user = appUserService.requireActive(oidcUser.getSubject());
        return new SessionResponse(
                user.getUsername(),
                user.getFullName(),
                TenantContext.currentTenant(),
                user.getEmployeeCode(),
                user.getRoles(),
                permissionService.permissionsFor(user.getRoles())
        );
    }
}
