package com.nnipa.storage.service;

import com.nnipa.storage.entity.LifecycleRule;
import com.nnipa.storage.entity.StorageLifecyclePolicy;
import com.nnipa.storage.entity.StorageObject;
import com.nnipa.storage.dto.request.CreateLifecyclePolicyRequest;
import com.nnipa.storage.dto.request.LifecycleRuleRequest;
import com.nnipa.storage.dto.response.LifecyclePolicyResponse;
import com.nnipa.storage.event.publisher.StorageEventPublisher;
import com.nnipa.storage.exception.StorageException;
import com.nnipa.storage.repository.StorageLifecyclePolicyRepository;
import com.nnipa.storage.repository.StorageObjectRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for managing storage lifecycle policies.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LifecycleService {

    private final StorageLifecyclePolicyRepository policyRepository;
    private final StorageObjectRepository objectRepository;
    private final StorageEventPublisher eventPublisher;

    /**
     * Create a new lifecycle policy.
     */
    @Transactional
    public LifecyclePolicyResponse createPolicy(UUID tenantId, String userId,
                                                CreateLifecyclePolicyRequest request) {
        log.info("Creating lifecycle policy: {} for tenant: {}", request.getPolicyName(), tenantId);

        // Check if policy name already exists
        if (policyRepository.findByTenantIdAndPolicyName(tenantId, request.getPolicyName()).isPresent()) {
            throw new StorageException("Policy with this name already exists");
        }

        StorageLifecyclePolicy policy = StorageLifecyclePolicy.builder()
                .tenantId(tenantId)
                .policyName(request.getPolicyName())
                .description(request.getDescription())
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .priority(request.getPriority() != null ? request.getPriority() : 100)
                .applyToPattern(request.getApplyToPattern())
                .applyToTags(request.getApplyToTags() != null ? request.getApplyToTags() : new ArrayList<>())
                .rules(new ArrayList<>())
                .createdBy(userId)
                .build();

        // Add rules
        if (request.getRules() != null) {
            for (LifecycleRuleRequest ruleRequest : request.getRules()) {
                LifecycleRule rule = buildLifecycleRule(ruleRequest);
                policy.getRules().add(rule);
            }
        }

        policy = policyRepository.save(policy);

        log.info("Created lifecycle policy: {}", policy.getId());

        return LifecyclePolicyResponse.from(policy);
    }

    /**
     * Get lifecycle policies for tenant.
     */
    public Page<LifecyclePolicyResponse> getPolicies(UUID tenantId, boolean activeOnly, Pageable pageable) {
        Page<StorageLifecyclePolicy> policies;

        if (activeOnly) {
            policies = policyRepository.findByTenantIdAndIsActiveTrue(tenantId, pageable);
        } else {
            policies = policyRepository.findByTenantId(tenantId, pageable);
        }

        return policies.map(LifecyclePolicyResponse::from);
    }

    /**
     * Get lifecycle policy by ID.
     */
    public LifecyclePolicyResponse getPolicy(UUID tenantId, UUID policyId) {
        StorageLifecyclePolicy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new StorageException("Policy not found"));

        if (!policy.getTenantId().equals(tenantId)) {
            throw new StorageException("Policy does not belong to tenant");
        }

        return LifecyclePolicyResponse.from(policy);
    }

    /**
     * Update lifecycle policy.
     */
    @Transactional
    public LifecyclePolicyResponse updatePolicy(UUID tenantId, String userId, UUID policyId,
                                                CreateLifecyclePolicyRequest request) {
        log.info("Updating lifecycle policy: {}", policyId);

        StorageLifecyclePolicy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new StorageException("Policy not found"));

        if (!policy.getTenantId().equals(tenantId)) {
            throw new StorageException("Policy does not belong to tenant");
        }

        // Update fields
        if (request.getPolicyName() != null) {
            policy.setPolicyName(request.getPolicyName());
        }
        if (request.getDescription() != null) {
            policy.setDescription(request.getDescription());
        }
        if (request.getIsActive() != null) {
            policy.setIsActive(request.getIsActive());
        }
        if (request.getPriority() != null) {
            policy.setPriority(request.getPriority());
        }
        if (request.getApplyToPattern() != null) {
            policy.setApplyToPattern(request.getApplyToPattern());
        }
        if (request.getApplyToTags() != null) {
            policy.setApplyToTags(request.getApplyToTags());
        }

        // Update rules
        if (request.getRules() != null) {
            policy.getRules().clear();
            for (LifecycleRuleRequest ruleRequest : request.getRules()) {
                LifecycleRule rule = buildLifecycleRule(ruleRequest);
                policy.getRules().add(rule);
            }
        }

        policy.setUpdatedAt(LocalDateTime.now());
        policy = policyRepository.save(policy);

        log.info("Updated lifecycle policy: {}", policyId);

        return LifecyclePolicyResponse.from(policy);
    }

    /**
     * Delete lifecycle policy.
     */
    @Transactional
    public void deletePolicy(UUID tenantId, UUID policyId) {
        log.info("Deleting lifecycle policy: {}", policyId);

        StorageLifecyclePolicy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new StorageException("Policy not found"));

        if (!policy.getTenantId().equals(tenantId)) {
            throw new StorageException("Policy does not belong to tenant");
        }

        policyRepository.delete(policy);

        log.info("Deleted lifecycle policy: {}", policyId);
    }

    /**
     * Apply lifecycle policy manually.
     */
    @Transactional
    public Map<String, Object> applyPolicy(UUID tenantId, String userId, UUID policyId,
                                           String objectKeyPattern) {
        log.info("Applying lifecycle policy: {} for tenant: {}", policyId, tenantId);

        StorageLifecyclePolicy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new StorageException("Policy not found"));

        if (!policy.getTenantId().equals(tenantId)) {
            throw new StorageException("Policy does not belong to tenant");
        }

        if (!policy.getIsActive()) {
            throw new StorageException("Policy is not active");
        }

        // Find objects to apply policy to
        List<StorageObject> objects;
        if (objectKeyPattern != null) {
            objects = objectRepository.findByTenantIdAndObjectKeyPattern(
                    tenantId, objectKeyPattern, Pageable.unpaged()
            ).getContent();
        } else if (policy.getApplyToPattern() != null) {
            objects = objectRepository.findByTenantIdAndObjectKeyPattern(
                    tenantId, policy.getApplyToPattern(), Pageable.unpaged()
            ).getContent();
        } else {
            objects = objectRepository.findByTenantIdAndIsDeletedFalse(
                    tenantId, Pageable.unpaged()
            ).getContent();
        }

        int objectsProcessed = 0;
        int objectsTransitioned = 0;
        int objectsDeleted = 0;
        List<String> errors = new ArrayList<>();

        for (StorageObject object : objects) {
            try {
                boolean modified = applyRulesToObject(object, policy.getRules());
                if (modified) {
                    objectRepository.save(object);
                    objectsTransitioned++;
                }
                objectsProcessed++;
            } catch (Exception e) {
                log.error("Failed to apply policy to object: {}", object.getId(), e);
                errors.add(String.format("Object %s: %s", object.getObjectKey(), e.getMessage()));
            }
        }

        // Publish event
        eventPublisher.publishLifecyclePolicyAppliedEvent(policy, objectsProcessed, objectsTransitioned);

        Map<String, Object> result = new HashMap<>();
        result.put("policyId", policyId);
        result.put("policyName", policy.getPolicyName());
        result.put("objectsProcessed", objectsProcessed);
        result.put("objectsTransitioned", objectsTransitioned);
        result.put("objectsDeleted", objectsDeleted);
        result.put("errors", errors);
        result.put("appliedAt", LocalDateTime.now());

        log.info("Applied lifecycle policy: {} - Processed: {}, Transitioned: {}",
                policyId, objectsProcessed, objectsTransitioned);

        return result;
    }

    private LifecycleRule buildLifecycleRule(LifecycleRuleRequest request) {
        return LifecycleRule.builder()
                .ruleType(request.getRuleType())
                .fromTier(request.getFromTier())
                .toTier(request.getToTier())
                .daysAfterCreation(request.getDaysAfterCreation())
                .daysAfterLastAccess(request.getDaysAfterLastAccess())
                .daysAfterModification(request.getDaysAfterModification())
                .enableCompression(request.getEnableCompression())
                .compressionType(request.getCompressionType())
                .enableEncryption(request.getEnableEncryption())
                .deleteAfterDays(request.getDeleteAfterDays())
                .ruleOrder(request.getRuleOrder())
                .build();
    }

    private boolean applyRulesToObject(StorageObject object, List<LifecycleRule> rules) {
        boolean modified = false;
        LocalDateTime now = LocalDateTime.now();

        for (LifecycleRule rule : rules.stream()
                .sorted(Comparator.comparing(LifecycleRule::getRuleOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .collect(Collectors.toList())) {

            switch (rule.getRuleType()) {
                case TRANSITION:
                    if (shouldTransition(object, rule, now)) {
                        object.setStorageTier(rule.getToTier());
                        modified = true;
                    }
                    break;

                case COMPRESSION:
                    if (rule.getEnableCompression() &&
                            object.getCompressionType() == StorageObject.CompressionType.NONE) {
                        object.setCompressionType(rule.getCompressionType());
                        modified = true;
                    }
                    break;

                case ENCRYPTION:
                    if (rule.getEnableEncryption() &&
                            object.getEncryptionStatus() != StorageObject.EncryptionStatus.ENCRYPTED) {
                        object.setEncryptionStatus(StorageObject.EncryptionStatus.PENDING_ENCRYPTION);
                        modified = true;
                    }
                    break;

                case EXPIRATION:
                    if (shouldExpire(object, rule, now)) {
                        object.setIsDeleted(true);
                        object.setDeletedAt(now);
                        modified = true;
                    }
                    break;
            }
        }

        return modified;
    }

    private boolean shouldTransition(StorageObject object, LifecycleRule rule, LocalDateTime now) {
        if (rule.getFromTier() != null && object.getStorageTier() != rule.getFromTier()) {
            return false;
        }

        if (rule.getDaysAfterCreation() != null) {
            LocalDateTime threshold = object.getCreatedAt().plusDays(rule.getDaysAfterCreation());
            return now.isAfter(threshold);
        }

        if (rule.getDaysAfterLastAccess() != null && object.getLastAccessedAt() != null) {
            LocalDateTime threshold = object.getLastAccessedAt().plusDays(rule.getDaysAfterLastAccess());
            return now.isAfter(threshold);
        }

        if (rule.getDaysAfterModification() != null && object.getUpdatedAt() != null) {
            LocalDateTime threshold = object.getUpdatedAt().plusDays(rule.getDaysAfterModification());
            return now.isAfter(threshold);
        }

        return false;
    }

    private boolean shouldExpire(StorageObject object, LifecycleRule rule, LocalDateTime now) {
        if (object.getLegalHold()) {
            return false; // Never expire objects under legal hold
        }

        if (rule.getDeleteAfterDays() != null) {
            LocalDateTime threshold = object.getCreatedAt().plusDays(rule.getDeleteAfterDays());
            return now.isAfter(threshold);
        }

        return false;
    }
}