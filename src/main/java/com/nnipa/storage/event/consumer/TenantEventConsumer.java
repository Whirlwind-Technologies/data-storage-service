package com.nnipa.storage.event.consumer;

import com.google.protobuf.InvalidProtocolBufferException;
import com.nnipa.proto.tenant.TenantCreatedEvent;
import com.nnipa.proto.tenant.TenantDeactivatedEvent;
import com.nnipa.proto.tenant.TenantMigratedEvent;
import com.nnipa.storage.entity.TenantStorageConfig;
import com.nnipa.storage.repository.TenantStorageConfigRepository;
import com.nnipa.storage.service.TenantConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Consumes tenant-related events from Kafka to manage storage configurations.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TenantEventConsumer {

    private final TenantConfigService tenantConfigService;
    private final TenantStorageConfigRepository configRepository;

    /**
     * Handle tenant created event.
     */
    @KafkaListener(
            topics = "${spring.kafka.topics.tenant-created}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleTenantCreated(
            @Payload byte[] payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset,
            Acknowledgment acknowledgment) {

        try {
            TenantCreatedEvent event = TenantCreatedEvent.parseFrom(payload);
            log.info("Received tenant created event for tenant: {}",
                    event.getTenant().getTenantId());

            UUID tenantId = UUID.fromString(event.getTenant().getTenantId());

            // Check if config already exists
            if (configRepository.findByTenantId(tenantId).isPresent()) {
                log.warn("Storage config already exists for tenant: {}", tenantId);
                acknowledgment.acknowledge();
                return;
            }

            // Create default storage configuration for new tenant
            TenantStorageConfig config = TenantStorageConfig.builder()
                    .tenantId(tenantId)
                    .storageQuotaBytes(determineQuotaByPlan(event.getTenant().getSubscriptionTier().name()))
                    .objectCountLimit(determineObjectLimitByPlan(event.getTenant().getSubscriptionTier().name()))
                    .defaultStorageTier("HOT")
                    .defaultStorageBackend(determineDefaultBackend(event.getTenant().getOrganizationType().name()))
                    .encryptionEnabled(true)
                    .compressionEnabled(false)
                    .versioningEnabled(true)
                    .maxVersions(10)
                    .lifecycleEnabled(true)
                    .isActive(true)
                    .usedStorageBytes(0L)
                    .currentObjectCount(0L)
                    .build();

            configRepository.save(config);

            log.info("Created storage configuration for tenant: {}", tenantId);

            // Create default lifecycle policies
            createDefaultLifecyclePolicies(tenantId, event.getTenant().getOrganizationType().name());

            // Initialize storage partitions
            initializeStoragePartitions(tenantId);

            acknowledgment.acknowledge();

        } catch (InvalidProtocolBufferException e) {
            log.error("Failed to parse tenant created event", e);
            acknowledgment.acknowledge(); // Acknowledge to avoid reprocessing
        } catch (Exception e) {
            log.error("Error handling tenant created event", e);
            // Don't acknowledge - let it retry
            throw new RuntimeException("Failed to process tenant created event", e);
        }
    }

    /**
     * Handle tenant deactivated event.
     */
    @KafkaListener(
            topics = "${spring.kafka.topics.tenant-deactivated}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleTenantDeactivated(
            @Payload byte[] payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            Acknowledgment acknowledgment) {

        try {
            TenantDeactivatedEvent event = TenantDeactivatedEvent.parseFrom(payload);
            log.info("Received tenant deactivated event for tenant: {}",
                    event.getTenantId());

            UUID tenantId = UUID.fromString(event.getTenantId());

            // Deactivate storage configuration
            configRepository.findByTenantId(tenantId).ifPresent(config -> {
                config.setIsActive(false);
                configRepository.save(config);
                log.info("Deactivated storage configuration for tenant: {}", tenantId);
            });

            // TODO: Consider archiving or deleting data based on policy

            acknowledgment.acknowledge();

        } catch (InvalidProtocolBufferException e) {
            log.error("Failed to parse tenant deactivated event", e);
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error handling tenant deactivated event", e);
            throw new RuntimeException("Failed to process tenant deactivated event", e);
        }
    }

    /**
     * Handle tenant migrated event.
     */
    @KafkaListener(
            topics = "${spring.kafka.topics.tenant-migrated}",
            groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    @Transactional
    public void handleTenantMigrated(
            @Payload byte[] payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            Acknowledgment acknowledgment) {

        try {
            TenantMigratedEvent event = TenantMigratedEvent.parseFrom(payload);
            log.info("Received tenant migrated event for tenant: {}",
                    event.getMigration().getTenantId());

            UUID tenantId = UUID.fromString(event.getMigration().getTenantId());
            String fromStrategy = event.getMigration().getFromStrategy();
            String toStrategy = event.getMigration().getToStrategy();

            // Update storage configuration based on migration
            configRepository.findByTenantId(tenantId).ifPresent(config -> {
                // Adjust storage settings based on new isolation strategy
                if ("DATABASE_PER_TENANT".equals(toStrategy)) {
                    config.setDefaultStorageBackend("S3");
                    config.setStorageQuotaBytes(10737418240L); // 10GB
                } else if ("SCHEMA_PER_TENANT".equals(toStrategy)) {
                    config.setDefaultStorageBackend("MINIO");
                    config.setStorageQuotaBytes(5368709120L); // 5GB
                }

                configRepository.save(config);
                log.info("Updated storage configuration for migrated tenant: {}", tenantId);
            });

            acknowledgment.acknowledge();

        } catch (InvalidProtocolBufferException e) {
            log.error("Failed to parse tenant migrated event", e);
            acknowledgment.acknowledge();
        } catch (Exception e) {
            log.error("Error handling tenant migrated event", e);
            throw new RuntimeException("Failed to process tenant migrated event", e);
        }
    }

    // Helper methods

    private Long determineQuotaByPlan(String plan) {
        return switch (plan != null ? plan.toUpperCase() : "TRIAL") {
            case "ENTERPRISE" -> 1099511627776L; // 1TB
            case "PROFESSIONAL" -> 107374182400L; // 100GB
            case "STANDARD" -> 10737418240L; // 10GB
            case "TRIAL" -> 1073741824L; // 1GB
            default -> 1073741824L; // 1GB default
        };
    }

    private Long determineObjectLimitByPlan(String plan) {
        return switch (plan != null ? plan.toUpperCase() : "TRIAL") {
            case "ENTERPRISE" -> 1000000L;
            case "PROFESSIONAL" -> 100000L;
            case "STANDARD" -> 10000L;
            case "TRIAL" -> 1000L;
            default -> 1000L;
        };
    }

    private String determineDefaultBackend(String organizationType) {
        return switch (organizationType != null ? organizationType.toUpperCase() : "INDIVIDUAL") {
            case "GOVERNMENT", "FINANCIAL_INSTITUTION" -> "S3";
            case "HEALTHCARE", "ENTERPRISE" -> "S3";
            case "SMALL_BUSINESS", "NON_PROFIT" -> "MINIO";
            case "INDIVIDUAL" -> "FILESYSTEM";
            default -> "MINIO";
        };
    }

    private void createDefaultLifecyclePolicies(UUID tenantId, String organizationType) {
        // Implementation would create default lifecycle policies based on org type
        log.debug("Creating default lifecycle policies for tenant: {}", tenantId);
    }

    private void initializeStoragePartitions(UUID tenantId) {
        // Implementation would create initial storage partitions
        log.debug("Initializing storage partitions for tenant: {}", tenantId);
    }
}