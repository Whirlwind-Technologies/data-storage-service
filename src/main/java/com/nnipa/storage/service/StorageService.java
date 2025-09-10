package com.nnipa.storage.service;

import com.nnipa.storage.entity.*;
import com.nnipa.storage.dto.request.*;
import com.nnipa.storage.dto.response.*;
import com.nnipa.storage.event.publisher.StorageEventPublisher;
import com.nnipa.storage.exception.StorageException;
import com.nnipa.storage.exception.StorageQuotaExceededException;
import com.nnipa.storage.repository.*;
import com.nnipa.storage.service.backend.StorageBackend;
import com.nnipa.storage.service.backend.StorageBackendManager;
import com.nnipa.storage.service.compression.CompressionService;
import com.nnipa.storage.service.encryption.EncryptionService;
import com.nnipa.storage.util.ChecksumUtil;
import com.nnipa.storage.util.StorageKeyGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Core service for managing storage operations.
 * Handles object storage, versioning, lifecycle, and metadata management.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final StorageObjectRepository storageObjectRepository;
    private final TenantStorageConfigRepository tenantConfigRepository;
    private final StoragePartitionRepository partitionRepository;
    private final StorageAccessLogRepository accessLogRepository;

    private final StorageBackendManager backendManager;
    private final EncryptionService encryptionService;
    private final CompressionService compressionService;
    private final StorageEventPublisher eventPublisher;
    private final StorageKeyGenerator keyGenerator;

    /**
     * Upload a new object to storage.
     */
    @Transactional
    public StorageObjectResponse uploadObject(UUID tenantId, String userId,
                                              CreateStorageRequest request,
                                              InputStream data, Long dataSize) {
        log.info("Uploading object for tenant: {}, key: {}", tenantId, request.getObjectKey());

        try {
            // Check tenant quota
            TenantStorageConfig config = getTenantConfig(tenantId);
            validateStorageQuota(config, dataSize);

            // Check if object already exists
            Optional<StorageObject> existing = storageObjectRepository
                    .findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(tenantId, request.getObjectKey());

            Integer versionNumber = 1;
            UUID parentVersionId = null;

            if (existing.isPresent() && config.getVersioningEnabled()) {
                // Create new version
                versionNumber = existing.get().getVersionNumber() + 1;
                parentVersionId = existing.get().getId();

                // Mark current version as non-current
                storageObjectRepository.markOtherVersionsAsNonCurrent(
                        tenantId, request.getObjectKey(), UUID.randomUUID()
                );
            }

            // Process data (compression, encryption)
            ProcessedData processedData = processData(
                    data,
                    dataSize,
                    request.getEnableCompression() != null ? request.getEnableCompression() : config.getCompressionEnabled(),
                    request.getCompressionType(),
                    request.getEnableEncryption() != null ? request.getEnableEncryption() : config.getEncryptionEnabled()
            );

            // Determine storage backend and tier
            StorageObject.StorageBackend backend = request.getPreferredBackend() != null ?
                    request.getPreferredBackend() :
                    StorageObject.StorageBackend.valueOf(config.getDefaultStorageBackend());

            StorageObject.StorageTier tier = request.getStorageTier() != null ?
                    request.getStorageTier() :
                    StorageObject.StorageTier.valueOf(config.getDefaultStorageTier());

            // Get storage backend implementation
            StorageBackend storageBackend = backendManager.getBackend(backend);

            // Upload to backend
            StorageUploadResponse uploadResponse = storageBackend.upload(
                    tenantId,
                    request.getObjectKey(),
                    new ByteArrayInputStream(processedData.data),
                    (long) processedData.data.length,
                    buildMetadata(request)
            );

            // Create storage object entity
            StorageObject storageObject = StorageObject.builder()
                    .tenantId(tenantId)
                    .objectKey(request.getObjectKey())
                    .objectName(request.getObjectName())
                    .contentType(request.getContentType())
                    .sizeBytes((long) processedData.data.length)
                    .originalSizeBytes(dataSize)
                    .checksum(processedData.checksum)
                    .storageTier(tier)
                    .storageBackend(backend)
                    .storageLocation(uploadResponse.getStorageLocation())
                    .encryptionStatus(processedData.encrypted ?
                            StorageObject.EncryptionStatus.ENCRYPTED :
                            StorageObject.EncryptionStatus.NONE)
                    .encryptionAlgorithm(processedData.encrypted ? "AES256" : null)
                    .encryptionKeyId(processedData.encryptionKeyId)
                    .compressionType(processedData.compressionType)
                    .compressionRatio(processedData.compressionRatio)
                    .dataFormat(request.getDataFormat())
                    .versionNumber(versionNumber)
                    .isCurrentVersion(true)
                    .parentVersionId(parentVersionId)
                    .metadata(request.getMetadata() != null ? request.getMetadata() : new HashMap<>())
                    .tags(request.getTags() != null ? request.getTags() : new HashMap<>())
                    .schemaVersion(request.getSchemaVersion())
                    .retentionExpiresAt(request.getRetentionDays() != null ?
                            LocalDateTime.now().plusDays(request.getRetentionDays()) : null)
                    .legalHold(false)
                    .accessCount(0L)
                    .createdBy(userId)
                    .isDeleted(false)
                    .build();

            storageObject = storageObjectRepository.save(storageObject);

            // Update tenant storage usage
            updateTenantUsage(tenantId, processedData.data.length, 1L);

            // Log access
            logAccess(tenantId, storageObject.getId(), request.getObjectKey(),
                    UUID.fromString(userId), StorageAccessLog.Operation.UPLOAD,
                    dataSize, true, null);

            // Publish event
            eventPublisher.publishStorageCreatedEvent(storageObject);

            log.info("Successfully uploaded object: {}", storageObject.getId());

            return StorageObjectResponse.from(storageObject);

        } catch (Exception e) {
            log.error("Failed to upload object: {}", e.getMessage(), e);
            throw new StorageException("Upload failed", e);
        }
    }

    /**
     * Download an object from storage.
     */
    @Transactional(readOnly = true)
    public InputStream downloadObject(UUID tenantId, String userId,
                                      String objectKey, Integer version) {
        log.info("Downloading object for tenant: {}, key: {}", tenantId, objectKey);

        try {
            StorageObject storageObject;

            if (version != null) {
                storageObject = storageObjectRepository
                        .findByTenantIdAndObjectKeyAndVersionNumber(tenantId, objectKey, version)
                        .orElseThrow(() -> new StorageException("Object version not found"));
            } else {
                storageObject = storageObjectRepository
                        .findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(tenantId, objectKey)
                        .orElseThrow(() -> new StorageException("Object not found"));
            }

            // Get storage backend
            StorageBackend backend = backendManager.getBackend(storageObject.getStorageBackend());

            // Download from backend
            InputStream data = backend.download(storageObject.getStorageLocation());

            // Process data (decompression, decryption)
            byte[] processedData = reverseProcessData(
                    data.readAllBytes(),
                    storageObject.getCompressionType(),
                    storageObject.getEncryptionStatus() == StorageObject.EncryptionStatus.ENCRYPTED,
                    storageObject.getEncryptionKeyId()
            );

            // Update access metrics
            storageObjectRepository.updateAccessMetrics(storageObject.getId(), LocalDateTime.now());

            // Log access
            logAccess(tenantId, storageObject.getId(), objectKey,
                    UUID.fromString(userId), StorageAccessLog.Operation.DOWNLOAD,
                    storageObject.getSizeBytes(), true, null);

            // Publish event
            eventPublisher.publishStorageAccessedEvent(storageObject, userId);

            return new ByteArrayInputStream(processedData);

        } catch (Exception e) {
            log.error("Failed to download object: {}", e.getMessage(), e);

            // Log failed access
            logAccess(tenantId, null, objectKey,
                    UUID.fromString(userId), StorageAccessLog.Operation.DOWNLOAD,
                    0L, false, e.getMessage());

            throw new StorageException("Download failed", e);
        }
    }

    /**
     * Get pre-signed download URL.
     */
    public StorageDownloadResponse getDownloadUrl(UUID tenantId, String userId,
                                                  String objectKey, Integer expirationMinutes) {
        log.info("Generating download URL for tenant: {}, key: {}", tenantId, objectKey);

        StorageObject storageObject = storageObjectRepository
                .findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(tenantId, objectKey)
                .orElseThrow(() -> new StorageException("Object not found"));

        StorageBackend backend = backendManager.getBackend(storageObject.getStorageBackend());

        StorageDownloadResponse response = backend.generateDownloadUrl(
                storageObject.getStorageLocation(),
                expirationMinutes
        );

        response.setRequiresDecryption(
                storageObject.getEncryptionStatus() == StorageObject.EncryptionStatus.ENCRYPTED
        );
        response.setIsCompressed(
                storageObject.getCompressionType() != StorageObject.CompressionType.NONE
        );

        // Log access
        logAccess(tenantId, storageObject.getId(), objectKey,
                UUID.fromString(userId), StorageAccessLog.Operation.DOWNLOAD,
                0L, true, null);

        return response;
    }

    /**
     * Delete an object from storage.
     */
    @Transactional
    @CacheEvict(value = "storage-metadata", key = "#tenantId + ':' + #objectKey")
    public void deleteObject(UUID tenantId, String userId, String objectKey, boolean permanent) {
        log.info("Deleting object for tenant: {}, key: {}, permanent: {}",
                tenantId, objectKey, permanent);

        StorageObject storageObject = storageObjectRepository
                .findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(tenantId, objectKey)
                .orElseThrow(() -> new StorageException("Object not found"));

        if (storageObject.getLegalHold()) {
            throw new StorageException("Cannot delete object under legal hold");
        }

        if (permanent) {
            // Delete from backend
            StorageBackend backend = backendManager.getBackend(storageObject.getStorageBackend());
            backend.delete(storageObject.getStorageLocation());

            // Delete all versions if versioning is enabled
            List<StorageObject> allVersions = storageObjectRepository
                    .findByTenantIdAndObjectKey(tenantId, objectKey);

            for (StorageObject version : allVersions) {
                backend.delete(version.getStorageLocation());
                storageObjectRepository.delete(version);
            }

            // Update tenant usage
            updateTenantUsage(tenantId, -storageObject.getSizeBytes(), -1L);

        } else {
            // Soft delete
            storageObjectRepository.softDelete(storageObject.getId(), LocalDateTime.now());
        }

        // Log access
        logAccess(tenantId, storageObject.getId(), objectKey,
                UUID.fromString(userId), StorageAccessLog.Operation.DELETE,
                0L, true, null);

        // Publish event
        eventPublisher.publishStorageDeletedEvent(storageObject, permanent);

        log.info("Successfully deleted object: {}", storageObject.getId());
    }

    /**
     * Query objects with filtering and pagination.
     */
    @Transactional(readOnly = true)
    public Page<StorageObjectResponse> queryObjects(UUID tenantId, StorageQueryRequest request) {
        Pageable pageable = PageRequest.of(
                request.getPage(),
                request.getSize(),
                Sort.by(Sort.Direction.fromString(request.getSortDirection()), request.getSortBy())
        );

        Page<StorageObject> objects;

        if (request.getObjectKeyPattern() != null) {
            objects = storageObjectRepository.findByTenantIdAndObjectKeyPattern(
                    tenantId, request.getObjectKeyPattern(), pageable
            );
        } else if (request.getStorageTier() != null) {
            objects = storageObjectRepository.findByTenantIdAndStorageTierAndIsDeletedFalse(
                    tenantId, request.getStorageTier(), pageable
            );
        } else {
            objects = storageObjectRepository.findByTenantIdAndIsDeletedFalse(tenantId, pageable);
        }

        return objects.map(StorageObjectResponse::from);
    }

    /**
     * Get storage statistics for a tenant.
     */
    @Cacheable(value = "storage-metadata", key = "#tenantId + ':statistics'")
    public StorageStatisticsResponse getStatistics(UUID tenantId) {
        TenantStorageConfig config = getTenantConfig(tenantId);

        Long totalStorage = config.getStorageQuotaBytes();
        Long usedStorage = config.getUsedStorageBytes();
        Long availableStorage = totalStorage - usedStorage;
        Long objectCount = config.getCurrentObjectCount();

        // Calculate storage by tier, format, and backend
        List<StorageObject> objects = storageObjectRepository.findByTenantIdAndIsDeletedFalse(
                tenantId, PageRequest.of(0, 10000)
        ).getContent();

        Map<String, Long> storageByTier = objects.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getStorageTier().name(),
                        Collectors.summingLong(StorageObject::getSizeBytes)
                ));

        Map<String, Long> storageByFormat = objects.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getDataFormat().name(),
                        Collectors.summingLong(StorageObject::getSizeBytes)
                ));

        Map<String, Long> storageByBackend = objects.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getStorageBackend().name(),
                        Collectors.summingLong(StorageObject::getSizeBytes)
                ));

        // Calculate compression savings
        double compressionSavings = objects.stream()
                .filter(o -> o.getOriginalSizeBytes() != null && o.getOriginalSizeBytes() > 0)
                .mapToDouble(o -> o.getOriginalSizeBytes() - o.getSizeBytes())
                .sum();

        double avgCompressionRatio = objects.stream()
                .filter(o -> o.getCompressionRatio() != null)
                .mapToDouble(StorageObject::getCompressionRatio)
                .average()
                .orElse(1.0);

        long encryptedCount = objects.stream()
                .filter(o -> o.getEncryptionStatus() == StorageObject.EncryptionStatus.ENCRYPTED)
                .count();

        long versionedCount = objects.stream()
                .filter(o -> o.getVersionNumber() > 1)
                .count();

        return StorageStatisticsResponse.builder()
                .totalStorageBytes(totalStorage)
                .usedStorageBytes(usedStorage)
                .availableStorageBytes(availableStorage)
                .objectCount(objectCount)
                .storageByTier(storageByTier)
                .storageByFormat(storageByFormat)
                .storageByBackend(storageByBackend)
                .compressionSavingsBytes(compressionSavings)
                .averageCompressionRatio(avgCompressionRatio)
                .encryptedObjectCount(encryptedCount)
                .versionedObjectCount(versionedCount)
                .build();
    }

    /**
     * Transition object to different storage tier.
     */
    @Transactional
    public StorageObjectResponse transitionTier(UUID tenantId, String userId,
                                                TierTransitionRequest request) {
        log.info("Transitioning object {} to tier {}", request.getObjectId(), request.getTargetTier());

        StorageObject storageObject = storageObjectRepository.findById(request.getObjectId())
                .orElseThrow(() -> new StorageException("Object not found"));

        if (!storageObject.getTenantId().equals(tenantId)) {
            throw new StorageException("Object does not belong to tenant");
        }

        StorageObject.StorageTier currentTier = storageObject.getStorageTier();
        StorageObject.StorageTier targetTier = request.getTargetTier();

        if (currentTier == targetTier) {
            return StorageObjectResponse.from(storageObject);
        }

        // Get current backend
        StorageBackend currentBackend = backendManager.getBackend(storageObject.getStorageBackend());

        // Determine target backend based on tier
        StorageObject.StorageBackend targetBackendType = determineBackendForTier(targetTier);
        StorageBackend targetBackend = backendManager.getBackend(targetBackendType);

        byte[] dataBytes;
        try (InputStream data = currentBackend.download(storageObject.getStorageLocation())) {
            dataBytes = data.readAllBytes();
        } catch (IOException e) {
            log.error("Failed to read data from storage backend", e);
            throw new StorageException("Failed to read object data during tier transition", e);
        }

        // Apply compression if requested
        if (request.getCompress() && request.getCompressionType() != null) {
            dataBytes = compressionService.compress(dataBytes, request.getCompressionType());
            storageObject.setCompressionType(request.getCompressionType());
            storageObject.setCompressionRatio((double) dataBytes.length / storageObject.getOriginalSizeBytes());
        }

        // Upload to new location
        String newLocation = targetBackend.move(
                storageObject.getStorageLocation(),
                keyGenerator.generateStorageLocation(tenantId, storageObject.getObjectKey(), targetTier),
                targetTier
        );

        // Update storage object
        storageObject.setStorageTier(targetTier);
        storageObject.setStorageBackend(targetBackendType);
        storageObject.setStorageLocation(newLocation);
        storageObject.setSizeBytes((long) dataBytes.length);
        storageObject.setUpdatedBy(userId);

        storageObject = storageObjectRepository.save(storageObject);

        // Log access
        logAccess(tenantId, storageObject.getId(), storageObject.getObjectKey(),
                UUID.fromString(userId), StorageAccessLog.Operation.TIER_TRANSITION,
                0L, true, null);

        // Publish event
        eventPublisher.publishStorageTieredEvent(storageObject, currentTier, targetTier);

        log.info("Successfully transitioned object to tier {}", targetTier);

        return StorageObjectResponse.from(storageObject);
    }

    /**
     * Get storage object metadata without downloading.
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "storage-metadata", key = "#tenantId + ':' + #objectKey")
    public StorageObjectResponse getObjectMetadata(UUID tenantId, String objectKey, Integer version) {
        log.info("Getting metadata for object: {} version: {}", objectKey, version);

        StorageObject storageObject;

        if (version != null) {
            storageObject = storageObjectRepository
                    .findByTenantIdAndObjectKeyAndVersionNumber(tenantId, objectKey, version)
                    .orElseThrow(() -> new StorageException("Object version not found"));
        } else {
            storageObject = storageObjectRepository
                    .findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(tenantId, objectKey)
                    .orElseThrow(() -> new StorageException("Object not found"));
        }

        return StorageObjectResponse.from(storageObject);
    }

    /**
     * Update storage object metadata.
     */
    @Transactional
    @CacheEvict(value = "storage-metadata", key = "#tenantId + ':' + #objectKey")
    public StorageObjectResponse updateObject(UUID tenantId, String userId,
                                              String objectKey, UpdateStorageRequest request) {
        log.info("Updating object metadata for: {}", objectKey);

        StorageObject storageObject = storageObjectRepository
                .findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(tenantId, objectKey)
                .orElseThrow(() -> new StorageException("Object not found"));

        // Update metadata fields
        if (request.getObjectName() != null) {
            storageObject.setObjectName(request.getObjectName());
        }

        if (request.getMetadata() != null) {
            storageObject.getMetadata().putAll(request.getMetadata());
        }

        if (request.getTags() != null) {
            storageObject.getTags().putAll(request.getTags());
        }

        if (request.getRetentionDays() != null) {
            storageObject.setRetentionExpiresAt(
                    LocalDateTime.now().plusDays(request.getRetentionDays())
            );
        }

        if (request.getLegalHold() != null) {
            storageObject.setLegalHold(request.getLegalHold());
        }

        storageObject.setUpdatedBy(userId);
        storageObject = storageObjectRepository.save(storageObject);

        // Publish event
        eventPublisher.publishStorageUpdatedEvent(storageObject, userId);

        log.info("Updated object metadata: {}", storageObject.getId());

        return StorageObjectResponse.from(storageObject);
    }

    // Helper methods

    private TenantStorageConfig getTenantConfig(UUID tenantId) {
        return tenantConfigRepository.findByTenantId(tenantId)
                .orElseThrow(() -> new StorageException("Tenant configuration not found"));
    }

    private void validateStorageQuota(TenantStorageConfig config, Long requiredBytes) {
        if (config.getStorageQuotaBytes() != null) {
            Long availableStorage = config.getStorageQuotaBytes() - config.getUsedStorageBytes();
            if (availableStorage < requiredBytes) {
                throw new StorageQuotaExceededException(
                        String.format("Storage quota exceeded. Available: %d bytes, Required: %d bytes",
                                availableStorage, requiredBytes)
                );
            }
        }

        if (config.getObjectCountLimit() != null) {
            if (config.getCurrentObjectCount() >= config.getObjectCountLimit()) {
                throw new StorageQuotaExceededException("Object count limit exceeded");
            }
        }
    }

    private ProcessedData processData(InputStream data, Long dataSize,
                                      boolean compress, StorageObject.CompressionType compressionType,
                                      boolean encrypt) throws Exception {
        byte[] dataBytes = data.readAllBytes();
        String checksum = ChecksumUtil.calculateSHA256(dataBytes);
        Double compressionRatio = 1.0;
        String encryptionKeyId = null;

        // Compression
        if (compress && compressionType != null) {
            byte[] compressedData = compressionService.compress(dataBytes, compressionType);
            compressionRatio = (double) compressedData.length / dataBytes.length;
            dataBytes = compressedData;
        } else {
            compressionType = StorageObject.CompressionType.NONE;
        }

        // Encryption
        if (encrypt) {
            EncryptionService.EncryptedData encryptedData = encryptionService.encrypt(dataBytes);
            dataBytes = encryptedData.data();
            encryptionKeyId = encryptedData.keyId();
        }

        return new ProcessedData(dataBytes, checksum, compressionType, compressionRatio,
                encrypt, encryptionKeyId);
    }

    private byte[] reverseProcessData(byte[] data, StorageObject.CompressionType compressionType,
                                      boolean encrypted, String encryptionKeyId) throws Exception {
        // Decryption
        if (encrypted && encryptionKeyId != null) {
            data = encryptionService.decrypt(data, encryptionKeyId);
        }

        // Decompression
        if (compressionType != null && compressionType != StorageObject.CompressionType.NONE) {
            data = compressionService.decompress(data, compressionType);
        }

        return data;
    }

    private Map<String, String> buildMetadata(CreateStorageRequest request) {
        Map<String, String> metadata = new HashMap<>();
        if (request.getMetadata() != null) {
            metadata.putAll(request.getMetadata());
        }
        metadata.put("format", request.getDataFormat().name());
        if (request.getSchemaVersion() != null) {
            metadata.put("schemaVersion", request.getSchemaVersion());
        }
        return metadata;
    }

    private void updateTenantUsage(UUID tenantId, long storageDelta, long countDelta) {
        tenantConfigRepository.updateStorageUsage(tenantId, storageDelta, countDelta);
    }

    private void logAccess(UUID tenantId, UUID objectId, String objectKey,
                           UUID userId, StorageAccessLog.Operation operation,
                           Long bytesTransferred, Boolean success, String errorMessage) {
        StorageAccessLog log = StorageAccessLog.builder()
                .tenantId(tenantId)
                .objectId(objectId != null ? objectId : UUID.randomUUID())
                .objectKey(objectKey)
                .userId(userId)
                .operation(operation)
                .bytesTransferred(bytesTransferred)
                .success(success)
                .errorMessage(errorMessage)
                .requestId(UUID.randomUUID().toString())
                .build();

        accessLogRepository.save(log);
    }

    private StorageObject.StorageBackend determineBackendForTier(StorageObject.StorageTier tier) {
        // Logic to determine best backend for tier
        return switch (tier) {
            case HOT -> StorageObject.StorageBackend.S3;
            case WARM -> StorageObject.StorageBackend.S3;
            case COLD -> StorageObject.StorageBackend.S3;
            case ARCHIVE -> StorageObject.StorageBackend.S3;
        };
    }

    private record ProcessedData(
            byte[] data,
            String checksum,
            StorageObject.CompressionType compressionType,
            Double compressionRatio,
            boolean encrypted,
            String encryptionKeyId
    ) {}
}