package com.nnipa.storage.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateStorageRequest {

    private String objectName;

    private Map<String, String> metadata;

    private Map<String, String> tags;

    private Integer retentionDays;

    private Boolean legalHold;
}