package com.nnipa.storage.dto.request;

import com.nnipa.storage.entity.StorageObject;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TierTransitionRequest {

    @NotNull(message = "Object ID is required")
    private UUID objectId;

    @NotNull(message = "Target tier is required")
    private StorageObject.StorageTier targetTier;

    private Boolean compress;

    private StorageObject.CompressionType compressionType;
}