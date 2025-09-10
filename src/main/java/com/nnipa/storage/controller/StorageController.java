package com.nnipa.storage.controller;

import com.nnipa.storage.dto.request.*;
import com.nnipa.storage.dto.response.*;
import com.nnipa.storage.service.StorageService;
import com.nnipa.storage.util.TenantContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

/**
 * REST controller for storage operations.
 */
@Slf4j
@RestController
@RequestMapping("/v1/storage")
@RequiredArgsConstructor
@Tag(name = "Storage", description = "Storage management operations")
public class StorageController {

    private final StorageService storageService;

    /**
     * Upload a file to storage.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a file to storage")
    public ResponseEntity<StorageObjectResponse> uploadFile(
            @RequestPart("file") MultipartFile file,
            @RequestPart("metadata") @Valid CreateStorageRequest request,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        log.info("Upload request for file: {} by user: {}", file.getOriginalFilename(), userId);

        try {
            UUID tenantId = TenantContext.getCurrentTenant();

            StorageObjectResponse response = storageService.uploadObject(
                    tenantId,
                    userId,
                    request,
                    file.getInputStream(),
                    file.getSize()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(response);

        } catch (Exception e) {
            log.error("Upload failed", e);
            throw new RuntimeException("Upload failed: " + e.getMessage());
        }
    }

    /**
     * Download a file from storage.
     */
    @GetMapping("/download/{objectKey}")
    @Operation(summary = "Download a file from storage")
    public void downloadFile(
            @PathVariable String objectKey,
            @RequestParam(required = false) Integer version,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId,
            HttpServletResponse response) {

        log.info("Download request for object: {} by user: {}", objectKey, userId);

        try {
            UUID tenantId = TenantContext.getCurrentTenant();

            InputStream data = storageService.downloadObject(
                    tenantId,
                    userId,
                    objectKey,
                    version
            );

            response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=\"" + objectKey + "\"");

            data.transferTo(response.getOutputStream());
            response.flushBuffer();

        } catch (Exception e) {
            log.error("Download failed", e);
            throw new RuntimeException("Download failed: " + e.getMessage());
        }
    }

    /**
     * Get pre-signed download URL.
     */
    @GetMapping("/download-url/{objectKey}")
    @Operation(summary = "Get pre-signed download URL")
    public ResponseEntity<StorageDownloadResponse> getDownloadUrl(
            @PathVariable String objectKey,
            @RequestParam(defaultValue = "60") Integer expirationMinutes,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        StorageDownloadResponse response = storageService.getDownloadUrl(
                tenantId,
                userId,
                objectKey,
                expirationMinutes
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Query storage objects with filtering and pagination.
     */
    @PostMapping("/query")
    @Operation(summary = "Query storage objects")
    public ResponseEntity<Page<StorageObjectResponse>> queryObjects(
            @RequestBody @Valid StorageQueryRequest request,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        Page<StorageObjectResponse> objects = storageService.queryObjects(tenantId, request);

        return ResponseEntity.ok(objects);
    }

    /**
     * Get storage object metadata.
     */
    @GetMapping("/{objectKey}")
    @Operation(summary = "Get storage object metadata")
    public ResponseEntity<StorageObjectResponse> getObjectMetadata(
            @PathVariable String objectKey,
            @RequestParam(required = false) Integer version,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        StorageObjectResponse response = storageService.getObjectMetadata(
                tenantId,
                objectKey,
                version
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Update storage object metadata.
     */
    @PutMapping("/{objectKey}")
    @Operation(summary = "Update storage object metadata")
    public ResponseEntity<StorageObjectResponse> updateObject(
            @PathVariable String objectKey,
            @RequestBody @Valid UpdateStorageRequest request,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        StorageObjectResponse response = storageService.updateObject(
                tenantId,
                userId,
                objectKey,
                request
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Delete storage object.
     */
    @DeleteMapping("/{objectKey}")
    @Operation(summary = "Delete storage object")
    public ResponseEntity<Void> deleteObject(
            @PathVariable String objectKey,
            @RequestParam(defaultValue = "false") boolean permanent,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        storageService.deleteObject(tenantId, userId, objectKey, permanent);

        return ResponseEntity.noContent().build();
    }

    /**
     * Transition object to different storage tier.
     */
    @PostMapping("/tier-transition")
    @Operation(summary = "Transition object to different storage tier")
    public ResponseEntity<StorageObjectResponse> transitionTier(
            @RequestBody @Valid TierTransitionRequest request,
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        StorageObjectResponse response = storageService.transitionTier(
                tenantId,
                userId,
                request
        );

        return ResponseEntity.ok(response);
    }

    /**
     * Get storage statistics for tenant.
     */
    @GetMapping("/statistics")
    @Operation(summary = "Get storage statistics")
    public ResponseEntity<StorageStatisticsResponse> getStatistics(
            @RequestHeader(value = "X-User-ID", required = false, defaultValue = "system") String userId) {

        UUID tenantId = TenantContext.getCurrentTenant();

        StorageStatisticsResponse statistics = storageService.getStatistics(tenantId);

        return ResponseEntity.ok(statistics);
    }
}