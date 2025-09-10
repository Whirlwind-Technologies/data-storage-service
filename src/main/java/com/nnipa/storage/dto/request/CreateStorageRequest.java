package com.nnipa.storage.dto.request;

import com.nnipa.storage.entity.StorageObject;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateStorageRequest {

    @NotBlank(message = "Object key is required")
    @Size(max = 1024, message = "Object key must not exceed 1024 characters")
    @Pattern(regexp = "^[a-zA-Z0-9/_.-]+$", message = "Object key contains invalid characters")
    private String objectKey;

    @NotBlank(message = "Object name is required")
    @Size(max = 255, message = "Object name must not exceed 255 characters")
    private String objectName;

    private String contentType;

    @NotNull(message = "Data format is required")
    private StorageObject.DataFormat dataFormat;

    private StorageObject.StorageTier storageTier;

    private StorageObject.StorageBackend preferredBackend;

    private Boolean enableEncryption;

    private Boolean enableCompression;

    private StorageObject.CompressionType compressionType;

    private Boolean enableVersioning;

    private Map<String, String> metadata;

    private Map<String, String> tags;

    private Integer retentionDays;

    private String schemaVersion;
}