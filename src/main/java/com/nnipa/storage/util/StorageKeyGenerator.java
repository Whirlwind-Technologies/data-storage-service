package com.nnipa.storage.util;

import com.nnipa.storage.entity.StorageObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * Utility for generating storage keys and locations.
 */
@Component
public class StorageKeyGenerator {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    /**
     * Generate a storage location based on tenant, key, and tier.
     */
    public String generateStorageLocation(UUID tenantId, String objectKey,
                                          StorageObject.StorageTier tier) {
        String date = LocalDateTime.now().format(DATE_FORMAT);
        String tierPath = tier.name().toLowerCase();

        return String.format("tenant/%s/%s/%s/%s",
                tenantId.toString(), tierPath, date, objectKey);
    }

    /**
     * Generate a unique object key if not provided.
     */
    public String generateObjectKey(String prefix) {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String uuid = UUID.randomUUID().toString().substring(0, 8);

        if (prefix != null && !prefix.isEmpty()) {
            return String.format("%s_%s_%s", prefix, timestamp, uuid);
        } else {
            return String.format("object_%s_%s", timestamp, uuid);
        }
    }

    /**
     * Generate a partition key for sharding.
     */
    public String generatePartitionKey(UUID tenantId, String objectKey, int shardCount) {
        int hash = (tenantId.toString() + objectKey).hashCode();
        int shardId = Math.abs(hash) % shardCount;

        return String.format("partition_%s_%d", tenantId.toString().substring(0, 8), shardId);
    }
}