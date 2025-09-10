package com.nnipa.storage.dto.response;

import com.nnipa.storage.entity.TenantStorageConfig;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantStorageConfigResponse {

    private UUID id;
    private UUID tenantId;
    private Long storageQuotaBytes;
    private Long usedStorageBytes;
    private Long availableStorageBytes;
    private Double usagePercentage;
    private Long objectCountLimit;
    private Long currentObjectCount;
    private String defaultStorageTier;
    private String defaultStorageBackend;
    private Boolean encryptionEnabled;
    private Boolean compressionEnabled;
    private Boolean versioningEnabled;
    private Integer maxVersions;
    private Boolean lifecycleEnabled;
    private Map<String, String> settings;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static TenantStorageConfigResponse from(TenantStorageConfig entity) {
        Long availableStorage = entity.getStorageQuotaBytes() != null ?
                entity.getStorageQuotaBytes() - entity.getUsedStorageBytes() : null;

        Double usagePercentage = entity.getStorageQuotaBytes() != null && entity.getStorageQuotaBytes() > 0 ?
                (entity.getUsedStorageBytes() * 100.0) / entity.getStorageQuotaBytes() : 0.0;

        return TenantStorageConfigResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .storageQuotaBytes(entity.getStorageQuotaBytes())
                .usedStorageBytes(entity.getUsedStorageBytes())
                .availableStorageBytes(availableStorage)
                .usagePercentage(usagePercentage)
                .objectCountLimit(entity.getObjectCountLimit())
                .currentObjectCount(entity.getCurrentObjectCount())
                .defaultStorageTier(entity.getDefaultStorageTier())
                .defaultStorageBackend(entity.getDefaultStorageBackend())
                .encryptionEnabled(entity.getEncryptionEnabled())
                .compressionEnabled(entity.getCompressionEnabled())
                .versioningEnabled(entity.getVersioningEnabled())
                .maxVersions(entity.getMaxVersions())
                .lifecycleEnabled(entity.getLifecycleEnabled())
                .settings(entity.getSettings())
                .isActive(entity.getIsActive())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}