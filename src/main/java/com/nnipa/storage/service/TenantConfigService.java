package com.nnipa.storage.service;

import com.nnipa.storage.entity.TenantStorageConfig;
import com.nnipa.storage.dto.request.TenantStorageConfigRequest;
import com.nnipa.storage.dto.response.TenantStorageConfigResponse;
import com.nnipa.storage.exception.StorageException;
import com.nnipa.storage.repository.TenantStorageConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.UUID;

/**
 * Service for managing tenant storage configurations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TenantConfigService {

    private final TenantStorageConfigRepository configRepository;

    /**
     * Create tenant storage configuration.
     */
    @Transactional
    public TenantStorageConfigResponse createConfig(TenantStorageConfigRequest request, String userId) {
        log.info("Creating storage configuration for tenant: {}", request.getTenantId());

        // Check if config already exists
        if (configRepository.findByTenantId(request.getTenantId()).isPresent()) {
            throw new StorageException("Storage configuration already exists for tenant");
        }

        TenantStorageConfig config = TenantStorageConfig.builder()
                .tenantId(request.getTenantId())
                .storageQuotaBytes(request.getStorageQuotaBytes() != null ?
                        request.getStorageQuotaBytes() : 10737418240L) // 10GB default
                .usedStorageBytes(0L)
                .objectCountLimit(request.getObjectCountLimit() != null ?
                        request.getObjectCountLimit() : 10000L)
                .currentObjectCount(0L)
                .defaultStorageTier(request.getDefaultStorageTier() != null ?
                        request.getDefaultStorageTier() : "HOT")
                .defaultStorageBackend(request.getDefaultStorageBackend() != null ?
                        request.getDefaultStorageBackend() : "S3")
                .encryptionEnabled(request.getEncryptionEnabled() != null ?
                        request.getEncryptionEnabled() : true)
                .compressionEnabled(request.getCompressionEnabled() != null ?
                        request.getCompressionEnabled() : false)
                .versioningEnabled(request.getVersioningEnabled() != null ?
                        request.getVersioningEnabled() : true)
                .maxVersions(request.getMaxVersions() != null ?
                        request.getMaxVersions() : 10)
                .lifecycleEnabled(request.getLifecycleEnabled() != null ?
                        request.getLifecycleEnabled() : true)
                .settings(request.getSettings() != null ?
                        request.getSettings() : new HashMap<>())
                .isActive(true)
                .build();

        config = configRepository.save(config);

        log.info("Created storage configuration for tenant: {}", request.getTenantId());

        return TenantStorageConfigResponse.from(config);
    }

    /**
     * Get tenant storage configuration.
     */
    @Cacheable(value = "tenant-configs", key = "#tenantId")
    public TenantStorageConfigResponse getConfig(UUID tenantId) {
        TenantStorageConfig config = configRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new StorageException("Storage configuration not found for tenant"));

        return TenantStorageConfigResponse.from(config);
    }

    /**
     * Update tenant storage configuration.
     */
    @Transactional
    @CacheEvict(value = "tenant-configs", key = "#tenantId")
    public TenantStorageConfigResponse updateConfig(UUID tenantId,
                                                    TenantStorageConfigRequest request,
                                                    String userId) {
        log.info("Updating storage configuration for tenant: {}", tenantId);

        TenantStorageConfig config = configRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new StorageException("Storage configuration not found"));

        // Update fields if provided
        if (request.getStorageQuotaBytes() != null) {
            config.setStorageQuotaBytes(request.getStorageQuotaBytes());
        }
        if (request.getObjectCountLimit() != null) {
            config.setObjectCountLimit(request.getObjectCountLimit());
        }
        if (request.getDefaultStorageTier() != null) {
            config.setDefaultStorageTier(request.getDefaultStorageTier());
        }
        if (request.getDefaultStorageBackend() != null) {
            config.setDefaultStorageBackend(request.getDefaultStorageBackend());
        }
        if (request.getEncryptionEnabled() != null) {
            config.setEncryptionEnabled(request.getEncryptionEnabled());
        }
        if (request.getCompressionEnabled() != null) {
            config.setCompressionEnabled(request.getCompressionEnabled());
        }
        if (request.getVersioningEnabled() != null) {
            config.setVersioningEnabled(request.getVersioningEnabled());
        }
        if (request.getMaxVersions() != null) {
            config.setMaxVersions(request.getMaxVersions());
        }
        if (request.getLifecycleEnabled() != null) {
            config.setLifecycleEnabled(request.getLifecycleEnabled());
        }
        if (request.getSettings() != null) {
            config.getSettings().putAll(request.getSettings());
        }

        config.setUpdatedAt(LocalDateTime.now());
        config = configRepository.save(config);

        log.info("Updated storage configuration for tenant: {}", tenantId);

        return TenantStorageConfigResponse.from(config);
    }

    /**
     * Delete tenant storage configuration.
     */
    @Transactional
    @CacheEvict(value = "tenant-configs", key = "#tenantId")
    public void deleteConfig(UUID tenantId) {
        log.info("Deleting storage configuration for tenant: {}", tenantId);

        TenantStorageConfig config = configRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new StorageException("Storage configuration not found"));

        configRepository.delete(config);

        log.info("Deleted storage configuration for tenant: {}", tenantId);
    }
}