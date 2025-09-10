package com.nnipa.storage.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a data partition for sharding and distribution.
 */
@Entity
@Table(name = "storage_partitions", indexes = {
        @Index(name = "idx_partition_tenant", columnList = "tenant_id"),
        @Index(name = "idx_partition_key", columnList = "partition_key"),
        @Index(name = "idx_shard_id", columnList = "shard_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoragePartition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "partition_key", nullable = false, unique = true)
    private String partitionKey;

    @Column(name = "shard_id", nullable = false)
    private Integer shardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "partition_strategy", nullable = false)
    private PartitionStrategy partitionStrategy;

    @Column(name = "storage_backend", nullable = false)
    private String storageBackend;

    @Column(name = "storage_location", nullable = false)
    private String storageLocation;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Column(name = "object_count")
    private Long objectCount;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "last_rebalanced_at")
    private LocalDateTime lastRebalancedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum PartitionStrategy {
        HASH, RANGE, LIST, COMPOSITE
    }
}