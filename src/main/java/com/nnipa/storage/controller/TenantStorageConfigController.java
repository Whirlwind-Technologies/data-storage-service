package com.nnipa.storage.controller;
import com.nnipa.storage.dto.request.TenantStorageConfigRequest;
import com.nnipa.storage.dto.response.TenantStorageConfigResponse;
import com.nnipa.storage.service.TenantConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
/**
 * REST controller for tenant storage configuration.
 */
@Slf4j
@RestController
@RequestMapping("/v1/storage/tenant-config")
@RequiredArgsConstructor
@Tag(name = "Tenant Storage Config", description = "Tenant storage configuration management")
public class TenantStorageConfigController {
    private final TenantConfigService tenantConfigService;
    /**
     * Create tenant storage configuration.
     */
    @PostMapping
    @Operation(summary = "Create tenant storage configuration")
    public ResponseEntity<TenantStorageConfigResponse> createConfig(
            @RequestBody @Valid TenantStorageConfigRequest request) {
        String userId = UUID.randomUUID().toString();
        TenantStorageConfigResponse response = tenantConfigService.createConfig(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    /**
     * Get tenant storage configuration.
     */
    @GetMapping("/{tenantId}")
    @Operation(summary = "Get tenant storage configuration")
    public ResponseEntity<TenantStorageConfigResponse> getConfig(
            @PathVariable UUID tenantId) {
        TenantStorageConfigResponse response = tenantConfigService.getConfig(tenantId);
        return ResponseEntity.ok(response);
    }
    /**
     * Update tenant storage configuration.
     */
    @PutMapping("/{tenantId}")
    @Operation(summary = "Update tenant storage configuration")
    public ResponseEntity<TenantStorageConfigResponse> updateConfig(
            @PathVariable UUID tenantId,
            @RequestBody @Valid TenantStorageConfigRequest request) {
        String userId = UUID.randomUUID().toString();
        TenantStorageConfigResponse response = tenantConfigService.updateConfig(tenantId, request, userId);
        return ResponseEntity.ok(response);
    }
    /**
     * Delete tenant storage configuration.
     */
    @DeleteMapping("/{tenantId}")
    @Operation(summary = "Delete tenant storage configuration")
    public ResponseEntity<Void> deleteConfig(@PathVariable UUID tenantId) {
        tenantConfigService.deleteConfig(tenantId);
        return ResponseEntity.noContent().build();
    }
}