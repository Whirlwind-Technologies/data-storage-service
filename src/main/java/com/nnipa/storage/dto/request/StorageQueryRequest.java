package com.nnipa.storage.dto.request;

import com.nnipa.storage.entity.StorageObject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageQueryRequest {

    private String objectKeyPrefix;

    private String objectKeyPattern;

    private StorageObject.StorageTier storageTier;

    private StorageObject.DataFormat dataFormat;

    private List<String> tags;

    private LocalDateTime createdAfter;

    private LocalDateTime createdBefore;

    private Long minSize;

    private Long maxSize;

    private Boolean includeDeleted;

    private Boolean includeVersions;

    @Min(0)
    private Integer page = 0;

    @Min(1)
    @Max(100)
    private Integer size = 20;

    private String sortBy = "createdAt";

    private String sortDirection = "DESC";
}