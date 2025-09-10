package com.nnipa.storage.service.backend.impl;

import com.nnipa.storage.config.properties.StorageProperties;
import com.nnipa.storage.entity.StorageObject;
import com.nnipa.storage.dto.response.StorageDownloadResponse;
import com.nnipa.storage.dto.response.StorageUploadResponse;
import com.nnipa.storage.exception.StorageException;
import com.nnipa.storage.service.backend.StorageBackend;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.minio.*;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "storage.backends.minio.enabled", havingValue = "true")
public class MinioStorageBackend implements StorageBackend {

    private final MinioClient minioClient;
    private final StorageProperties storageProperties;

    @Override
    @CircuitBreaker(name = "storage-backend")
    @Retry(name = "storage-backend")
    public StorageUploadResponse upload(UUID tenantId, String objectKey,
                                        InputStream data, Long sizeBytes,
                                        Map<String, String> metadata) {
        try {
            String bucketName = getBucketName(tenantId);
            ensureBucketExists(bucketName);

            String minioKey = buildMinioKey(tenantId, objectKey);

            PutObjectArgs args = PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(minioKey)
                    .stream(data, sizeBytes, -1)
                    .userMetadata(metadata)
                    .build();

            ObjectWriteResponse response = minioClient.putObject(args);

            return StorageUploadResponse.builder()
                    .objectKey(objectKey)
                    .storageLocation(String.format("minio://%s/%s", bucketName, minioKey))
                    .sizeBytes(sizeBytes)
                    .checksum(response.etag())
                    .versionNumber(1)
                    .success(true)
                    .message("Upload successful")
                    .build();

        } catch (Exception e) {
            log.error("Failed to upload to MinIO: {}", e.getMessage(), e);
            throw new StorageException("MinIO upload failed", e);
        }
    }

    @Override
    @CircuitBreaker(name = "storage-backend")
    @Retry(name = "storage-backend")
    public InputStream download(String storageLocation) {
        try {
            MinioLocation location = parseMinioLocation(storageLocation);

            GetObjectArgs args = GetObjectArgs.builder()
                    .bucket(location.bucket)
                    .object(location.object)
                    .build();

            return minioClient.getObject(args);

        } catch (Exception e) {
            log.error("Failed to download from MinIO: {}", e.getMessage(), e);
            throw new StorageException("MinIO download failed", e);
        }
    }

    @Override
    public StorageUploadResponse generateUploadUrl(UUID tenantId, String objectKey,
                                                   Long sizeBytes, Integer expirationMinutes) {
        try {
            String bucketName = getBucketName(tenantId);
            ensureBucketExists(bucketName);

            String minioKey = buildMinioKey(tenantId, objectKey);

            String url = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.PUT)
                            .bucket(bucketName)
                            .object(minioKey)
                            .expiry(expirationMinutes, TimeUnit.MINUTES)
                            .build()
            );

            return StorageUploadResponse.builder()
                    .objectKey(objectKey)
                    .uploadUrl(url)
                    .uploadExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes))
                    .success(true)
                    .build();

        } catch (Exception e) {
            log.error("Failed to generate upload URL: {}", e.getMessage(), e);
            throw new StorageException("Failed to generate upload URL", e);
        }
    }

    @Override
    public StorageDownloadResponse generateDownloadUrl(String storageLocation,
                                                       Integer expirationMinutes) {
        try {
            MinioLocation location = parseMinioLocation(storageLocation);

            String url = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(location.bucket)
                            .object(location.object)
                            .expiry(expirationMinutes, TimeUnit.MINUTES)
                            .build()
            );

            // Get object metadata
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(location.bucket)
                            .object(location.object)
                            .build()
            );

            return StorageDownloadResponse.builder()
                    .downloadUrl(url)
                    .urlExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes))
                    .sizeBytes(stat.size())
                    .contentType(stat.contentType())
                    .build();

        } catch (Exception e) {
            log.error("Failed to generate download URL: {}", e.getMessage(), e);
            throw new StorageException("Failed to generate download URL", e);
        }
    }

    @Override
    public boolean delete(String storageLocation) {
        try {
            MinioLocation location = parseMinioLocation(storageLocation);

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(location.bucket)
                            .object(location.object)
                            .build()
            );

            return true;

        } catch (Exception e) {
            log.error("Failed to delete from MinIO: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public String copy(String sourceLocation, String targetLocation) {
        try {
            MinioLocation source = parseMinioLocation(sourceLocation);
            MinioLocation target = parseMinioLocation(targetLocation);

            CopySource copySource = CopySource.builder()
                    .bucket(source.bucket)
                    .object(source.object)
                    .build();

            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(target.bucket)
                            .object(target.object)
                            .source(copySource)
                            .build()
            );

            return targetLocation;

        } catch (Exception e) {
            log.error("Failed to copy in MinIO: {}", e.getMessage(), e);
            throw new StorageException("MinIO copy failed", e);
        }
    }

    @Override
    public String move(String sourceLocation, String targetLocation,
                       StorageObject.StorageTier targetTier) {
        String newLocation = copy(sourceLocation, targetLocation);
        delete(sourceLocation);
        return newLocation;
    }

    @Override
    public boolean exists(String storageLocation) {
        try {
            MinioLocation location = parseMinioLocation(storageLocation);

            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(location.bucket)
                            .object(location.object)
                            .build()
            );

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public Map<String, String> getMetadata(String storageLocation) {
        try {
            MinioLocation location = parseMinioLocation(storageLocation);

            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(location.bucket)
                            .object(location.object)
                            .build()
            );

            Map<String, String> metadata = new HashMap<>(stat.userMetadata());
            metadata.put("contentType", stat.contentType());
            metadata.put("size", String.valueOf(stat.size()));
            metadata.put("lastModified", stat.lastModified().toString());
            metadata.put("etag", stat.etag());

            return metadata;

        } catch (Exception e) {
            log.error("Failed to get metadata from MinIO: {}", e.getMessage(), e);
            throw new StorageException("MinIO metadata retrieval failed", e);
        }
    }

    @Override
    public void updateMetadata(String storageLocation, Map<String, String> metadata) {
        // MinIO doesn't support direct metadata update, need to copy object
        String tempLocation = storageLocation + ".tmp";
        copy(storageLocation, tempLocation);
        delete(storageLocation);

        MinioLocation location = parseMinioLocation(storageLocation);
        MinioLocation tempLoc = parseMinioLocation(tempLocation);

        try {
            CopySource copySource = CopySource.builder()
                    .bucket(tempLoc.bucket)
                    .object(tempLoc.object)
                    .build();

            minioClient.copyObject(
                    CopyObjectArgs.builder()
                            .bucket(location.bucket)
                            .object(location.object)
                            .source(copySource)
                            .userMetadata(metadata)
                            .metadataDirective(Directive.REPLACE)
                            .build()
            );

            delete(tempLocation);

        } catch (Exception e) {
            log.error("Failed to update metadata in MinIO: {}", e.getMessage(), e);
            throw new StorageException("MinIO metadata update failed", e);
        }
    }

    @Override
    public StorageObject.StorageBackend getBackendType() {
        return StorageObject.StorageBackend.MINIO;
    }

    @Override
    public boolean isHealthy() {
        try {
            minioClient.listBuckets();
            return true;
        } catch (Exception e) {
            log.error("MinIO health check failed: {}", e.getMessage());
            return false;
        }
    }

    private void ensureBucketExists(String bucketName) {
        try {
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(bucketName)
                            .build()
            );

            if (!exists) {
                minioClient.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(bucketName)
                                .build()
                );
                log.info("Created MinIO bucket: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("Failed to ensure bucket exists: {}", e.getMessage(), e);
            throw new StorageException("Failed to create bucket", e);
        }
    }

    private String getBucketName(UUID tenantId) {
        String prefix = storageProperties.getBackends().getMinio().getBucketPrefix();
        return String.format("%s-%s", prefix, tenantId.toString().substring(0, 8));
    }

    private String buildMinioKey(UUID tenantId, String objectKey) {
        return String.format("tenant/%s/%s", tenantId, objectKey);
    }

    private MinioLocation parseMinioLocation(String location) {
        if (!location.startsWith("minio://")) {
            throw new IllegalArgumentException("Invalid MinIO location: " + location);
        }

        String path = location.substring(8);
        int slashIndex = path.indexOf('/');

        if (slashIndex == -1) {
            throw new IllegalArgumentException("Invalid MinIO location: " + location);
        }

        return new MinioLocation(
                path.substring(0, slashIndex),
                path.substring(slashIndex + 1)
        );
    }

    private record MinioLocation(String bucket, String object) {}
}