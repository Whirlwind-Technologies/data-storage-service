package com.nnipa.storage.interceptor;

import com.nnipa.storage.util.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/**
 * Interceptor to extract tenant ID from request and set in context.
 */
@Slf4j
@Component
public class TenantInterceptor implements HandlerInterceptor {

    private static final String TENANT_HEADER = "X-Tenant-Id";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        String tenantIdStr = extractTenantId(request);

        if (tenantIdStr != null) {
            try {
                UUID tenantId = UUID.fromString(tenantIdStr);
                TenantContext.setCurrentTenant(tenantId);
                log.debug("Set tenant context: {}", tenantId);
            } catch (IllegalArgumentException e) {
                log.error("Invalid tenant ID format: {}", tenantIdStr);
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid tenant ID");
                return false;
            }
        }

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) throws Exception {
        TenantContext.clear();
        log.debug("Cleared tenant context");
    }

    private String extractTenantId(HttpServletRequest request) {
        // Try header first
        String tenantId = request.getHeader(TENANT_HEADER);
        if (tenantId != null) {
            return tenantId;
        }

        // Try to extract from JWT token
        // This would integrate with your auth service
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            // Extract tenant ID from JWT claims
            // Implementation depends on your JWT structure
        }

        // Try subdomain
        String host = request.getServerName();
        if (host != null && host.contains(".")) {
            String subdomain = host.substring(0, host.indexOf("."));
            // Map subdomain to tenant ID
            // Implementation depends on your tenant mapping
        }

        return null;
    }
}