-- V3__add_storage_indexes_and_constraints.sql
-- Add additional indexes and constraints for performance

-- Add composite indexes for common query patterns
CREATE INDEX idx_storage_tenant_tier_deleted
    ON storage_objects(tenant_id, storage_tier)
    WHERE is_deleted = FALSE;

CREATE INDEX idx_storage_tenant_format_deleted
    ON storage_objects(tenant_id, data_format)
    WHERE is_deleted = FALSE;

CREATE INDEX idx_storage_retention_expiry
    ON storage_objects(retention_expires_at)
    WHERE retention_expires_at IS NOT NULL AND is_deleted = FALSE;

CREATE INDEX idx_storage_last_accessed
    ON storage_objects(last_accessed_at, storage_tier)
    WHERE is_deleted = FALSE;

-- Add check constraints
ALTER TABLE storage_objects
    ADD CONSTRAINT check_size_positive CHECK (size_bytes > 0);

ALTER TABLE storage_objects
    ADD CONSTRAINT check_version_positive CHECK (version_number > 0);

ALTER TABLE storage_objects
    ADD CONSTRAINT check_compression_ratio CHECK (compression_ratio IS NULL OR (compression_ratio > 0 AND compression_ratio <= 1));

ALTER TABLE tenant_storage_configs
    ADD CONSTRAINT check_quota_positive CHECK (storage_quota_bytes IS NULL OR storage_quota_bytes > 0);

ALTER TABLE tenant_storage_configs
    ADD CONSTRAINT check_max_versions CHECK (max_versions IS NULL OR max_versions > 0);

-- Add foreign key constraints
ALTER TABLE storage_objects
    ADD CONSTRAINT fk_parent_version
        FOREIGN KEY (parent_version_id)
            REFERENCES storage_objects(id)
            ON DELETE SET NULL;

-- Create materialized view for storage statistics
CREATE MATERIALIZED VIEW mv_storage_statistics AS
SELECT
    tenant_id,
    COUNT(*) AS total_objects,
    SUM(size_bytes) AS total_size_bytes,
    SUM(original_size_bytes) AS total_original_size,
    AVG(compression_ratio) AS avg_compression_ratio,
    COUNT(DISTINCT storage_tier) AS tier_count,
    COUNT(DISTINCT data_format) AS format_count,
    MAX(created_at) AS last_upload_at,
    MAX(last_accessed_at) AS last_access_at
FROM storage_objects
WHERE is_deleted = FALSE
GROUP BY tenant_id;

-- Create index on materialized view
CREATE UNIQUE INDEX idx_mv_storage_stats_tenant ON mv_storage_statistics(tenant_id);

-- Create function to refresh statistics
CREATE OR REPLACE FUNCTION refresh_storage_statistics()
RETURNS void AS $$
BEGIN
    REFRESH MATERIALIZED VIEW CONCURRENTLY mv_storage_statistics;
END;
$$ LANGUAGE plpgsql;