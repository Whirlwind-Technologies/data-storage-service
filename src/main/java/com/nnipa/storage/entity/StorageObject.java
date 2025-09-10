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
 * Core entity representing a stored object in the system.
 * Supports multi-backend storage, versioning, and lifecycle management.
 */
@Entity
@Table(name = "storage_objects", indexes = {
        @Index(name = "idx_tenant_id", columnList = "tenant_id"),
        @Index(name = "idx_object_key", columnList = "object_key"),
        @Index(name = "idx_storage_tier", columnList = "storage_tier"),
        @Index(name = "idx_created_at", columnList = "created_at"),
        @Index(name = "idx_tenant_key", columnList = "tenant_id, object_key", unique = true)
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class StorageObject {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "object_key", nullable = false, length = 1024)
    private String objectKey;

    @Column(name = "object_name", nullable = false)
    private String objectName;

    @Column(name = "content_type", length = 255)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "original_size_bytes")
    private Long originalSizeBytes;

    @Column(name = "checksum", length = 64)
    private String checksum;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_tier", nullable = false)
    private StorageTier storageTier;

    @Enumerated(EnumType.STRING)
    @Column(name = "storage_backend", nullable = false)
    private StorageBackend storageBackend;

    @Column(name = "storage_location", nullable = false, length = 2048)
    private String storageLocation;

    @Enumerated(EnumType.STRING)
    @Column(name = "encryption_status")
    private EncryptionStatus encryptionStatus;

    @Column(name = "encryption_algorithm", length = 50)
    private String encryptionAlgorithm;

    @Column(name = "encryption_key_id", length = 255)
    private String encryptionKeyId;

    @Enumerated(EnumType.STRING)
    @Column(name = "compression_type")
    private CompressionType compressionType;

    @Column(name = "compression_ratio")
    private Double compressionRatio;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_format", nullable = false)
    private DataFormat dataFormat;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(name = "is_current_version", nullable = false)
    private Boolean isCurrentVersion;

    @Column(name = "parent_version_id")
    private UUID parentVersionId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "storage_object_metadata",
            joinColumns = @JoinColumn(name = "storage_object_id"))
    @MapKeyColumn(name = "metadata_key")
    @Column(name = "metadata_value")
    private Map<String, String> metadata = new HashMap<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "storage_object_tags",
            joinColumns = @JoinColumn(name = "storage_object_id"))
    @MapKeyColumn(name = "tag_key")
    @Column(name = "tag_value")
    private Map<String, String> tags = new HashMap<>();

    @Column(name = "schema_version", length = 50)
    private String schemaVersion;

    @Column(name = "retention_expires_at")
    private LocalDateTime retentionExpiresAt;

    @Column(name = "legal_hold")
    private Boolean legalHold;

    @Column(name = "last_accessed_at")
    private LocalDateTime lastAccessedAt;

    @Column(name = "access_count")
    private Long accessCount;

    @Column(name = "created_by", length = 255)
    private String createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by", length = 255)
    private String updatedBy;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "is_deleted", nullable = false)
    private Boolean isDeleted = false;

    @Version
    private Long optimisticLockVersion;

    // Enums
    public enum StorageTier {
        HOT, WARM, COLD, ARCHIVE
    }

    public enum StorageBackend {
        S3, AZURE, GCS, MINIO, FILESYSTEM
    }

    public enum EncryptionStatus {
        NONE, ENCRYPTED, PENDING_ENCRYPTION, PENDING_DECRYPTION, FAILED
    }

    public enum CompressionType {
        NONE, GZIP, ZSTD, SNAPPY, LZ4
    }

    public enum DataFormat {
        CSV, JSON, PARQUET, AVRO, ORC, EXCEL, XML, BINARY, TEXT
    }
}