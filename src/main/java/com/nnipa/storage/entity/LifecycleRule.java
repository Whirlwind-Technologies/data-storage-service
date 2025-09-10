package com.nnipa.storage.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Individual rule within a lifecycle policy.
 */
@Entity
@Table(name = "lifecycle_rules")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifecycleRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_type", nullable = false)
    private RuleType ruleType;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_tier")
    private StorageObject.StorageTier fromTier;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_tier")
    private StorageObject.StorageTier toTier;

    @Column(name = "days_after_creation")
    private Integer daysAfterCreation;

    @Column(name = "days_after_last_access")
    private Integer daysAfterLastAccess;

    @Column(name = "days_after_modification")
    private Integer daysAfterModification;

    @Column(name = "enable_compression")
    private Boolean enableCompression;

    @Enumerated(EnumType.STRING)
    @Column(name = "compression_type")
    private StorageObject.CompressionType compressionType;

    @Column(name = "enable_encryption")
    private Boolean enableEncryption;

    @Column(name = "delete_after_days")
    private Integer deleteAfterDays;

    @Column(name = "rule_order")
    private Integer ruleOrder;

    public enum RuleType {
        TRANSITION, EXPIRATION, COMPRESSION, ENCRYPTION, ARCHIVE
    }
}