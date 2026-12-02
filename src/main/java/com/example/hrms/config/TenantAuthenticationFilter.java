package com.example.hrms.config;

import com.example.hrms.auth.AppUserService;
import com.example.hrms.auth.User;
import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class TenantAuthenticationFilter extends OncePerRequestFilter {

    private final AppUserService appUserService;

    public TenantAuthenticationFilter(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof OidcUser oidcUser)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            TenantContext.set(appUserService.tenantFrom(oidcUser));
            User user = appUserService.requireActive(oidcUser.getSubject());
            TenantContext.set(user.getTenantId());
            filterChain.doFilter(request, response);
        } catch (ApiException exception) {
            SecurityContextHolder.clearContext();
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            response.sendError(HttpStatus.UNAUTHORIZED.value(), exception.getMessage());
        } catch (IllegalStateException exception) {
            response.sendError(HttpStatus.UNAUTHORIZED.value(), "Tenant context is required");
        } finally {
            TenantContext.clear();
        }
    }
}
