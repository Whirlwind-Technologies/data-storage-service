package com.nnipa.storage.service.backend;

import com.nnipa.storage.entity.StorageObject;
import com.nnipa.storage.dto.response.StorageDownloadResponse;
import com.nnipa.storage.dto.response.StorageUploadResponse;

import java.io.InputStream;
import java.util.Map;
import java.util.UUID;

/**
 * Base interface for all storage backend implementations.
 * Provides a unified API for different storage providers.
 */
public interface StorageBackend {

    /**
     * Upload data to the storage backend.
     */
    StorageUploadResponse upload(UUID tenantId, String objectKey, InputStream data,
                                 Long sizeBytes, Map<String, String> metadata);

    /**
     * Download data from the storage backend.
     */
    InputStream download(String storageLocation);

    /**
     * Generate a pre-signed URL for direct upload.
     */
    StorageUploadResponse generateUploadUrl(UUID tenantId, String objectKey,
                                            Long sizeBytes, Integer expirationMinutes);

    /**
     * Generate a pre-signed URL for direct download.
     */
    StorageDownloadResponse generateDownloadUrl(String storageLocation,
                                                Integer expirationMinutes);

    /**
     * Delete an object from storage.
     */
    boolean delete(String storageLocation);

    /**
     * Copy an object within the storage backend.
     */
    String copy(String sourceLocation, String targetLocation);

    /**
     * Move an object to a different tier or location.
     */
    String move(String sourceLocation, String targetLocation,
                StorageObject.StorageTier targetTier);

    /**
     * Check if an object exists.
     */
    boolean exists(String storageLocation);

    /**
     * Get object metadata without downloading content.
     */
    Map<String, String> getMetadata(String storageLocation);

    /**
     * Update object metadata.
     */
    void updateMetadata(String storageLocation, Map<String, String> metadata);

    /**
     * Get the backend type.
     */
    StorageObject.StorageBackend getBackendType();

    /**
     * Check if the backend is available and healthy.
     */
    boolean isHealthy();
}
