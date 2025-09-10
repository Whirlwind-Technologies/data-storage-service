package com.nnipa.storage.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Storage service configuration properties.
 */
@Data
@Component
@ConfigurationProperties(prefix = "storage")
public class StorageProperties {

    private String defaultBackend = "s3";
    private BackendsConfig backends = new BackendsConfig();
    private TiersConfig tiers = new TiersConfig();
    private LifecycleConfig lifecycle = new LifecycleConfig();
    private VersioningConfig versioning = new VersioningConfig();
    private EncryptionConfig encryption = new EncryptionConfig();
    private CompressionConfig compression = new CompressionConfig();
    private FormatsConfig formats = new FormatsConfig();
    private MultiTenancyConfig multiTenancy = new MultiTenancyConfig();

    @Data
    public static class BackendsConfig {
        private S3Config s3 = new S3Config();
        private AzureConfig azure = new AzureConfig();
        private GcsConfig gcs = new GcsConfig();
        private MinioConfig minio = new MinioConfig();
        private FilesystemConfig filesystem = new FilesystemConfig();
    }

    @Data
    public static class S3Config {
        private boolean enabled = true;
        private String endpoint = "https://s3.amazonaws.com";
        private String region = "us-east-1";
        private String accessKey;
        private String secretKey;
        private String bucketPrefix = "nnipa-storage";
        private boolean pathStyleAccess = false;
        private long multipartThreshold = 10485760L; // 10MB
        private long multipartMinPartSize = 5242880L; // 5MB
    }

    @Data
    public static class AzureConfig {
        private boolean enabled = false;
        private String connectionString;
        private String containerPrefix = "nnipa-storage";
        private String defaultTier = "HOT";
    }

    @Data
    public static class GcsConfig {
        private boolean enabled = false;
        private String projectId;
        private String credentialsPath;
        private String bucketPrefix = "nnipa-storage";
    }

    @Data
    public static class MinioConfig {
        private boolean enabled = false;
        private String endpoint = "http://localhost:9000";
        private String accessKey = "minioadmin";
        private String secretKey = "minioadmin";
        private String bucketPrefix = "nnipa-storage";
    }

    @Data
    public static class FilesystemConfig {
        private boolean enabled = true;
        private String basePath = "/var/nnipa/storage";
        private long maxFileSize = 10737418240L; // 10GB
    }

    @Data
    public static class TiersConfig {
        private Map<String, TierConfig> configurations;
    }

    @Data
    public static class TierConfig {
        private String[] backends;
        private int retentionDays;
        private String compression;
    }

    @Data
    public static class LifecycleConfig {
        private boolean enabled = true;
        private long scanInterval = 3600000L; // 1 hour
        private int batchSize = 100;
        private Map<String, Integer> transitionRules;
    }

    @Data
    public static class VersioningConfig {
        private boolean enabled = true;
        private int maxVersions = 10;
        private int retentionDays = 30;
        private boolean autoCleanup = true;
    }

    @Data
    public static class EncryptionConfig {
        private boolean enabled = true;
        private String algorithm = "AES256";
        private int keyRotationDays = 90;
        private String masterKeyProvider = "vault";
    }

    @Data
    public static class CompressionConfig {
        private boolean enabled = true;
        private long minSize = 1048576L; // 1MB
        private Map<String, CompressionAlgorithmConfig> algorithms;
    }

    @Data
    public static class CompressionAlgorithmConfig {
        private int level;
        private boolean enabled;
    }

    @Data
    public static class FormatsConfig {
        private String[] supported = {"CSV", "JSON", "PARQUET", "AVRO", "ORC", "EXCEL", "XML", "BINARY"};
        private String defaultFormat = "PARQUET";
        private CsvConfig csv = new CsvConfig();
        private ParquetConfig parquet = new ParquetConfig();
        private AvroConfig avro = new AvroConfig();
    }

    @Data
    public static class CsvConfig {
        private String delimiter = ",";
        private String quoteChar = "\"";
        private String escapeChar = "\\";
        private boolean header = true;
    }

    @Data
    public static class ParquetConfig {
        private String compression = "SNAPPY";
        private int pageSize = 1048576;
        private int rowGroupSize = 134217728;
        private boolean enableDictionary = true;
    }

    @Data
    public static class AvroConfig {
        private String compression = "SNAPPY";
        private int syncInterval = 16384;
    }

    @Data
    public static class MultiTenancyConfig {
        private String isolationLevel = "LOGICAL";
        private String partitionStrategy = "HASH";
        private ShardingConfig sharding = new ShardingConfig();
    }

    @Data
    public static class ShardingConfig {
        private boolean enabled = true;
        private int shardCount = 16;
        private long rebalanceInterval = 86400000L; // 24 hours
    }
}