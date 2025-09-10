package com.nnipa.storage.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLifecyclePolicyRequest {

    @NotBlank(message = "Policy name is required")
    @Size(max = 255, message = "Policy name must not exceed 255 characters")
    private String policyName;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;

    private List<LifecycleRuleRequest> rules;

    private String applyToPattern;

    private List<String> applyToTags;

    private Integer priority;

    private Boolean isActive;
}