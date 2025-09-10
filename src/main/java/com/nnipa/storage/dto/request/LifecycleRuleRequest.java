package com.nnipa.storage.dto.request;

import com.nnipa.storage.entity.LifecycleRule;
import com.nnipa.storage.entity.StorageObject;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifecycleRuleRequest {

    @NotNull(message = "Rule type is required")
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
}