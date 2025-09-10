package com.nnipa.storage.controller;

import com.nnipa.storage.dto.request.CreateLifecyclePolicyRequest;
import com.nnipa.storage.dto.response.LifecyclePolicyResponse;
import com.nnipa.storage.service.LifecycleService;
import com.nnipa.storage.util.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * REST controller for lifecycle policy management.
 */
@Slf4j
@RestController
@RequestMapping("/v1/storage/lifecycle")
@RequiredArgsConstructor
@Tag(name = "Storage Lifecycle", description = "Storage lifecycle policy management")
public class StorageLifecycleController {

    private final LifecycleService lifecycleService;

    /**
     * Create a new lifecycle policy.
     */
    @PostMapping("/policies")
    @Operation(summary = "Create lifecycle policy")
    public ResponseEntity<LifecyclePolicyResponse> createPolicy(
            @RequestBody @Valid CreateLifecyclePolicyRequest request,
            @RequestParam String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        LifecyclePolicyResponse response = lifecycleService.createPolicy(
                tenantId,
                userId,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get all lifecycle policies for tenant.
     */
    @GetMapping("/policies")
    @Operation(summary = "Get lifecycle policies")
    public ResponseEntity<Page<LifecyclePolicyResponse>> getPolicies(
            @RequestParam(defaultValue = "true") boolean activeOnly,
            Pageable pageable) {

        UUID tenantId = TenantContext.getCurrentTenant();

        Page<LifecyclePolicyResponse> policies = lifecycleService.getPolicies(
                tenantId,
                activeOnly,
                pageable
        );

        return ResponseEntity.ok(policies);
    }

    /**
     * Get lifecycle policy by ID.
     */
    @GetMapping("/policies/{policyId}")
    @Operation(summary = "Get lifecycle policy by ID")
    public ResponseEntity<LifecyclePolicyResponse> getPolicy(@PathVariable UUID policyId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        LifecyclePolicyResponse response = lifecycleService.getPolicy(tenantId, policyId);

        return ResponseEntity.ok(response);
    }

    /**
     * Update lifecycle policy.
     */
    @PutMapping("/policies/{policyId}")
    @Operation(summary = "Update lifecycle policy")
    public ResponseEntity<LifecyclePolicyResponse> updatePolicy(
            @PathVariable UUID policyId,
            @RequestBody @Valid CreateLifecyclePolicyRequest request,
            @RequestParam String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        LifecyclePolicyResponse response = lifecycleService.updatePolicy(
                tenantId,
                userId,
                policyId,
                request
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Delete lifecycle policy.
     */
    @DeleteMapping("/policies/{policyId}")
    @Operation(summary = "Delete lifecycle policy")
    public ResponseEntity<Void> deletePolicy(@PathVariable UUID policyId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        lifecycleService.deletePolicy(tenantId, policyId);

        return ResponseEntity.noContent().build();
    }

    /**
     * Apply lifecycle policy manually.
     */
    @PostMapping("/policies/{policyId}/apply")
    @Operation(summary = "Apply lifecycle policy manually")
    public ResponseEntity<Map<String, Object>> applyPolicy(
            @PathVariable UUID policyId,
            @RequestParam(required = false) String objectKeyPattern,
            @RequestParam String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        Map<String, Object> result = lifecycleService.applyPolicy(
                tenantId,
                userId,
                policyId,
                objectKeyPattern
        );

        return ResponseEntity.ok(result);
    }
}