package com.nnipa.storage.repository;

import com.nnipa.storage.entity.StorageObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StorageObjectRepository extends JpaRepository<StorageObject, UUID> {

    Optional<StorageObject> findByTenantIdAndObjectKeyAndIsCurrentVersionTrue(UUID tenantId, String objectKey);

    Optional<StorageObject> findByTenantIdAndObjectKeyAndVersionNumber(UUID tenantId, String objectKey, Integer versionNumber);

    List<StorageObject> findByTenantIdAndObjectKey(UUID tenantId, String objectKey);

    Page<StorageObject> findByTenantIdAndIsDeletedFalse(UUID tenantId, Pageable pageable);

    Page<StorageObject> findByTenantIdAndStorageTierAndIsDeletedFalse(UUID tenantId, StorageObject.StorageTier tier, Pageable pageable);

    @Query("SELECT s FROM StorageObject s WHERE s.tenantId = :tenantId AND s.objectKey LIKE :pattern AND s.isCurrentVersion = true AND s.isDeleted = false")
    Page<StorageObject> findByTenantIdAndObjectKeyPattern(@Param("tenantId") UUID tenantId, @Param("pattern") String pattern, Pageable pageable);

    @Query("SELECT s FROM StorageObject s WHERE s.storageTier = :fromTier AND s.createdAt < :beforeDate AND s.isDeleted = false")
    List<StorageObject> findObjectsForTierTransition(@Param("fromTier") StorageObject.StorageTier fromTier, @Param("beforeDate") LocalDateTime beforeDate);

    @Query("SELECT s FROM StorageObject s WHERE s.lastAccessedAt < :beforeDate AND s.storageTier = :tier AND s.isDeleted = false")
    List<StorageObject> findInactiveObjectsInTier(@Param("tier") StorageObject.StorageTier tier, @Param("beforeDate") LocalDateTime beforeDate);

    @Query("SELECT s FROM StorageObject s WHERE s.retentionExpiresAt < :now AND s.legalHold = false AND s.isDeleted = false")
    List<StorageObject> findExpiredObjects(@Param("now") LocalDateTime now);

    @Query("SELECT SUM(s.sizeBytes) FROM StorageObject s WHERE s.tenantId = :tenantId AND s.isDeleted = false")
    Long getTotalStorageUsedByTenant(@Param("tenantId") UUID tenantId);

    @Query("SELECT COUNT(s) FROM StorageObject s WHERE s.tenantId = :tenantId AND s.isCurrentVersion = true AND s.isDeleted = false")
    Long getObjectCountByTenant(@Param("tenantId") UUID tenantId);

    @Modifying
    @Query("UPDATE StorageObject s SET s.lastAccessedAt = :accessTime, s.accessCount = s.accessCount + 1 WHERE s.id = :objectId")
    void updateAccessMetrics(@Param("objectId") UUID objectId, @Param("accessTime") LocalDateTime accessTime);

    @Modifying
    @Query("UPDATE StorageObject s SET s.isCurrentVersion = false WHERE s.tenantId = :tenantId AND s.objectKey = :objectKey AND s.id != :currentId")
    void markOtherVersionsAsNonCurrent(@Param("tenantId") UUID tenantId, @Param("objectKey") String objectKey, @Param("currentId") UUID currentId);

    @Modifying
    @Query("UPDATE StorageObject s SET s.isDeleted = true, s.deletedAt = :deletedAt WHERE s.id = :objectId")
    void softDelete(@Param("objectId") UUID objectId, @Param("deletedAt") LocalDateTime deletedAt);

    boolean existsByTenantIdAndObjectKeyAndIsDeletedFalse(UUID tenantId, String objectKey);
}