package com.nnipa.storage.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Tenant-specific storage configuration and quotas.
 */
@Entity
@Table(name = "tenant_storage_configs", indexes = {
        @Index(name = "idx_config_tenant", columnList = "tenant_id", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TenantStorageConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private UUID tenantId;

    @Column(name = "storage_quota_bytes")
    private Long storageQuotaBytes;

    @Column(name = "used_storage_bytes")
    private Long usedStorageBytes;

    @Column(name = "object_count_limit")
    private Long objectCountLimit;

    @Column(name = "current_object_count")
    private Long currentObjectCount;

    @Column(name = "default_storage_tier")
    private String defaultStorageTier;

    @Column(name = "default_storage_backend")
    private String defaultStorageBackend;

    @Column(name = "encryption_enabled", nullable = false)
    private Boolean encryptionEnabled;

    @Column(name = "compression_enabled", nullable = false)
    private Boolean compressionEnabled;

    @Column(name = "versioning_enabled", nullable = false)
    private Boolean versioningEnabled;

    @Column(name = "max_versions")
    private Integer maxVersions;

    @Column(name = "lifecycle_enabled", nullable = false)
    private Boolean lifecycleEnabled;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tenant_storage_settings",
            joinColumns = @JoinColumn(name = "config_id"))
    @MapKeyColumn(name = "setting_key")
    @Column(name = "setting_value")
    private Map<String, String> settings = new HashMap<>();

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}