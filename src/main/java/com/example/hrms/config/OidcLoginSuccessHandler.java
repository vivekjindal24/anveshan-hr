package com.example.hrms.config;

import com.example.hrms.auth.AppUserService;
import com.example.hrms.common.ApiException;
import com.example.hrms.common.TenantContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OidcLoginSuccessHandler implements AuthenticationSuccessHandler {

    private final AppUserService appUserService;

    public OidcLoginSuccessHandler(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OidcUser oidcUser = (OidcUser) authentication.getPrincipal();
        TenantContext.set(appUserService.tenantFrom(oidcUser));
        try {
            appUserService.syncFromOidc(oidcUser);
        } catch (ApiException exception) {
            response.sendRedirect("/login?authError=" + exception.getStatus().value());
            return;
        } finally {
            TenantContext.clear();
        }

        SavedRequest savedRequest = new HttpSessionRequestCache().getRequest(request, response);
        String target = savedRequest == null ? "/" : savedRequest.getRedirectUrl();
        response.sendRedirect(target);
    }
}
