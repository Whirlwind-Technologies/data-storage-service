package com.nnipa.storage.repository;

import com.nnipa.storage.entity.StorageLifecyclePolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StorageLifecyclePolicyRepository extends JpaRepository<StorageLifecyclePolicy, UUID> {

    Optional<StorageLifecyclePolicy> findByTenantIdAndPolicyName(UUID tenantId, String policyName);

    List<StorageLifecyclePolicy> findByTenantIdAndIsActiveTrue(UUID tenantId);

    List<StorageLifecyclePolicy> findByIsActiveTrueOrderByPriorityAsc();

    @Query("SELECT p FROM StorageLifecyclePolicy p WHERE p.isActive = true AND (p.tenantId = :tenantId OR p.tenantId IS NULL) ORDER BY p.priority ASC")
    List<StorageLifecyclePolicy> findApplicablePolicies(@Param("tenantId") UUID tenantId);

    @Query("SELECT p FROM StorageLifecyclePolicy p WHERE p.applyToPattern LIKE :pattern AND p.isActive = true")
    List<StorageLifecyclePolicy> findPoliciesByPattern(@Param("pattern") String pattern);

    Page<StorageLifecyclePolicy> findByTenantId(UUID tenantId, Pageable pageable);

    Page<StorageLifecyclePolicy> findByTenantIdAndIsActiveTrue(UUID tenantId, Pageable pageable);
}
