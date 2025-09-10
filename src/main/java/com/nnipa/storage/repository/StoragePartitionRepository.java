package com.nnipa.storage.repository;

import com.nnipa.storage.entity.StoragePartition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StoragePartitionRepository extends JpaRepository<StoragePartition, UUID> {

    Optional<StoragePartition> findByTenantIdAndPartitionKey(UUID tenantId, String partitionKey);

    List<StoragePartition> findByTenantIdAndIsActiveTrue(UUID tenantId);

    List<StoragePartition> findByShardId(Integer shardId);

    @Query("SELECT p FROM StoragePartition p WHERE p.tenantId = :tenantId ORDER BY p.objectCount ASC")
    List<StoragePartition> findLeastLoadedPartitions(@Param("tenantId") UUID tenantId);

    @Query("SELECT p.shardId, COUNT(p), SUM(p.sizeBytes) FROM StoragePartition p GROUP BY p.shardId")
    List<Object[]> getShardStatistics();

    @Query("SELECT p FROM StoragePartition p WHERE p.sizeBytes > :threshold OR p.objectCount > :countThreshold")
    List<StoragePartition> findPartitionsNeedingRebalance(@Param("threshold") Long sizeThreshold,
                                                          @Param("countThreshold") Long countThreshold);
}