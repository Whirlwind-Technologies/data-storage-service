package com.nnipa.storage.util;

import java.util.UUID;

/**
 * Thread-local storage for tenant context.
 * Used to maintain tenant isolation across the application.
 */
public class TenantContext {

    private static final ThreadLocal<UUID> currentTenant = new ThreadLocal<>();

    /**
     * Set the current tenant ID for this thread.
     */
    public static void setCurrentTenant(UUID tenantId) {
        currentTenant.set(tenantId);
    }

    /**
     * Get the current tenant ID for this thread.
     */
    public static UUID getCurrentTenant() {
        UUID tenantId = currentTenant.get();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant context set for current thread");
        }
        return tenantId;
    }

    /**
     * Clear the tenant context for this thread.
     */
    public static void clear() {
        currentTenant.remove();
    }

    /**
     * Check if a tenant context is set.
     */
    public static boolean hasCurrentTenant() {
        return currentTenant.get() != null;
    }
}