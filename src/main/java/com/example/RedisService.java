package com.example;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPoolConfig;
import redis.clients.jedis.exceptions.JedisConnectionException;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service class for Redis/ElastiCache operations.
 * 
 * This service provides caching functionality for the Lambda function:
 * 1. Cache processed record counts for monitoring
 * 2. Cache transformation results for duplicate detection
 * 3. Store processing statistics
 * 4. Implement circuit breaker pattern for resilience
 * 
 * Redis/ElastiCache Benefits:
 * - High-performance in-memory caching
 * - Reduces processing time for duplicate data
 * - Provides centralized state storage across Lambda invocations
 * - Enables monitoring and analytics
 */
public class RedisService {
    
    private static final Logger logger = LoggerFactory.getLogger(RedisService.class);
    
    private final JedisPool jedisPool;
    private final ObjectMapper objectMapper;
    
    // Cache keys and TTL configurations
    private static final String PROCESSING_STATS_KEY = "kinesis:processing:stats";
    private static final String PROCESSED_RECORDS_KEY_PREFIX = "kinesis:processed:";
    private static final String DAILY_COUNT_KEY_PREFIX = "kinesis:daily:count:";
    private static final int DEFAULT_TTL_SECONDS = 3600; // 1 hour
    private static final int DAILY_STATS_TTL_SECONDS = 86400; // 24 hours
    
    /**
     * Constructor for production use.
     * Reads Redis configuration from environment variables.
     */
    public RedisService() {
        this.objectMapper = new ObjectMapper();
        this.jedisPool = createJedisPool();
        
        logger.info("Redis service initialized successfully");
    }
    
    /**
     * Constructor for dependency injection (mainly for testing).
     */
    public RedisService(JedisPool jedisPool, ObjectMapper objectMapper) {
        this.jedisPool = jedisPool;
        this.objectMapper = objectMapper;
        
        logger.info("Redis service initialized with injected dependencies");
    }
    
    /**
     * Creates and configures Jedis connection pool.
     * 
     * @return Configured JedisPool
     */
    private JedisPool createJedisPool() {
        String redisHost = System.getenv("REDIS_HOST");
        String redisPortStr = System.getenv("REDIS_PORT");
        String redisPassword = System.getenv("REDIS_PASSWORD");
        
        // Default values for development/testing
        if (redisHost == null) redisHost = "localhost";
        int redisPort = redisPortStr != null ? Integer.parseInt(redisPortStr) : 6379;
        
        JedisPoolConfig poolConfig = new JedisPoolConfig();
        poolConfig.setMaxTotal(20);
        poolConfig.setMaxIdle(10);
        poolConfig.setMinIdle(2);
        poolConfig.setTestOnBorrow(true);
        poolConfig.setTestOnReturn(true);
        poolConfig.setTestWhileIdle(true);
        poolConfig.setMinEvictableIdleTime(Duration.ofSeconds(60));
        poolConfig.setTimeBetweenEvictionRuns(Duration.ofSeconds(30));
        
        logger.info("Creating Redis connection pool for host: {}, port: {}", redisHost, redisPort);
        
        if (redisPassword != null && !redisPassword.isEmpty()) {
            return new JedisPool(poolConfig, redisHost, redisPort, 2000, redisPassword);
        } else {
            return new JedisPool(poolConfig, redisHost, redisPort, 2000);
        }
    }
    
    /**
     * Caches processing statistics for monitoring and analytics.
     * 
     * @param recordsProcessed Number of records processed
     * @param processingTimeMs Processing time in milliseconds
     * @param s3Key The S3 key where data was stored
     */
    public void cacheProcessingStats(int recordsProcessed, long processingTimeMs, String s3Key) {
        logger.debug("Caching processing stats: records={}, timeMs={}, s3Key={}", 
                     recordsProcessed, processingTimeMs, s3Key);
        
        try (Jedis jedis = jedisPool.getResource()) {
            Map<String, Object> stats = Map.of(
                "records_processed", recordsProcessed,
                "processing_time_ms", processingTimeMs,
                "s3_key", s3Key,
                "timestamp", System.currentTimeMillis()
            );
            
            String statsJson = objectMapper.writeValueAsString(stats);
            String key = PROCESSING_STATS_KEY + ":" + System.currentTimeMillis();
            
            jedis.setex(key, DEFAULT_TTL_SECONDS, statsJson);
            
            // Update daily counter
            String dailyKey = DAILY_COUNT_KEY_PREFIX + getCurrentDate();
            jedis.incrBy(dailyKey, recordsProcessed);
            jedis.expire(dailyKey, DAILY_STATS_TTL_SECONDS);
            
            logger.info("Successfully cached processing stats for {} records", recordsProcessed);
            
        } catch (JedisConnectionException e) {
            logger.warn("Redis connection failed while caching processing stats: {}", e.getMessage());
            // Don't throw exception - Redis failures shouldn't break the main process
        } catch (JsonProcessingException e) {
            logger.error("Failed to serialize processing stats to JSON", e);
        } catch (Exception e) {
            logger.error("Unexpected error caching processing stats", e);
        }
    }
    
    /**
     * Checks if a set of records has been processed recently (duplicate detection).
     * 
     * @param recordHashes List of record hashes to check
     * @return true if any records were processed recently
     */
    public boolean hasRecentlyProcessedRecords(List<String> recordHashes) {
        if (recordHashes == null || recordHashes.isEmpty()) {
            return false;
        }
        
        logger.debug("Checking for recently processed records: {} hashes", recordHashes.size());
        
        try (Jedis jedis = jedisPool.getResource()) {
            for (String hash : recordHashes) {
                String key = PROCESSED_RECORDS_KEY_PREFIX + hash;
                if (jedis.exists(key)) {
                    logger.info("Found recently processed record with hash: {}", hash);
                    return true;
                }
            }
            
            logger.debug("No recently processed records found");
            return false;
            
        } catch (JedisConnectionException e) {
            logger.warn("Redis connection failed while checking processed records: {}", e.getMessage());
            // Return false to allow processing - better to process duplicates than to fail
            return false;
        } catch (Exception e) {
            logger.error("Unexpected error checking processed records", e);
            return false;
        }
    }
    
    /**
     * Marks records as processed to prevent duplicate processing.
     * 
     * @param recordHashes List of record hashes to mark as processed
     */
    public void markRecordsAsProcessed(List<String> recordHashes) {
        if (recordHashes == null || recordHashes.isEmpty()) {
            return;
        }
        
        logger.debug("Marking {} records as processed", recordHashes.size());
        
        try (Jedis jedis = jedisPool.getResource()) {
            for (String hash : recordHashes) {
                String key = PROCESSED_RECORDS_KEY_PREFIX + hash;
                jedis.setex(key, DEFAULT_TTL_SECONDS, "processed");
            }
            
            logger.info("Successfully marked {} records as processed", recordHashes.size());
            
        } catch (JedisConnectionException e) {
            logger.warn("Redis connection failed while marking records as processed: {}", e.getMessage());
            // Don't throw - this is a best-effort operation
        } catch (Exception e) {
            logger.error("Unexpected error marking records as processed", e);
        }
    }
    
    /**
     * Retrieves daily processing count for monitoring.
     * 
     * @param date Date in YYYY-MM-DD format
     * @return Number of records processed on the given date
     */
    public long getDailyProcessingCount(String date) {
        logger.debug("Retrieving daily processing count for date: {}", date);
        
        try (Jedis jedis = jedisPool.getResource()) {
            String key = DAILY_COUNT_KEY_PREFIX + date;
            String count = jedis.get(key);
            
            long result = count != null ? Long.parseLong(count) : 0L;
            logger.debug("Daily processing count for {}: {}", date, result);
            
            return result;
            
        } catch (JedisConnectionException e) {
            logger.warn("Redis connection failed while retrieving daily count: {}", e.getMessage());
            return 0L;
        } catch (NumberFormatException e) {
            logger.error("Invalid number format in Redis for daily count", e);
            return 0L;
        } catch (Exception e) {
            logger.error("Unexpected error retrieving daily count", e);
            return 0L;
        }
    }
    
    /**
     * Stores transformed data temporarily for debugging and analysis.
     * 
     * @param transformedData List of transformed records
     * @param processingId Unique identifier for this processing batch
     */
    public void cacheTransformedData(List<Map<String, Object>> transformedData, String processingId) {
        logger.debug("Caching transformed data for processing ID: {}", processingId);
        
        try (Jedis jedis = jedisPool.getResource()) {
            String dataJson = objectMapper.writeValueAsString(transformedData);
            String key = "kinesis:transformed:" + processingId;
            
            // Store with shorter TTL since this is mainly for debugging
            jedis.setex(key, 300, dataJson); // 5 minutes
            
            logger.info("Successfully cached transformed data for processing ID: {}", processingId);
            
        } catch (JedisConnectionException e) {
            logger.warn("Redis connection failed while caching transformed data: {}", e.getMessage());
        } catch (JsonProcessingException e) {
            logger.error("Failed to serialize transformed data to JSON", e);
        } catch (Exception e) {
            logger.error("Unexpected error caching transformed data", e);
        }
    }
    
    /**
     * Retrieves cached transformed data for analysis.
     * 
     * @param processingId Unique identifier for the processing batch
     * @return Optional containing transformed data if found
     */
    @SuppressWarnings("unchecked")
    public Optional<List<Map<String, Object>>> getCachedTransformedData(String processingId) {
        logger.debug("Retrieving cached transformed data for processing ID: {}", processingId);
        
        try (Jedis jedis = jedisPool.getResource()) {
            String key = "kinesis:transformed:" + processingId;
            String dataJson = jedis.get(key);
            
            if (dataJson != null) {
                List<Map<String, Object>> data = objectMapper.readValue(dataJson, List.class);
                logger.debug("Retrieved cached transformed data for processing ID: {}", processingId);
                return Optional.of(data);
            } else {
                logger.debug("No cached transformed data found for processing ID: {}", processingId);
                return Optional.empty();
            }
            
        } catch (JedisConnectionException e) {
            logger.warn("Redis connection failed while retrieving transformed data: {}", e.getMessage());
            return Optional.empty();
        } catch (JsonProcessingException e) {
            logger.error("Failed to deserialize transformed data from JSON", e);
            return Optional.empty();
        } catch (Exception e) {
            logger.error("Unexpected error retrieving transformed data", e);
            return Optional.empty();
        }
    }
    
    /**
     * Health check for Redis connectivity.
     * 
     * @return true if Redis is accessible
     */
    public boolean isHealthy() {
        try (Jedis jedis = jedisPool.getResource()) {
            String response = jedis.ping();
            boolean healthy = "PONG".equals(response);
            
            logger.debug("Redis health check: {}", healthy ? "HEALTHY" : "UNHEALTHY");
            return healthy;
            
        } catch (Exception e) {
            logger.warn("Redis health check failed: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Closes the Redis connection pool.
     * Should be called when the service is no longer needed.
     */
    public void close() {
        if (jedisPool != null && !jedisPool.isClosed()) {
            jedisPool.close();
            logger.info("Redis connection pool closed");
        }
    }
    
    /**
     * Gets current date in YYYY-MM-DD format.
     */
    private String getCurrentDate() {
        return java.time.LocalDate.now().toString();
    }
}