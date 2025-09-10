package com.nnipa.storage.repository;

import com.nnipa.storage.entity.TenantStorageConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantStorageConfigRepository extends JpaRepository<TenantStorageConfig, UUID> {

    Optional<TenantStorageConfig> findByTenantId(UUID tenantId);

    @Modifying
    @Query("UPDATE TenantStorageConfig c SET c.usedStorageBytes = c.usedStorageBytes + :delta, c.currentObjectCount = c.currentObjectCount + :countDelta WHERE c.tenantId = :tenantId")
    void updateStorageUsage(@Param("tenantId") UUID tenantId, @Param("delta") Long storageDelta, @Param("countDelta") Long countDelta);

    @Query("SELECT c.storageQuotaBytes - c.usedStorageBytes FROM TenantStorageConfig c WHERE c.tenantId = :tenantId")
    Long getAvailableStorage(@Param("tenantId") UUID tenantId);

    @Query("SELECT CASE WHEN c.usedStorageBytes + :requiredBytes > c.storageQuotaBytes THEN false ELSE true END FROM TenantStorageConfig c WHERE c.tenantId = :tenantId")
    Boolean hasStorageCapacity(@Param("tenantId") UUID tenantId, @Param("requiredBytes") Long requiredBytes);
}