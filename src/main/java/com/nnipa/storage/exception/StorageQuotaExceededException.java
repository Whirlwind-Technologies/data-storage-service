package com.nnipa.storage.exception;

/**
 * Exception thrown when storage quota is exceeded.
 */
public class StorageQuotaExceededException extends StorageException {

    public StorageQuotaExceededException(String message) {
        super(message);
    }
}