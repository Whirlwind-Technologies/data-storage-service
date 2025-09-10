package com.nnipa.storage.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Defines lifecycle policies for automatic data management.
 */
@Entity
@Table(name = "storage_lifecycle_policies", indexes = {
        @Index(name = "idx_lifecycle_tenant", columnList = "tenant_id"),
        @Index(name = "idx_policy_name", columnList = "policy_name"),
        @Index(name = "idx_policy_active", columnList = "is_active")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StorageLifecyclePolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "policy_name", nullable = false, unique = true)
    private String policyName;

    @Column(name = "description", length = 1000)
    private String description;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "policy_id")
    @Builder.Default
    private List<LifecycleRule> rules = new ArrayList<>();

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "priority")
    private Integer priority;

    @Column(name = "apply_to_pattern", length = 500)
    private String applyToPattern;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "lifecycle_policy_tags",
            joinColumns = @JoinColumn(name = "policy_id"))
    @Column(name = "tag")
    private List<String> applyToTags = new ArrayList<>();

    @Column(name = "created_by", length = 255)
    private String createdBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}
