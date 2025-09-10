package com.nnipa.storage.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Audit log for storage access operations.
 */
@Entity
@Table(name = "storage_access_logs", indexes = {
        @Index(name = "idx_access_tenant", columnList = "tenant_id"),
        @Index(name = "idx_access_object", columnList = "object_id"),
        @Index(name = "idx_access_user", columnList = "user_id"),
        @Index(name = "idx_access_time", columnList = "accessed_at")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageAccessLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "object_id", nullable = false)
    private UUID objectId;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "user_email", length = 255)
    private String userEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation", nullable = false)
    private Operation operation;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "bytes_transferred")
    private Long bytesTransferred;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "success", nullable = false)
    private Boolean success;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "request_id", length = 100)
    private String requestId;

    @CreationTimestamp
    @Column(name = "accessed_at", nullable = false, updatable = false)
    private LocalDateTime accessedAt;

    public enum Operation {
        CREATE, READ, UPDATE, DELETE, LIST, DOWNLOAD, UPLOAD,
        VERSION, ENCRYPT, DECRYPT, COMPRESS, DECOMPRESS,
        TIER_TRANSITION, METADATA_UPDATE
    }
}