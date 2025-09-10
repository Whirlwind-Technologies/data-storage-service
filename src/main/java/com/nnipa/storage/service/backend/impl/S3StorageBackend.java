package com.nnipa.storage.service.backend.impl;

import com.nnipa.storage.config.properties.StorageProperties;
import com.nnipa.storage.entity.StorageObject;
import com.nnipa.storage.dto.response.StorageDownloadResponse;
import com.nnipa.storage.dto.response.StorageUploadResponse;
import com.nnipa.storage.exception.StorageException;
import com.nnipa.storage.service.backend.StorageBackend;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.InputStream;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "storage.backends.s3.enabled", havingValue = "true")
public class S3StorageBackend implements StorageBackend {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageProperties storageProperties;

    @Override
    @CircuitBreaker(name = "storage-backend")
    @Retry(name = "storage-backend")
    public StorageUploadResponse upload(UUID tenantId, String objectKey,
                                        InputStream data, Long sizeBytes,
                                        Map<String, String> metadata) {
        try {
            String bucketName = getBucketName(tenantId);
            String s3Key = buildS3Key(tenantId, objectKey);

            PutObjectRequest.Builder requestBuilder = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .metadata(metadata);

            // Add storage class based on tier
            if (metadata.containsKey("tier")) {
                requestBuilder.storageClass(mapTierToStorageClass(metadata.get("tier")));
            }

            PutObjectResponse response = s3Client.putObject(
                    requestBuilder.build(),
                    RequestBody.fromInputStream(data, sizeBytes)
            );

            return StorageUploadResponse.builder()
                    .objectKey(objectKey)
                    .storageLocation(String.format("s3://%s/%s", bucketName, s3Key))
                    .sizeBytes(sizeBytes)
                    .checksum(response.eTag())
                    .success(true)
                    .message("Upload successful")
                    .build();

        } catch (Exception e) {
            log.error("Failed to upload to S3: {}", e.getMessage(), e);
            throw new StorageException("S3 upload failed", e);
        }
    }

    @Override
    @CircuitBreaker(name = "storage-backend")
    @Retry(name = "storage-backend")
    public InputStream download(String storageLocation) {
        try {
            S3Location location = parseS3Location(storageLocation);

            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(location.bucket)
                    .key(location.key)
                    .build();

            return s3Client.getObject(request);

        } catch (Exception e) {
            log.error("Failed to download from S3: {}", e.getMessage(), e);
            throw new StorageException("S3 download failed", e);
        }
    }

    @Override
    public StorageUploadResponse generateUploadUrl(UUID tenantId, String objectKey,
                                                   Long sizeBytes, Integer expirationMinutes) {
        try {
            String bucketName = getBucketName(tenantId);
            String s3Key = buildS3Key(tenantId, objectKey);

            PutObjectRequest objectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(expirationMinutes))
                    .putObjectRequest(objectRequest)
                    .build();

            URL url = s3Presigner.presignPutObject(presignRequest).url();

            return StorageUploadResponse.builder()
                    .objectKey(objectKey)
                    .uploadUrl(url.toString())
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
            S3Location location = parseS3Location(storageLocation);

            GetObjectRequest objectRequest = GetObjectRequest.builder()
                    .bucket(location.bucket)
                    .key(location.key)
                    .build();

            GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(expirationMinutes))
                    .getObjectRequest(objectRequest)
                    .build();

            URL url = s3Presigner.presignGetObject(presignRequest).url();

            // Get object metadata
            HeadObjectResponse headResponse = s3Client.headObject(
                    HeadObjectRequest.builder()
                            .bucket(location.bucket)
                            .key(location.key)
                            .build()
            );

            return StorageDownloadResponse.builder()
                    .downloadUrl(url.toString())
                    .urlExpiresAt(LocalDateTime.now().plusMinutes(expirationMinutes))
                    .sizeBytes(headResponse.contentLength())
                    .contentType(headResponse.contentType())
                    .build();

        } catch (Exception e) {
            log.error("Failed to generate download URL: {}", e.getMessage(), e);
            throw new StorageException("Failed to generate download URL", e);
        }
    }

    @Override
    @CircuitBreaker(name = "storage-backend")
    public boolean delete(String storageLocation) {
        try {
            S3Location location = parseS3Location(storageLocation);

            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(location.bucket)
                    .key(location.key)
                    .build();

            s3Client.deleteObject(request);
            return true;

        } catch (Exception e) {
            log.error("Failed to delete from S3: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public String copy(String sourceLocation, String targetLocation) {
        try {
            S3Location source = parseS3Location(sourceLocation);
            S3Location target = parseS3Location(targetLocation);

            CopyObjectRequest request = CopyObjectRequest.builder()
                    .sourceBucket(source.bucket)
                    .sourceKey(source.key)
                    .destinationBucket(target.bucket)
                    .destinationKey(target.key)
                    .build();

            s3Client.copyObject(request);
            return targetLocation;

        } catch (Exception e) {
            log.error("Failed to copy in S3: {}", e.getMessage(), e);
            throw new StorageException("S3 copy failed", e);
        }
    }

    @Override
    public String move(String sourceLocation, String targetLocation,
                       StorageObject.StorageTier targetTier) {
        try {
            // Copy to new location with appropriate storage class
            S3Location source = parseS3Location(sourceLocation);
            S3Location target = parseS3Location(targetLocation);

            CopyObjectRequest request = CopyObjectRequest.builder()
                    .sourceBucket(source.bucket)
                    .sourceKey(source.key)
                    .destinationBucket(target.bucket)
                    .destinationKey(target.key)
                    .storageClass(mapTierToStorageClass(targetTier.name()))
                    .build();

            s3Client.copyObject(request);

            // Delete original
            delete(sourceLocation);

            return targetLocation;

        } catch (Exception e) {
            log.error("Failed to move in S3: {}", e.getMessage(), e);
            throw new StorageException("S3 move failed", e);
        }
    }

    @Override
    public boolean exists(String storageLocation) {
        try {
            S3Location location = parseS3Location(storageLocation);

            HeadObjectRequest request = HeadObjectRequest.builder()
                    .bucket(location.bucket)
                    .key(location.key)
                    .build();

            s3Client.headObject(request);
            return true;

        } catch (NoSuchKeyException e) {
            return false;
        } catch (Exception e) {
            log.error("Failed to check existence in S3: {}", e.getMessage(), e);
            throw new StorageException("S3 existence check failed", e);
        }
    }

    @Override
    public Map<String, String> getMetadata(String storageLocation) {
        try {
            S3Location location = parseS3Location(storageLocation);

            HeadObjectRequest request = HeadObjectRequest.builder()
                    .bucket(location.bucket)
                    .key(location.key)
                    .build();

            HeadObjectResponse response = s3Client.headObject(request);

            Map<String, String> metadata = new HashMap<>(response.metadata());
            metadata.put("contentType", response.contentType());
            metadata.put("contentLength", String.valueOf(response.contentLength()));
            metadata.put("lastModified", response.lastModified().toString());
            metadata.put("eTag", response.eTag());

            return metadata;

        } catch (Exception e) {
            log.error("Failed to get metadata from S3: {}", e.getMessage(), e);
            throw new StorageException("S3 metadata retrieval failed", e);
        }
    }

    @Override
    public void updateMetadata(String storageLocation, Map<String, String> metadata) {
        try {
            S3Location location = parseS3Location(storageLocation);

            // S3 requires copying object to update metadata
            CopyObjectRequest request = CopyObjectRequest.builder()
                    .sourceBucket(location.bucket)
                    .sourceKey(location.key)
                    .destinationBucket(location.bucket)
                    .destinationKey(location.key)
                    .metadata(metadata)
                    .metadataDirective(MetadataDirective.REPLACE)
                    .build();

            s3Client.copyObject(request);

        } catch (Exception e) {
            log.error("Failed to update metadata in S3: {}", e.getMessage(), e);
            throw new StorageException("S3 metadata update failed", e);
        }
    }

    @Override
    public StorageObject.StorageBackend getBackendType() {
        return StorageObject.StorageBackend.S3;
    }

    @Override
    public boolean isHealthy() {
        try {
            s3Client.listBuckets();
            return true;
        } catch (Exception e) {
            log.error("S3 health check failed: {}", e.getMessage());
            return false;
        }
    }

    private String getBucketName(UUID tenantId) {
        String prefix = storageProperties.getBackends().getS3().getBucketPrefix();
        return String.format("%s-%s", prefix, tenantId.toString().substring(0, 8));
    }

    private String buildS3Key(UUID tenantId, String objectKey) {
        return String.format("tenant/%s/%s", tenantId, objectKey);
    }

    private S3Location parseS3Location(String location) {
        if (!location.startsWith("s3://")) {
            throw new IllegalArgumentException("Invalid S3 location: " + location);
        }

        String path = location.substring(5);
        int slashIndex = path.indexOf('/');

        if (slashIndex == -1) {
            throw new IllegalArgumentException("Invalid S3 location: " + location);
        }

        return new S3Location(
                path.substring(0, slashIndex),
                path.substring(slashIndex + 1)
        );
    }

    private StorageClass mapTierToStorageClass(String tier) {
        return switch (tier.toUpperCase()) {
            case "HOT" -> StorageClass.STANDARD;
            case "WARM" -> StorageClass.STANDARD_IA;
            case "COLD" -> StorageClass.GLACIER;
            case "ARCHIVE" -> StorageClass.DEEP_ARCHIVE;
            default -> StorageClass.STANDARD;
        };
    }

    private record S3Location(String bucket, String key) {}
}