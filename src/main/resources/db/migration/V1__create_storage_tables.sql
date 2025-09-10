-- V1__create_storage_tables.sql
-- Create core storage tables for data-storage-service

-- Create storage_objects table
CREATE TABLE storage_objects (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 tenant_id UUID NOT NULL,
                                 object_key VARCHAR(1024) NOT NULL,
                                 object_name VARCHAR(255) NOT NULL,
                                 content_type VARCHAR(255),
                                 size_bytes BIGINT NOT NULL,
                                 original_size_bytes BIGINT,
                                 checksum VARCHAR(64),
                                 storage_tier VARCHAR(50) NOT NULL,
                                 storage_backend VARCHAR(50) NOT NULL,
                                 storage_location VARCHAR(2048) NOT NULL,
                                 encryption_status VARCHAR(50),
                                 encryption_algorithm VARCHAR(50),
                                 encryption_key_id VARCHAR(255),
                                 compression_type VARCHAR(50),
                                 compression_ratio DOUBLE PRECISION,
                                 data_format VARCHAR(50) NOT NULL,
                                 version_number INTEGER NOT NULL DEFAULT 1,
                                 is_current_version BOOLEAN NOT NULL DEFAULT TRUE,
                                 parent_version_id UUID,
                                 schema_version VARCHAR(50),
                                 retention_expires_at TIMESTAMP,
                                 legal_hold BOOLEAN DEFAULT FALSE,
                                 last_accessed_at TIMESTAMP,
                                 access_count BIGINT DEFAULT 0,
                                 created_by VARCHAR(255),
                                 created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                 updated_by VARCHAR(255),
                                 updated_at TIMESTAMP,
                                 deleted_at TIMESTAMP,
                                 is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
                                 optimistic_lock_version BIGINT DEFAULT 0,

                                 CONSTRAINT unique_tenant_object_key UNIQUE (tenant_id, object_key, version_number)
);

-- Create indexes for storage_objects
CREATE INDEX idx_storage_tenant_id ON storage_objects(tenant_id);
CREATE INDEX idx_storage_object_key ON storage_objects(object_key);
CREATE INDEX idx_storage_tier ON storage_objects(storage_tier);
CREATE INDEX idx_storage_created_at ON storage_objects(created_at);
CREATE UNIQUE INDEX idx_storage_tenant_key ON storage_objects(tenant_id, object_key)
    WHERE is_current_version = TRUE AND is_deleted = FALSE;

-- Create storage_object_metadata table
CREATE TABLE storage_object_metadata (
                                         storage_object_id UUID NOT NULL REFERENCES storage_objects(id) ON DELETE CASCADE,
                                         metadata_key VARCHAR(255) NOT NULL,
                                         metadata_value TEXT,
                                         PRIMARY KEY (storage_object_id, metadata_key)
);

-- Create storage_object_tags table
CREATE TABLE storage_object_tags (
                                     storage_object_id UUID NOT NULL REFERENCES storage_objects(id) ON DELETE CASCADE,
                                     tag_key VARCHAR(255) NOT NULL,
                                     tag_value VARCHAR(255),
                                     PRIMARY KEY (storage_object_id, tag_key)
);

-- Create storage_partitions table
CREATE TABLE storage_partitions (
                                    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    tenant_id UUID NOT NULL,
                                    partition_key VARCHAR(255) NOT NULL UNIQUE,
                                    shard_id INTEGER NOT NULL,
                                    partition_strategy VARCHAR(50) NOT NULL,
                                    storage_backend VARCHAR(50) NOT NULL,
                                    storage_location VARCHAR(2048) NOT NULL,
                                    size_bytes BIGINT,
                                    object_count BIGINT,
                                    is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                    last_rebalanced_at TIMESTAMP,
                                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for storage_partitions
CREATE INDEX idx_partition_tenant ON storage_partitions(tenant_id);
CREATE INDEX idx_partition_key ON storage_partitions(partition_key);
CREATE INDEX idx_partition_shard_id ON storage_partitions(shard_id);

-- Create storage_lifecycle_policies table
CREATE TABLE storage_lifecycle_policies (
                                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                            tenant_id UUID NOT NULL,
                                            policy_name VARCHAR(255) NOT NULL,
                                            description VARCHAR(1000),
                                            is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                            priority INTEGER,
                                            apply_to_pattern VARCHAR(500),
                                            created_by VARCHAR(255),
                                            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                            updated_at TIMESTAMP,

                                            CONSTRAINT unique_tenant_policy_name UNIQUE (tenant_id, policy_name)
);

-- Create indexes for storage_lifecycle_policies
CREATE INDEX idx_lifecycle_tenant ON storage_lifecycle_policies(tenant_id);
CREATE INDEX idx_lifecycle_policy_name ON storage_lifecycle_policies(policy_name);
CREATE INDEX idx_lifecycle_active ON storage_lifecycle_policies(is_active);

-- Create lifecycle_rules table
CREATE TABLE lifecycle_rules (
                                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                 policy_id UUID REFERENCES storage_lifecycle_policies(id) ON DELETE CASCADE,
                                 rule_type VARCHAR(50) NOT NULL,
                                 from_tier VARCHAR(50),
                                 to_tier VARCHAR(50),
                                 days_after_creation INTEGER,
                                 days_after_last_access INTEGER,
                                 days_after_modification INTEGER,
                                 enable_compression BOOLEAN,
                                 compression_type VARCHAR(50),
                                 enable_encryption BOOLEAN,
                                 delete_after_days INTEGER,
                                 rule_order INTEGER
);

-- Create lifecycle_policy_tags table
CREATE TABLE lifecycle_policy_tags (
                                       policy_id UUID NOT NULL REFERENCES storage_lifecycle_policies(id) ON DELETE CASCADE,
                                       tag VARCHAR(255) NOT NULL,
                                       PRIMARY KEY (policy_id, tag)
);

-- Create storage_access_logs table
CREATE TABLE storage_access_logs (
                                     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                     tenant_id UUID NOT NULL,
                                     object_id UUID NOT NULL,
                                     object_key VARCHAR(1024) NOT NULL,
                                     user_id UUID NOT NULL,
                                     user_email VARCHAR(255),
                                     operation VARCHAR(50) NOT NULL,
                                     ip_address VARCHAR(45),
                                     user_agent VARCHAR(500),
                                     bytes_transferred BIGINT,
                                     duration_ms BIGINT,
                                     success BOOLEAN NOT NULL,
                                     error_message VARCHAR(1000),
                                     request_id VARCHAR(100),
                                     accessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create indexes for storage_access_logs
CREATE INDEX idx_access_tenant ON storage_access_logs(tenant_id);
CREATE INDEX idx_access_object ON storage_access_logs(object_id);
CREATE INDEX idx_access_user ON storage_access_logs(user_id);
CREATE INDEX idx_access_time ON storage_access_logs(accessed_at);

-- Create tenant_storage_configs table
CREATE TABLE tenant_storage_configs (
                                        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                        tenant_id UUID NOT NULL UNIQUE,
                                        storage_quota_bytes BIGINT,
                                        used_storage_bytes BIGINT DEFAULT 0,
                                        object_count_limit BIGINT,
                                        current_object_count BIGINT DEFAULT 0,
                                        default_storage_tier VARCHAR(50),
                                        default_storage_backend VARCHAR(50),
                                        encryption_enabled BOOLEAN NOT NULL DEFAULT TRUE,
                                        compression_enabled BOOLEAN NOT NULL DEFAULT FALSE,
                                        versioning_enabled BOOLEAN NOT NULL DEFAULT TRUE,
                                        max_versions INTEGER DEFAULT 10,
                                        lifecycle_enabled BOOLEAN NOT NULL DEFAULT TRUE,
                                        is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        updated_at TIMESTAMP
);

-- Create index for tenant_storage_configs
CREATE UNIQUE INDEX idx_config_tenant ON tenant_storage_configs(tenant_id);

-- Create tenant_storage_settings table
CREATE TABLE tenant_storage_settings (
                                         config_id UUID NOT NULL REFERENCES tenant_storage_configs(id) ON DELETE CASCADE,
                                         setting_key VARCHAR(255) NOT NULL,
                                         setting_value TEXT,
                                         PRIMARY KEY (config_id, setting_key)
);