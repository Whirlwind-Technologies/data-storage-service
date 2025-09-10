package com.nnipa.storage.service.backend;

import com.nnipa.storage.entity.StorageObject;
import com.nnipa.storage.exception.StorageException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages and provides access to different storage backend implementations.
 */
@Slf4j
@Component
public class StorageBackendManager {

    private final Map<StorageObject.StorageBackend, StorageBackend> backends = new HashMap<>();

    @Autowired(required = false)
    public void setBackends(List<StorageBackend> backendList) {
        for (StorageBackend backend : backendList) {
            backends.put(backend.getBackendType(), backend);
            log.info("Registered storage backend: {}", backend.getBackendType());
        }
    }

    /**
     * Get a storage backend by type.
     */
    public StorageBackend getBackend(StorageObject.StorageBackend type) {
        StorageBackend backend = backends.get(type);
        if (backend == null) {
            throw new StorageException("Storage backend not available: " + type);
        }
        return backend;
    }

    /**
     * Check if a backend is available.
     */
    public boolean isBackendAvailable(StorageObject.StorageBackend type) {
        return backends.containsKey(type);
    }

    /**
     * Get the default backend.
     */
    public StorageBackend getDefaultBackend() {
        // Try S3 first, then MinIO, then filesystem
        if (backends.containsKey(StorageObject.StorageBackend.S3)) {
            return backends.get(StorageObject.StorageBackend.S3);
        } else if (backends.containsKey(StorageObject.StorageBackend.MINIO)) {
            return backends.get(StorageObject.StorageBackend.MINIO);
        } else if (backends.containsKey(StorageObject.StorageBackend.FILESYSTEM)) {
            return backends.get(StorageObject.StorageBackend.FILESYSTEM);
        } else {
            throw new StorageException("No storage backend available");
        }
    }

    /**
     * Get all available backends.
     */
    public Map<StorageObject.StorageBackend, StorageBackend> getAllBackends() {
        return new HashMap<>(backends);
    }
}