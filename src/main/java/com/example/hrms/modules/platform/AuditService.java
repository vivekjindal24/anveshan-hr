package com.example.hrms.modules.platform;

import com.example.hrms.common.TenantContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AuditService {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public AuditService(JdbcTemplate jdbcTemplate, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void record(String action, String resourceType, String resourceId, String outcome,
                       Map<String, Object> details) {
        Map<String, Object> safeDetails = details == null ? Map.of() : new LinkedHashMap<>(details);
        String actorSubject = null;
        String actorUsername = null;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            actorUsername = authentication.getName();
            if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
                actorSubject = oidcUser.getSubject();
            }
        }
        HttpServletRequest request = currentRequest();
        String ip = request == null ? null : firstHeader(request, "X-Forwarded-For");
        if (ip == null && request != null) {
            ip = request.getRemoteAddr();
        }
        String userAgent = request == null ? null : request.getHeader("User-Agent");
        String json;
        try {
            json = objectMapper.writeValueAsString(safeDetails);
        } catch (Exception exception) {
            json = "{}";
        }
        jdbcTemplate.update("""
                insert into audit_events
                    (tenant_id, actor_subject, actor_username, action, resource_type, resource_id,
                     outcome, ip_address, user_agent, details, occurred_at)
                values (?, ?, ?, ?, ?, ?, ?, ?::inet, ?, ?::jsonb, now())
                """,
                TenantContext.currentTenantOrDefault(), actorSubject, actorUsername, action,
                resourceType, resourceId, outcome, blankToNull(ip), blankToNull(userAgent), json);
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private String firstHeader(HttpServletRequest request, String name) {
        String value = request.getHeader(name);
        if (value == null || value.isBlank()) {
            return null;
        }
        int comma = value.indexOf(',');
        return (comma > 0 ? value.substring(0, comma) : value).trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
