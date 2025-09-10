package com.nnipa.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * NNIPA Data Storage Service Application
 *
 * This service provides:
 * - Multi-tenant data storage abstraction across multiple backends
 * - Data partitioning and sharding for scalability
 * - Automatic data encryption and compression
 * - Storage lifecycle management with tiering
 * - Dataset versioning and history tracking
 * - Multi-format support (CSV, JSON, Parquet, Avro, etc.)
 * - Unified API abstraction for all storage backends
 * - Minimal metadata management
 * - Security integration with authorization-service
 * - Access audit logging for compliance
 *
 * Key Features:
 * - Backend agnostic storage API
 * - Automatic data tiering (hot, warm, cold, archive)
 * - Transparent encryption at rest
 * - Efficient compression algorithms
 * - Version control for datasets
 * - Multi-tenant isolation
 * - Data sharding and partitioning
 * - Lifecycle policies and retention
 *
 * Integration Points:
 * - Tenant Management Service: Tenant lifecycle events
 * - Authorization Service: Access control and permissions
 * - Audit Service: Access logging and compliance
 * - Data Ingestion Service: Storage backend for ingested data
 * - Data Query Service: Storage retrieval for queries
 * - Data Catalog Service: Metadata synchronization
 */
@Slf4j
@SpringBootApplication(exclude = {
		RedisRepositoriesAutoConfiguration.class
})
@EnableKafka
@EnableCaching
@EnableAsync
@EnableScheduling
@EnableTransactionManagement
@ConfigurationPropertiesScan("com.nnipa.storage.config.properties")
public class DataStorageServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(DataStorageServiceApplication.class, args);

		log.info("===========================================");
		log.info("NNIPA Data Storage Service Started");
		log.info("===========================================");
		log.info("Multi-Backend Support: S3, Azure, GCS, MinIO, Filesystem");
		log.info("Data Formats: CSV, JSON, Parquet, Avro, ORC");
		log.info("Storage Tiers: Hot, Warm, Cold, Archive");
		log.info("Features: Versioning, Encryption, Compression, Lifecycle");
		log.info("===========================================");
	}
}