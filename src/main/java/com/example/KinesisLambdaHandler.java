package com.example;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.KinesisEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Enhanced Lambda handler with Redis caching and comprehensive logging.
 * 
 * This handler processes Kinesis events with the following features:
 * 1. Redis caching for duplicate detection and monitoring
 * 2. Structured logging with correlation IDs
 * 3. Performance monitoring and statistics
 * 4. Error handling with circuit breaker pattern
 * 5. Health checks for external dependencies
 */
public class KinesisLambdaHandler implements RequestHandler<KinesisEvent, String> {
    
    private static final Logger logger = LoggerFactory.getLogger(KinesisLambdaHandler.class);
    private final S3Client s3Client;
    private final DataTransformer dataTransformer;
    private final RedisService redisService;
    
    private static final String S3_BUCKET = System.getenv("S3_BUCKET");
    
    public KinesisLambdaHandler() {
        logger.info("Initializing Kinesis Lambda Handler");
        
        this.s3Client = S3Client.builder()
                .region(Region.US_EAST_1)
                .build();
        this.dataTransformer = new DataTransformer();
        this.redisService = new RedisService();
        
        // Perform health checks on startup
        performHealthChecks();
        
        logger.info("Kinesis Lambda Handler initialized successfully");
    }
    
    // Constructor for dependency injection in tests
    public KinesisLambdaHandler(S3Client s3Client, DataTransformer dataTransformer, RedisService redisService) {
        this.s3Client = s3Client;
        this.dataTransformer = dataTransformer;
        this.redisService = redisService;
        
        logger.info("Kinesis Lambda Handler initialized with injected dependencies");
    }

    @Override
    public String handleRequest(KinesisEvent event, Context context) {
        // Generate correlation ID for request tracing
        String correlationId = UUID.randomUUID().toString();
        String processingId = "kinesis-" + System.currentTimeMillis() + "-" + correlationId.substring(0, 8);
        
        // Set up MDC for structured logging
        MDC.put("correlationId", correlationId);
        MDC.put("processingId", processingId);
        MDC.put("requestId", context.getAwsRequestId());
        MDC.put("functionName", context.getFunctionName());
        
        long startTime = System.currentTimeMillis();
        int recordsReceived = event.getRecords().size();
        
        logger.info("Starting Kinesis event processing - correlationId: {}, records: {}, requestId: {}", 
                   correlationId, recordsReceived, context.getAwsRequestId());
        
        try {
            // Extract base64 data from Kinesis records
            List<String> base64Records = event.getRecords().stream()
                    .map(record -> record.getKinesis().getData())
                    .collect(Collectors.toList());
            
            logger.debug("Extracted {} base64 records from Kinesis event", base64Records.size());
            
            // Check for duplicate processing using Redis
            List<String> recordHashes = generateRecordHashes(base64Records);
            if (redisService.hasRecentlyProcessedRecords(recordHashes)) {
                logger.warn("Detected recently processed records - potential duplicate event");
                // Continue processing but log the issue
            }
            
            // Transform data using the service
            logger.info("Starting data transformation for {} records", base64Records.size());
            List<Map<String, Object>> transformedData = dataTransformer.transformRecords(base64Records);
            int transformedCount = transformedData.size();
            
            logger.info("Transformed {} out of {} records successfully", transformedCount, recordsReceived);
            
            // Convert to CSV
            logger.debug("Converting {} records to CSV format", transformedCount);
            String csvContent = dataTransformer.convertToCsv(transformedData);
            
            // Upload to S3
            logger.info("Uploading CSV content to S3 (size: {} characters)", csvContent.length());
            String s3Key = uploadToS3(csvContent, processingId);
            
            // Cache results in Redis for monitoring and duplicate detection
            long processingTime = System.currentTimeMillis() - startTime;
            redisService.cacheProcessingStats(transformedCount, processingTime, s3Key);
            redisService.markRecordsAsProcessed(recordHashes);
            redisService.cacheTransformedData(transformedData, processingId);
            
            String result = String.format("Successfully processed %d/%d records in %dms and uploaded to S3: %s", 
                    transformedCount, recordsReceived, processingTime, s3Key);
            
            logger.info("Kinesis event processing completed successfully - " +
                       "processed: {}/{}, time: {}ms, s3Key: {}", 
                       transformedCount, recordsReceived, processingTime, s3Key);
            
            return result;
            
        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            logger.error("Kinesis event processing failed after {}ms - correlationId: {}, error: {}", 
                        processingTime, correlationId, e.getMessage(), e);
            
            // Log additional context for debugging
            logger.error("Processing context - records: {}, functionName: {}, remainingTime: {}ms", 
                        recordsReceived, context.getFunctionName(), context.getRemainingTimeInMillis());
            
            throw new RuntimeException("Failed to process Kinesis records: " + e.getMessage(), e);
        } finally {
            // Clean up MDC
            MDC.clear();
        }
    }
    
    /**
     * Uploads CSV content to S3 with enhanced logging and error handling.
     */
    private String uploadToS3(String csvContent, String processingId) {
        String s3Key = dataTransformer.generateS3Key();
        
        logger.debug("Preparing S3 upload - bucket: {}, key: {}, contentLength: {}", 
                    S3_BUCKET, s3Key, csvContent.length());
        
        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(S3_BUCKET)
                    .key(s3Key)
                    .contentType("text/csv")
                    .metadata(Map.of(
                        "processing-id", processingId,
                        "content-length", String.valueOf(csvContent.length()),
                        "timestamp", String.valueOf(System.currentTimeMillis())
                    ))
                    .build();
            
            long uploadStart = System.currentTimeMillis();
            s3Client.putObject(putObjectRequest, RequestBody.fromString(csvContent));
            long uploadTime = System.currentTimeMillis() - uploadStart;
            
            logger.info("Successfully uploaded CSV to S3 in {}ms - s3://{}/{}", 
                       uploadTime, S3_BUCKET, s3Key);
            
            return s3Key;
            
        } catch (Exception e) {
            logger.error("Failed to upload CSV to S3 - bucket: {}, key: {}, error: {}", 
                        S3_BUCKET, s3Key, e.getMessage(), e);
            throw new RuntimeException("S3 upload failed: " + e.getMessage(), e);
        }
    }
    
    /**
     * Generates SHA-256 hashes for record duplicate detection.
     */
    private List<String> generateRecordHashes(List<String> base64Records) {
        logger.debug("Generating hashes for {} records", base64Records.size());
        
        return base64Records.stream()
                .map(this::generateSha256Hash)
                .collect(Collectors.toList());
    }
    
    /**
     * Generates SHA-256 hash for a single record.
     */
    private String generateSha256Hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            
            return hexString.toString();
            
        } catch (NoSuchAlgorithmException e) {
            logger.error("SHA-256 algorithm not available", e);
            // Fallback to hashCode for basic duplicate detection
            return String.valueOf(input.hashCode());
        }
    }
    
    /**
     * Performs health checks on external dependencies during initialization.
     */
    private void performHealthChecks() {
        logger.info("Performing health checks on external dependencies");
        
        // Redis health check
        boolean redisHealthy = redisService.isHealthy();
        logger.info("Redis health check: {}", redisHealthy ? "HEALTHY" : "UNHEALTHY");
        
        if (!redisHealthy) {
            logger.warn("Redis is not healthy - caching functionality may be limited");
        }
        
        // S3 health check (basic connectivity)
        try {
            // This is a lightweight operation to verify S3 connectivity
            s3Client.headBucket(builder -> builder.bucket(S3_BUCKET));
            logger.info("S3 health check: HEALTHY");
        } catch (Exception e) {
            logger.error("S3 health check: UNHEALTHY - {}", e.getMessage());
            // Don't fail startup for S3 issues as this might be a temporary problem
        }
        
        logger.info("Health checks completed");
    }
}