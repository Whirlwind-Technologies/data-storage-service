package com.nnipa.storage.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantStorageConfigRequest {

    @NotNull(message = "Tenant ID is required")
    private UUID tenantId;

    @Min(value = 0, message = "Storage quota must be positive")
    private Long storageQuotaBytes;

    @Min(value = 0, message = "Object count limit must be positive")
    private Long objectCountLimit;

    private String defaultStorageTier;

    private String defaultStorageBackend;

    private Boolean encryptionEnabled;

    private Boolean compressionEnabled;

    private Boolean versioningEnabled;

    @Min(value = 1, message = "Max versions must be at least 1")
    private Integer maxVersions;

    private Boolean lifecycleEnabled;

    private Map<String, String> settings;
}