-- V2__add_storage_functions.sql
-- Add utility functions for storage management

-- Function to calculate tenant storage usage
CREATE OR REPLACE FUNCTION calculate_tenant_storage_usage(p_tenant_id UUID)
RETURNS TABLE (
    total_size_bytes BIGINT,
    object_count BIGINT,
    tier_distribution JSONB,
    format_distribution JSONB
) AS $$
BEGIN
RETURN QUERY
SELECT
    COALESCE(SUM(size_bytes), 0) AS total_size_bytes,
    COUNT(*) AS object_count,
    jsonb_object_agg(storage_tier, tier_size) AS tier_distribution,
    jsonb_object_agg(data_format, format_size) AS format_distribution
FROM (
         SELECT
             storage_tier,
             data_format,
             SUM(size_bytes) AS tier_size,
             SUM(size_bytes) AS format_size
         FROM storage_objects
         WHERE tenant_id = p_tenant_id
           AND is_deleted = FALSE
         GROUP BY storage_tier, data_format
     ) AS stats;
END;
$$ LANGUAGE plpgsql;

-- Function to enforce storage quotas
CREATE OR REPLACE FUNCTION enforce_storage_quota()
RETURNS TRIGGER AS $$
DECLARE
v_config tenant_storage_configs;
    v_new_usage BIGINT;
BEGIN
    -- Get tenant configuration
SELECT * INTO v_config
FROM tenant_storage_configs
WHERE tenant_id = NEW.tenant_id;

IF v_config.storage_quota_bytes IS NOT NULL THEN
        -- Calculate new usage
        v_new_usage := v_config.used_storage_bytes + NEW.size_bytes;

        -- Check if quota would be exceeded
        IF v_new_usage > v_config.storage_quota_bytes THEN
            RAISE EXCEPTION 'Storage quota exceeded. Available: % bytes, Required: % bytes',
                (v_config.storage_quota_bytes - v_config.used_storage_bytes),
                NEW.size_bytes;
END IF;
END IF;

    IF v_config.object_count_limit IS NOT NULL THEN
        IF v_config.current_object_count >= v_config.object_count_limit THEN
            RAISE EXCEPTION 'Object count limit exceeded. Limit: %',
                v_config.object_count_limit;
END IF;
END IF;

RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Create trigger for quota enforcement
CREATE TRIGGER enforce_storage_quota_trigger
    BEFORE INSERT ON storage_objects
    FOR EACH ROW
    EXECUTE FUNCTION enforce_storage_quota();

-- Function to update tenant usage statistics
CREATE OR REPLACE FUNCTION update_tenant_usage_stats()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
UPDATE tenant_storage_configs
SET used_storage_bytes = used_storage_bytes + NEW.size_bytes,
    current_object_count = current_object_count + 1,
    updated_at = CURRENT_TIMESTAMP
WHERE tenant_id = NEW.tenant_id;
RETURN NEW;
ELSIF TG_OP = 'DELETE' THEN
UPDATE tenant_storage_configs
SET used_storage_bytes = used_storage_bytes - OLD.size_bytes,
    current_object_count = current_object_count - 1,
    updated_at = CURRENT_TIMESTAMP
WHERE tenant_id = OLD.tenant_id;
RETURN OLD;
ELSIF TG_OP = 'UPDATE' THEN
        IF OLD.size_bytes != NEW.size_bytes THEN
UPDATE tenant_storage_configs
SET used_storage_bytes = used_storage_bytes - OLD.size_bytes + NEW.size_bytes,
    updated_at = CURRENT_TIMESTAMP
WHERE tenant_id = NEW.tenant_id;
END IF;
RETURN NEW;
END IF;

RETURN NULL;
END;
$$ LANGUAGE plpgsql;

-- Create trigger for usage statistics
CREATE TRIGGER update_tenant_usage_trigger
    AFTER INSERT OR UPDATE OR DELETE ON storage_objects
    FOR EACH ROW
    EXECUTE FUNCTION update_tenant_usage_stats();