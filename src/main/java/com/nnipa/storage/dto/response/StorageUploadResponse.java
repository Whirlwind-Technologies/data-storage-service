package com.nnipa.storage.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageUploadResponse {

    private UUID objectId;
    private String objectKey;
    private String storageLocation;
    private Long sizeBytes;
    private String checksum;
    private String uploadUrl;
    private LocalDateTime uploadExpiresAt;
    private Integer versionNumber;
    private String message;
    private Boolean success;
}