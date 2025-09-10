package com.nnipa.storage.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageDownloadResponse {

    private String downloadUrl;
    private LocalDateTime urlExpiresAt;
    private Long sizeBytes;
    private String contentType;
    private String fileName;
    private Boolean requiresDecryption;
    private Boolean isCompressed;
}