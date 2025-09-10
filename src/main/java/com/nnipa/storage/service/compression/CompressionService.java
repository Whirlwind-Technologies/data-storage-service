package com.nnipa.storage.service.compression;

import com.github.luben.zstd.Zstd;
import com.github.luben.zstd.ZstdInputStream;
import com.nnipa.storage.entity.StorageObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.xerial.snappy.Snappy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Service for data compression and decompression.
 */
@Slf4j
@Service
public class CompressionService {

    // Maximum decompressed size for safety (adjust based on your needs)
    private static final int MAX_DECOMPRESSED_SIZE = 100 * 1024 * 1024; // 100MB

    /**
     * Compress data using the specified algorithm.
     */
    public byte[] compress(byte[] data, StorageObject.CompressionType type) {
        if (type == null || type == StorageObject.CompressionType.NONE) {
            return data;
        }

        try {
            return switch (type) {
                case GZIP -> compressGzip(data);
                case ZSTD -> compressZstd(data);
                case SNAPPY -> compressSnappy(data);
                case LZ4 -> compressLz4(data);
                default -> data;
            };
        } catch (Exception e) {
            log.error("Compression failed for type: {}", type, e);
            throw new RuntimeException("Compression failed", e);
        }
    }

    /**
     * Decompress data using the specified algorithm.
     */
    public byte[] decompress(byte[] data, StorageObject.CompressionType type) {
        if (type == null || type == StorageObject.CompressionType.NONE) {
            return data;
        }

        try {
            return switch (type) {
                case GZIP -> decompressGzip(data);
                case ZSTD -> decompressZstd(data);
                case SNAPPY -> decompressSnappy(data);
                case LZ4 -> decompressLz4(data);
                default -> data;
            };
        } catch (Exception e) {
            log.error("Decompression failed for type: {}", type, e);
            throw new RuntimeException("Decompression failed", e);
        }
    }

    private byte[] compressGzip(byte[] data) throws IOException {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             GZIPOutputStream gzipOut = new GZIPOutputStream(baos)) {
            gzipOut.write(data);
            gzipOut.finish();
            return baos.toByteArray();
        }
    }

    private byte[] decompressGzip(byte[] data) throws IOException {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(data);
             GZIPInputStream gzipIn = new GZIPInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[8192];
            int len;
            while ((len = gzipIn.read(buffer)) > 0) {
                baos.write(buffer, 0, len);
            }
            return baos.toByteArray();
        }
    }

    private byte[] compressZstd(byte[] data) {
        return Zstd.compress(data);
    }

    private byte[] decompressZstd(byte[] data) {
        // Use streaming decompression to avoid deprecated decompressedSize() method
        try (ByteArrayInputStream bais = new ByteArrayInputStream(data);
             ZstdInputStream zstdIn = new ZstdInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[8192];
            int bytesRead;
            int totalBytes = 0;

            while ((bytesRead = zstdIn.read(buffer)) != -1) {
                totalBytes += bytesRead;
                // Safety check to prevent excessive memory usage
                if (totalBytes > MAX_DECOMPRESSED_SIZE) {
                    throw new RuntimeException("Decompressed data exceeds maximum allowed size: " + MAX_DECOMPRESSED_SIZE);
                }
                baos.write(buffer, 0, bytesRead);
            }
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to decompress Zstd data", e);
        }
    }

    private byte[] compressSnappy(byte[] data) throws IOException {
        return Snappy.compress(data);
    }

    private byte[] decompressSnappy(byte[] data) throws IOException {
        return Snappy.uncompress(data);
    }

    private byte[] compressLz4(byte[] data) {
        // LZ4 implementation would go here
        // For now, fallback to Snappy
        try {
            return compressSnappy(data);
        } catch (IOException e) {
            log.warn("LZ4 compression failed, returning original data", e);
            return data;
        }
    }

    private byte[] decompressLz4(byte[] data) {
        // LZ4 implementation would go here
        // For now, fallback to Snappy
        try {
            return decompressSnappy(data);
        } catch (IOException e) {
            log.warn("LZ4 decompression failed, returning original data", e);
            return data;
        }
    }
}