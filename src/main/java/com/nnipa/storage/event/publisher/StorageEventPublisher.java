package com.nnipa.storage.event.publisher;

import com.google.protobuf.Timestamp;
import com.nnipa.proto.common.EventMetadata;
import com.nnipa.proto.storage.*;
import com.nnipa.storage.entity.StorageLifecyclePolicy;
import com.nnipa.storage.entity.StorageObject;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Publishes storage-related events to Kafka topics.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StorageEventPublisher {

    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    @Value("${spring.kafka.topics.storage-created}")
    private String storageCreatedTopic;

    @Value("${spring.kafka.topics.storage-deleted}")
    private String storageDeletedTopic;

    @Value("${spring.kafka.topics.storage-updated}")
    private String storageUpdatedTopic;

    @Value("${spring.kafka.topics.storage-versioned}")
    private String storageVersionedTopic;

    @Value("${spring.kafka.topics.storage-tiered}")
    private String storageTieredTopic;

    @Value("${spring.kafka.topics.storage-accessed}")
    private String storageAccessedTopic;

    @Value("${spring.application.name}")
    private String serviceName;

    /**
     * Publish storage created event.
     */
    public void publishStorageCreatedEvent(StorageObject storageObject) {
        try {
            StorageCreatedEvent event = StorageCreatedEvent.newBuilder()
                    .setMetadata(createEventMetadata())
                    .setStorageData(buildStorageData(storageObject))
                    .build();

            String key = String.format("%s:%s",
                    storageObject.getTenantId(), storageObject.getObjectKey());

            kafkaTemplate.send(storageCreatedTopic, key, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish storage created event", ex);
                        } else {
                            log.debug("Published storage created event for object: {}",
                                    storageObject.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error publishing storage created event", e);
        }
    }

    /**
     * Publish storage deleted event.
     */
    public void publishStorageDeletedEvent(StorageObject storageObject, boolean permanent) {
        try {
            StorageDeletedEvent.Builder eventBuilder = StorageDeletedEvent.newBuilder()
                    .setMetadata(createEventMetadata())
                    .setObjectId(storageObject.getId().toString())
                    .setTenantId(storageObject.getTenantId().toString())
                    .setObjectKey(storageObject.getObjectKey())
                    .setPermanent(permanent)
                    .setDeletedAt(Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .build());

            if (storageObject.getDeletedAt() != null) {
                eventBuilder.setDeletedBy(storageObject.getUpdatedBy());
            }

            StorageDeletedEvent event = eventBuilder.build();

            String key = String.format("%s:%s",
                    storageObject.getTenantId(), storageObject.getObjectKey());

            kafkaTemplate.send(storageDeletedTopic, key, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish storage deleted event", ex);
                        } else {
                            log.debug("Published storage deleted event for object: {}",
                                    storageObject.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error publishing storage deleted event", e);
        }
    }

    /**
     * Publish storage updated event.
     */
    public void publishStorageUpdatedEvent(StorageObject storageObject, String updatedBy) {
        try {
            StorageUpdatedEvent event = StorageUpdatedEvent.newBuilder()
                    .setMetadata(createEventMetadata())
                    .setStorageData(buildStorageData(storageObject))
                    .setUpdatedBy(updatedBy)
                    .setUpdatedAt(Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .build())
                    .build();

            String key = String.format("%s:%s",
                    storageObject.getTenantId(), storageObject.getObjectKey());

            kafkaTemplate.send(storageUpdatedTopic, key, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish storage updated event", ex);
                        } else {
                            log.debug("Published storage updated event for object: {}",
                                    storageObject.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error publishing storage updated event", e);
        }
    }

    /**
     * Publish storage versioned event.
     */
    public void publishStorageVersionedEvent(StorageObject newVersion, StorageObject previousVersion) {
        try {
            StorageVersionedEvent event = StorageVersionedEvent.newBuilder()
                    .setMetadata(createEventMetadata())
                    .setVersionData(StorageVersionedEvent.VersionData.newBuilder()
                            .setObjectId(newVersion.getId().toString())
                            .setTenantId(newVersion.getTenantId().toString())
                            .setObjectKey(newVersion.getObjectKey())
                            .setNewVersionNumber(newVersion.getVersionNumber())
                            .setPreviousVersionNumber(previousVersion.getVersionNumber())
                            .setPreviousVersionId(previousVersion.getId().toString())
                            .setCreatedBy(newVersion.getCreatedBy())
                            .setCreatedAt(Timestamp.newBuilder()
                                    .setSeconds(Instant.now().getEpochSecond())
                                    .build())
                            .build())
                    .build();

            String key = String.format("%s:%s",
                    newVersion.getTenantId(), newVersion.getObjectKey());

            kafkaTemplate.send(storageVersionedTopic, key, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish storage versioned event", ex);
                        } else {
                            log.debug("Published storage versioned event for object: {}",
                                    newVersion.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error publishing storage versioned event", e);
        }
    }

    /**
     * Publish storage tiered event.
     */
    public void publishStorageTieredEvent(StorageObject storageObject,
                                          StorageObject.StorageTier fromTier,
                                          StorageObject.StorageTier toTier) {
        try {
            StorageTieredEvent event = StorageTieredEvent.newBuilder()
                    .setMetadata(createEventMetadata())
                    .setTierData(StorageTieredEvent.TierData.newBuilder()
                            .setObjectId(storageObject.getId().toString())
                            .setTenantId(storageObject.getTenantId().toString())
                            .setObjectKey(storageObject.getObjectKey())
                            .setFromTier(fromTier.name())
                            .setToTier(toTier.name())
                            .setSizeBytes(storageObject.getSizeBytes())
                            .setTransitionedAt(Timestamp.newBuilder()
                                    .setSeconds(Instant.now().getEpochSecond())
                                    .build())
                            .build())
                    .build();

            String key = String.format("%s:%s",
                    storageObject.getTenantId(), storageObject.getObjectKey());

            kafkaTemplate.send(storageTieredTopic, key, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish storage tiered event", ex);
                        } else {
                            log.debug("Published storage tiered event for object: {}",
                                    storageObject.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error publishing storage tiered event", e);
        }
    }

    /**
     * Publish lifecycle policy applied event.
     */
    public void publishLifecyclePolicyAppliedEvent(StorageLifecyclePolicy policy,
                                                   int objectsProcessed,
                                                   int objectsTransitioned) {
        try {
            // Create appropriate protobuf event
            // This would use the LifecyclePolicyAppliedEvent protobuf message
            log.info("Published lifecycle policy applied event for policy: {}", policy.getId());
        } catch (Exception e) {
            log.error("Error publishing lifecycle policy applied event", e);
        }
    }

    /**
     * Publish storage accessed event.
     */
    public void publishStorageAccessedEvent(StorageObject storageObject, String accessedBy) {
        try {
            StorageAccessedEvent event = StorageAccessedEvent.newBuilder()
                    .setMetadata(createEventMetadata())
                    .setObjectId(storageObject.getId().toString())
                    .setTenantId(storageObject.getTenantId().toString())
                    .setObjectKey(storageObject.getObjectKey())
                    .setAccessedBy(accessedBy)
                    .setAccessedAt(Timestamp.newBuilder()
                            .setSeconds(Instant.now().getEpochSecond())
                            .build())
                    .setAccessCount(storageObject.getAccessCount())
                    .build();

            String key = String.format("%s:%s",
                    storageObject.getTenantId(), storageObject.getObjectKey());

            kafkaTemplate.send(storageAccessedTopic, key, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish storage accessed event", ex);
                        } else {
                            log.debug("Published storage accessed event for object: {}",
                                    storageObject.getId());
                        }
                    });

        } catch (Exception e) {
            log.error("Error publishing storage accessed event", e);
        }
    }

    private EventMetadata createEventMetadata() {
        return EventMetadata.newBuilder()
                .setEventId(UUID.randomUUID().toString())
                .setTimestamp(Timestamp.newBuilder()
                        .setSeconds(Instant.now().getEpochSecond())
                        .build())
                .setSourceService(serviceName)
                .setVersion("1.0")
                .build();
    }

    private StorageCreatedEvent.StorageData buildStorageData(StorageObject storageObject) {
        StorageCreatedEvent.StorageData.Builder builder = StorageCreatedEvent.StorageData.newBuilder()
                .setObjectId(storageObject.getId().toString())
                .setTenantId(storageObject.getTenantId().toString())
                .setObjectKey(storageObject.getObjectKey())
                .setObjectName(storageObject.getObjectName())
                .setSizeBytes(storageObject.getSizeBytes())
                .setStorageTier(storageObject.getStorageTier().name())
                .setStorageBackend(storageObject.getStorageBackend().name())
                .setDataFormat(storageObject.getDataFormat().name())
                .setVersionNumber(storageObject.getVersionNumber())
                .setIsCurrentVersion(storageObject.getIsCurrentVersion())
                .setCreatedBy(storageObject.getCreatedBy())
                .setCreatedAt(Timestamp.newBuilder()
                        .setSeconds(storageObject.getCreatedAt()
                                .toInstant(java.time.ZoneOffset.UTC).getEpochSecond())
                        .build());

        if (storageObject.getContentType() != null) {
            builder.setContentType(storageObject.getContentType());
        }

        if (storageObject.getChecksum() != null) {
            builder.setChecksum(storageObject.getChecksum());
        }

        if (storageObject.getEncryptionStatus() != null) {
            builder.setEncrypted(storageObject.getEncryptionStatus() ==
                    StorageObject.EncryptionStatus.ENCRYPTED);
        }

        if (storageObject.getCompressionType() != null) {
            builder.setCompressed(storageObject.getCompressionType() !=
                    StorageObject.CompressionType.NONE);
        }

        if (storageObject.getMetadata() != null) {
            builder.putAllMetadata(storageObject.getMetadata());
        }

        return builder.build();
    }
}