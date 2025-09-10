package com.nnipa.storage.config;

import com.nnipa.storage.config.properties.StorageProperties;
import io.minio.MinioClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/**
 * Configuration for storage backend clients.
 */
@Configuration
public class StorageBackendConfig {

    @Bean
    @ConditionalOnProperty(name = "storage.backends.s3.enabled", havingValue = "true")
    public S3Client s3Client(StorageProperties properties) {
        StorageProperties.S3Config s3Config = properties.getBackends().getS3();

        S3Configuration.Builder configBuilder = S3Configuration.builder()
                .pathStyleAccessEnabled(s3Config.isPathStyleAccess());

        return S3Client.builder()
                .region(Region.of(s3Config.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3Config.getAccessKey(), s3Config.getSecretKey())
                ))
                .serviceConfiguration(configBuilder.build())
                .endpointOverride(URI.create(s3Config.getEndpoint()))
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "storage.backends.s3.enabled", havingValue = "true")
    public S3Presigner s3Presigner(StorageProperties properties) {
        StorageProperties.S3Config s3Config = properties.getBackends().getS3();

        return S3Presigner.builder()
                .region(Region.of(s3Config.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3Config.getAccessKey(), s3Config.getSecretKey())
                ))
                .endpointOverride(URI.create(s3Config.getEndpoint()))
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "storage.backends.minio.enabled", havingValue = "true")
    public MinioClient minioClient(StorageProperties properties) {
        StorageProperties.MinioConfig minioConfig = properties.getBackends().getMinio();

        return MinioClient.builder()
                .endpoint(minioConfig.getEndpoint())
                .credentials(minioConfig.getAccessKey(), minioConfig.getSecretKey())
                .build();
    }
}