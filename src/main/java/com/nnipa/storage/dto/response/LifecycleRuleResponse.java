package com.nnipa.storage.dto.response;

import com.nnipa.storage.entity.LifecycleRule;
import com.nnipa.storage.entity.StorageObject;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifecycleRuleResponse {

    private UUID id;
    private LifecycleRule.RuleType ruleType;
    private StorageObject.StorageTier fromTier;
    private StorageObject.StorageTier toTier;
    private Integer daysAfterCreation;
    private Integer daysAfterLastAccess;
    private Integer daysAfterModification;
    private Boolean enableCompression;
    private StorageObject.CompressionType compressionType;
    private Boolean enableEncryption;
    private Integer deleteAfterDays;
    private Integer ruleOrder;

    public static LifecycleRuleResponse from(LifecycleRule entity) {
        return LifecycleRuleResponse.builder()
                .id(entity.getId())
                .ruleType(entity.getRuleType())
                .fromTier(entity.getFromTier())
                .toTier(entity.getToTier())
                .daysAfterCreation(entity.getDaysAfterCreation())
                .daysAfterLastAccess(entity.getDaysAfterLastAccess())
                .daysAfterModification(entity.getDaysAfterModification())
                .enableCompression(entity.getEnableCompression())
                .compressionType(entity.getCompressionType())
                .enableEncryption(entity.getEnableEncryption())
                .deleteAfterDays(entity.getDeleteAfterDays())
                .ruleOrder(entity.getRuleOrder())
                .build();
    }
}