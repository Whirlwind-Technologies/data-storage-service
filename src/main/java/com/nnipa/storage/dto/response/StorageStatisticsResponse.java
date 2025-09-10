package com.nnipa.storage.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageStatisticsResponse {

    private Long totalStorageBytes;
    private Long usedStorageBytes;
    private Long availableStorageBytes;
    private Long objectCount;
    private Map<String, Long> storageByTier;
    private Map<String, Long> storageByFormat;
    private Map<String, Long> storageByBackend;
    private Double compressionSavingsBytes;
    private Double averageCompressionRatio;
    private Long encryptedObjectCount;
    private Long versionedObjectCount;
}