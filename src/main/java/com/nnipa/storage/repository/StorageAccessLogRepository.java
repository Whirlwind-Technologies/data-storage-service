package com.nnipa.storage.repository;

import com.nnipa.storage.entity.StorageAccessLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface StorageAccessLogRepository extends JpaRepository<StorageAccessLog, UUID> {

    Page<StorageAccessLog> findByTenantId(UUID tenantId, Pageable pageable);

    Page<StorageAccessLog> findByTenantIdAndUserId(UUID tenantId, UUID userId, Pageable pageable);

    Page<StorageAccessLog> findByObjectId(UUID objectId, Pageable pageable);

    @Query("SELECT l FROM StorageAccessLog l WHERE l.tenantId = :tenantId AND l.accessedAt BETWEEN :startDate AND :endDate")
    Page<StorageAccessLog> findByTenantIdAndDateRange(@Param("tenantId") UUID tenantId,
                                                      @Param("startDate") LocalDateTime startDate,
                                                      @Param("endDate") LocalDateTime endDate,
                                                      Pageable pageable);

    @Query("SELECT l.operation, COUNT(l) FROM StorageAccessLog l WHERE l.tenantId = :tenantId AND l.accessedAt >= :since GROUP BY l.operation")
    List<Object[]> getOperationStatistics(@Param("tenantId") UUID tenantId, @Param("since") LocalDateTime since);

    @Query("SELECT l.userId, COUNT(l), SUM(l.bytesTransferred) FROM StorageAccessLog l WHERE l.tenantId = :tenantId AND l.accessedAt >= :since GROUP BY l.userId")
    List<Object[]> getUserAccessStatistics(@Param("tenantId") UUID tenantId, @Param("since") LocalDateTime since);
}