package com.nnipa.storage.dto.response;

import com.nnipa.storage.entity.StorageObject;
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
public class StorageObjectResponse {

    private UUID id;
    private UUID tenantId;
    private String objectKey;
    private String objectName;
    private String contentType;
    private Long sizeBytes;
    private Long originalSizeBytes;
    private String checksum;
    private StorageObject.StorageTier storageTier;
    private StorageObject.StorageBackend storageBackend;
    private String storageLocation;
    private StorageObject.EncryptionStatus encryptionStatus;
    private String encryptionAlgorithm;
    private StorageObject.CompressionType compressionType;
    private Double compressionRatio;
    private StorageObject.DataFormat dataFormat;
    private Integer versionNumber;
    private Boolean isCurrentVersion;
    private UUID parentVersionId;
    private Map<String, String> metadata;
    private Map<String, String> tags;
    private String schemaVersion;
    private LocalDateTime retentionExpiresAt;
    private Boolean legalHold;
    private LocalDateTime lastAccessedAt;
    private Long accessCount;
    private String createdBy;
    private LocalDateTime createdAt;
    private String updatedBy;
    private LocalDateTime updatedAt;

    public static StorageObjectResponse from(StorageObject entity) {
        return StorageObjectResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .objectKey(entity.getObjectKey())
                .objectName(entity.getObjectName())
                .contentType(entity.getContentType())
                .sizeBytes(entity.getSizeBytes())
                .originalSizeBytes(entity.getOriginalSizeBytes())
                .checksum(entity.getChecksum())
                .storageTier(entity.getStorageTier())
                .storageBackend(entity.getStorageBackend())
                .storageLocation(entity.getStorageLocation())
                .encryptionStatus(entity.getEncryptionStatus())
                .encryptionAlgorithm(entity.getEncryptionAlgorithm())
                .compressionType(entity.getCompressionType())
                .compressionRatio(entity.getCompressionRatio())
                .dataFormat(entity.getDataFormat())
                .versionNumber(entity.getVersionNumber())
                .isCurrentVersion(entity.getIsCurrentVersion())
                .parentVersionId(entity.getParentVersionId())
                .metadata(entity.getMetadata())
                .tags(entity.getTags())
                .schemaVersion(entity.getSchemaVersion())
                .retentionExpiresAt(entity.getRetentionExpiresAt())
                .legalHold(entity.getLegalHold())
                .lastAccessedAt(entity.getLastAccessedAt())
                .accessCount(entity.getAccessCount())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .updatedBy(entity.getUpdatedBy())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}