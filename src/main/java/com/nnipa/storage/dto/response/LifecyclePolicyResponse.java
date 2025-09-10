package com.nnipa.storage.dto.response;

import com.nnipa.storage.entity.StorageLifecyclePolicy;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LifecyclePolicyResponse {

    private UUID id;
    private UUID tenantId;
    private String policyName;
    private String description;
    private List<LifecycleRuleResponse> rules;
    private Boolean isActive;
    private Integer priority;
    private String applyToPattern;
    private List<String> applyToTags;
    private String createdBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static LifecyclePolicyResponse from(StorageLifecyclePolicy entity) {
        return LifecyclePolicyResponse.builder()
                .id(entity.getId())
                .tenantId(entity.getTenantId())
                .policyName(entity.getPolicyName())
                .description(entity.getDescription())
                .rules(entity.getRules().stream()
                        .map(LifecycleRuleResponse::from)
                        .collect(Collectors.toList()))
                .isActive(entity.getIsActive())
                .priority(entity.getPriority())
                .applyToPattern(entity.getApplyToPattern())
                .applyToTags(entity.getApplyToTags())
                .createdBy(entity.getCreatedBy())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}