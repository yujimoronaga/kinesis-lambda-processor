# Redis and ElastiCache Integration Guide

This guide explains how Redis/ElastiCache is integrated into the Java Lambda function and provides detailed explanations of the unit testing approach.

## Table of Contents
1. [What is Redis/ElastiCache?](#what-is-rediselasticache)
2. [Why Use Redis with Lambda?](#why-use-redis-with-lambda)
3. [Integration Architecture](#integration-architecture)
4. [Redis Service Features](#redis-service-features)
5. [Enhanced Logging](#enhanced-logging)
6. [Unit Testing Redis Integration](#unit-testing-redis-integration)
7. [Testing Concepts Explained](#testing-concepts-explained)
8. [Running Tests](#running-tests)
9. [Environment Setup](#environment-setup)
10. [Best Practices](#best-practices)

## What is Redis/ElastiCache?

### Redis
**Redis** (Remote Dictionary Server) is an open-source, in-memory data structure store used as:
- **Database**: Persistent storage with disk snapshots
- **Cache**: High-speed data caching layer
- **Message Broker**: Pub/Sub messaging system
- **Session Store**: User session management

### ElastiCache
**Amazon ElastiCache** is AWS's managed Redis and Memcached service:
- **Fully Managed**: AWS handles maintenance, backups, and scaling
- **High Performance**: Sub-millisecond latency
- **Highly Available**: Multi-AZ deployments with automatic failover
- **Secure**: VPC integration, encryption at rest and in transit

### Key Benefits:
- **Speed**: In-memory storage provides microsecond latency
- **Scalability**: Horizontal scaling with Redis Cluster
- **Persistence**: Optional data durability with snapshots
- **Data Structures**: Rich data types (strings, hashes, lists, sets, sorted sets)

## Why Use Redis with Lambda?

Lambda functions are **stateless** by design, which means:
- Each invocation starts fresh with no memory of previous runs
- No persistent storage between invocations
- No shared state across concurrent executions

Redis solves these limitations:

### 1. **State Persistence**
```java
// Store processing statistics that persist across invocations
redisService.cacheProcessingStats(recordCount, processingTime, s3Key);
```

### 2. **Duplicate Detection**
```java
// Prevent processing the same data multiple times
if (redisService.hasRecentlyProcessedRecords(recordHashes)) {
    logger.warn("Detected duplicate records");
}
```

### 3. **Cross-Invocation Analytics**
```java
// Track daily processing counts across all Lambda invocations
long dailyCount = redisService.getDailyProcessingCount("2023-12-01");
```

### 4. **Performance Optimization**
```java
// Cache transformed data for potential reuse
redisService.cacheTransformedData(transformedData, processingId);
```

## Integration Architecture

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   Kinesis       │────▶│  Lambda         │────▶│      S3         │
│   Stream        │    │  Function       │    │   Bucket        │
└─────────────────┘    └─────────────────┘    └─────────────────┘
                              │
                              ▼
                       ┌─────────────────┐
                       │ Redis/          │
                       │ ElastiCache     │
                       │ Cluster         │
                       └─────────────────┘
```

### Data Flow:
1. **Kinesis** sends records to Lambda
2. **Lambda** checks Redis for duplicates
3. **Lambda** transforms data and uploads to S3
4. **Lambda** caches statistics and results in Redis
5. **Redis** provides persistence and analytics across invocations

## Redis Service Features

### 1. **Processing Statistics Caching**
```java
public void cacheProcessingStats(int recordsProcessed, long processingTimeMs, String s3Key) {
    Map<String, Object> stats = Map.of(
        "records_processed", recordsProcessed,
        "processing_time_ms", processingTimeMs,
        "s3_key", s3Key,
        "timestamp", System.currentTimeMillis()
    );
    
    String statsJson = objectMapper.writeValueAsString(stats);
    String key = PROCESSING_STATS_KEY + ":" + System.currentTimeMillis();
    
    // Cache with 1-hour TTL
    jedis.setex(key, 3600, statsJson);
}
```

**Purpose**: Track performance metrics and processing history.

### 2. **Duplicate Record Detection**
```java
public boolean hasRecentlyProcessedRecords(List<String> recordHashes) {
    for (String hash : recordHashes) {
        String key = PROCESSED_RECORDS_KEY_PREFIX + hash;
        if (jedis.exists(key)) {
            return true; // Found a duplicate
        }
    }
    return false;
}
```

**Purpose**: Prevent reprocessing the same data due to Kinesis retries.

### 3. **Daily Counter Management**
```java
// Increment daily counter
String dailyKey = DAILY_COUNT_KEY_PREFIX + getCurrentDate();
jedis.incrBy(dailyKey, recordsProcessed);
jedis.expire(dailyKey, 86400); // 24-hour TTL
```

**Purpose**: Track processing volume for monitoring and billing.

### 4. **Transformed Data Caching**
```java
public void cacheTransformedData(List<Map<String, Object>> transformedData, String processingId) {
    String dataJson = objectMapper.writeValueAsString(transformedData);
    String key = "kinesis:transformed:" + processingId;
    
    // Short TTL for debugging purposes
    jedis.setex(key, 300, dataJson); // 5 minutes
}
```

**Purpose**: Temporary storage for debugging and analysis.

### 5. **Health Monitoring**
```java
public boolean isHealthy() {
    try (Jedis jedis = jedisPool.getResource()) {
        String response = jedis.ping();
        return "PONG".equals(response);
    } catch (Exception e) {
        return false;
    }
}
```

**Purpose**: Circuit breaker pattern for Redis availability.

## Enhanced Logging

### Structured Logging with MDC
**MDC** (Mapped Diagnostic Context) adds context to log messages:

```java
// Set up logging context
MDC.put("correlationId", correlationId);
MDC.put("processingId", processingId);
MDC.put("requestId", context.getAwsRequestId());
MDC.put("functionName", context.getFunctionName());

// All subsequent log messages include this context
logger.info("Starting data transformation for {} records", base64Records.size());
```

### Log Output Example:
```
2023-12-01 10:30:15.123 INFO [correlationId=abc123, processingId=kinesis-1701427815-abc123, requestId=req-456] 
- Starting data transformation for 5 records
```

### Key Logging Features:

#### 1. **Correlation IDs**
- Unique identifier for each processing request
- Traces requests across all components and logs
- Enables debugging of specific processing instances

#### 2. **Performance Metrics**
```java
long processingTime = System.currentTimeMillis() - startTime;
logger.info("Kinesis event processing completed successfully - processed: {}/{}, time: {}ms", 
           transformedCount, recordsReceived, processingTime);
```

#### 3. **Error Context**
```java
logger.error("Processing context - records: {}, functionName: {}, remainingTime: {}ms", 
            recordsReceived, context.getFunctionName(), context.getRemainingTimeInMillis());
```

#### 4. **Operation Tracing**
```java
logger.debug("Preparing S3 upload - bucket: {}, key: {}, contentLength: {}", 
            S3_BUCKET, s3Key, csvContent.length());
```

## Unit Testing Redis Integration

### Testing Philosophy

**Unit tests** for Redis integration focus on:
1. **Isolation**: Test business logic without real Redis
2. **Mocking**: Simulate Redis operations with predictable behavior
3. **Error Handling**: Verify graceful degradation when Redis fails
4. **Interaction Verification**: Ensure correct Redis operations are called

### Key Testing Patterns

#### 1. **Mocking Redis Dependencies**
```java
@Mock
private JedisPool mockJedisPool;

@Mock
private Jedis mockJedis;

@BeforeEach
void setUp() {
    // JedisPool returns our mock Jedis instance
    when(mockJedisPool.getResource()).thenReturn(mockJedis);
    redisService = new RedisService(mockJedisPool, mockObjectMapper);
}
```

**Why Mock?**
- **Speed**: Tests run in milliseconds instead of seconds
- **Reliability**: No network dependencies or external services
- **Predictability**: Controlled responses for consistent test results
- **Isolation**: Test only the business logic, not Redis itself

#### 2. **Testing Success Scenarios**
```java
@Test
void cacheProcessingStats_ValidData_CachesSuccessfully() throws Exception {
    // ARRANGE: Set up test data and mock behavior
    when(mockObjectMapper.writeValueAsString(any(Map.class))).thenReturn(expectedJson);

    // ACT: Execute the method under test
    redisService.cacheProcessingStats(5, 1500L, "test-s3-key");

    // ASSERT: Verify Redis operations were called correctly
    verify(mockJedis).setex(contains("kinesis:processing:stats"), eq(3600), eq(expectedJson));
    verify(mockJedis).incrBy(contains("kinesis:daily:count"), eq(5L));
}
```

**What This Tests:**
- Method correctly constructs Redis keys
- Proper TTL values are set
- JSON serialization is performed
- Daily counters are updated

#### 3. **Testing Error Handling**
```java
@Test
void cacheProcessingStats_RedisConnectionFails_HandlesGracefully() throws Exception {
    // ARRANGE: Mock Redis to throw connection exception
    when(mockJedisPool.getResource()).thenThrow(new JedisConnectionException("Connection failed"));

    // ACT & ASSERT: Should not throw exception
    assertThatCode(() -> {
        redisService.cacheProcessingStats(5, 1000L, "test-key");
    }).doesNotThrowAnyException();
}
```

**Why Test Error Handling?**
- **Resilience**: Redis failures shouldn't break the main Lambda function
- **Graceful Degradation**: Application continues working without caching
- **Production Scenarios**: Network issues and Redis outages are common

#### 4. **Testing Resource Management**
```java
@AfterEach
void tearDown() {
    // Verify connections are properly closed
    verify(mockJedis, atLeastOnce()).close();
}
```

**Resource Management Testing:**
- Ensures Jedis connections are closed after use
- Prevents connection pool exhaustion
- Critical for Lambda function performance

### Lambda Handler Testing with Redis

#### 1. **Testing Complete Integration**
```java
@Test
void handleRequest_ValidKinesisEvent_ProcessesWithRedisAndUploadsSuccessfully() throws Exception {
    // Mock all dependencies including Redis
    when(mockRedisService.hasRecentlyProcessedRecords(any(List.class))).thenReturn(false);
    
    // Execute handler
    String result = handler.handleRequest(kinesisEvent, mockContext);
    
    // Verify Redis operations were called
    verify(mockRedisService).hasRecentlyProcessedRecords(any(List.class));
    verify(mockRedisService).cacheProcessingStats(eq(1), anyLong(), anyString());
    verify(mockRedisService).markRecordsAsProcessed(any(List.class));
}
```

#### 2. **Testing Redis Failure Resilience**
```java
@Test
void handleRequest_RedisFailures_ContinuesProcessingWithoutRedis() throws Exception {
    // Mock Redis operations to fail
    doThrow(new RuntimeException("Redis connection failed"))
            .when(mockRedisService).cacheProcessingStats(anyInt(), anyLong(), anyString());
    
    // Should complete successfully despite Redis failures
    String result = handler.handleRequest(kinesisEvent, mockContext);
    
    assertThat(result).contains("Successfully processed");
}
```

#### 3. **Testing Duplicate Detection**
```java
@Test
void handleRequest_DuplicateRecords_LogsWarningButContinuesProcessing() throws Exception {
    // Mock Redis to detect duplicates
    when(mockRedisService.hasRecentlyProcessedRecords(any(List.class))).thenReturn(true);
    
    String result = handler.handleRequest(kinesisEvent, mockContext);
    
    // Should process anyway but log warning
    verify(mockRedisService).hasRecentlyProcessedRecords(any(List.class));
    assertThat(result).contains("Successfully processed");
}
```

## Testing Concepts Explained

### 1. **Test Structure (AAA Pattern)**
Every test follows the **Arrange-Act-Assert** pattern:

```java
@Test
void testMethod() {
    // ARRANGE: Set up test data and mock behavior
    when(mockJedis.get("test-key")).thenReturn("test-value");
    
    // ACT: Execute the method under test
    String result = redisService.getValue("test-key");
    
    // ASSERT: Verify the results and interactions
    assertThat(result).isEqualTo("test-value");
    verify(mockJedis).get("test-key");
}
```

### 2. **Mockito Verification Patterns**
```java
// Verify method was called exactly once
verify(mockJedis).setex("key", 3600, "value");

// Verify method was never called
verify(mockJedis, never()).del("key");

// Verify method was called with any arguments of specific types
verify(mockJedis).setex(anyString(), anyInt(), anyString());

// Verify method was called at least once
verify(mockJedis, atLeastOnce()).close();

// Verify complex argument matching
verify(mockJedis).setex(contains("kinesis:"), eq(3600), any());
```

### 3. **Exception Testing**
```java
// Test that no exception is thrown (graceful error handling)
assertThatCode(() -> {
    redisService.cacheData("key", "value");
}).doesNotThrowAnyException();

// Test that specific exception is thrown
assertThatThrownBy(() -> {
    handler.handleRequest(invalidEvent, mockContext);
}).isInstanceOf(RuntimeException.class)
  .hasMessage("Expected error message");
```

### 4. **Argument Matchers**
```java
// Match any argument of a specific type
verify(mockService).method(any(List.class));

// Match arguments with specific values
verify(mockService).method(eq("exact-value"));

// Match arguments with patterns
verify(mockService).method(contains("partial-string"));

// Custom argument matching
verify(mockS3Client).putObject(argThat(request -> {
    return request.bucket().equals("expected-bucket") &&
           request.metadata().containsKey("processing-id");
}), any());
```

## Running Tests

### Command Line
```bash
# Run all tests
./gradlew test

# Run only Redis-related tests
./gradlew test --tests "*Redis*"

# Run specific test class
./gradlew test --tests RedisServiceTest

# Run with detailed output
./gradlew test --info

# Run tests with coverage report
./gradlew test jacocoTestReport
```

### Test Categories
```bash
# Unit tests (fast, no external dependencies)
./gradlew test --tests "com.example.*Test"

# Integration tests (would use real Redis/TestContainers)
./gradlew integrationTest
```

## Environment Setup

### Lambda Environment Variables
```yaml
Environment:
  Variables:
    S3_BUCKET: "my-processing-bucket"
    REDIS_HOST: "my-elasticache-cluster.cache.amazonaws.com"
    REDIS_PORT: "6379"
    REDIS_PASSWORD: "my-secure-password"  # Optional
```

### ElastiCache Configuration
```yaml
# CloudFormation template snippet
ElastiCacheCluster:
  Type: AWS::ElastiCache::CacheCluster
  Properties:
    Engine: redis
    CacheNodeType: cache.t3.micro
    NumCacheNodes: 1
    VpcSecurityGroupIds:
      - !Ref SecurityGroup
    SubnetGroupName: !Ref SubnetGroup
```

### VPC Configuration
```yaml
# Lambda must be in same VPC as ElastiCache
VpcConfig:
  SecurityGroupIds:
    - !Ref LambdaSecurityGroup
  SubnetIds:
    - !Ref PrivateSubnet1
    - !Ref PrivateSubnet2
```

### Security Group Rules
```yaml
# Allow Lambda to access ElastiCache
SecurityGroupRule:
  Type: AWS::EC2::SecurityGroupIngress
  Properties:
    GroupId: !Ref ElastiCacheSecurityGroup
    IpProtocol: tcp
    FromPort: 6379
    ToPort: 6379
    SourceSecurityGroupId: !Ref LambdaSecurityGroup
```

## Best Practices

### 1. **Connection Management**
```java
// Use connection pooling
JedisPoolConfig poolConfig = new JedisPoolConfig();
poolConfig.setMaxTotal(20);
poolConfig.setMaxIdle(10);
poolConfig.setTestOnBorrow(true);

// Always use try-with-resources
try (Jedis jedis = jedisPool.getResource()) {
    jedis.set("key", "value");
}
```

### 2. **Error Handling**
```java
// Redis failures should not break main functionality
try {
    redisService.cacheData(key, value);
} catch (JedisConnectionException e) {
    logger.warn("Redis unavailable, continuing without caching: {}", e.getMessage());
    // Continue processing without Redis
}
```

### 3. **TTL Management**
```java
// Always set TTL to prevent memory leaks
jedis.setex(key, 3600, value);  // 1 hour TTL

// Different TTLs for different data types
jedis.setex(statsKey, 86400, statsJson);     // 24 hours for stats
jedis.setex(tempKey, 300, tempData);         // 5 minutes for temp data
jedis.setex(duplicateKey, 3600, "processed"); // 1 hour for duplicates
```

### 4. **Key Naming Conventions**
```java
// Use consistent, hierarchical key names
private static final String STATS_KEY_PREFIX = "kinesis:processing:stats:";
private static final String PROCESSED_KEY_PREFIX = "kinesis:processed:";
private static final String DAILY_COUNT_PREFIX = "kinesis:daily:count:";

// Include environment in keys for multi-environment deployments
String env = System.getenv("ENVIRONMENT");
String key = env + ":kinesis:processed:" + recordHash;
```

### 5. **Testing Best Practices**
```java
// Test both success and failure scenarios
@Test
void shouldHandleSuccessfulCaching() { /* ... */ }

@Test
void shouldHandleRedisConnectionFailure() { /* ... */ }

@Test
void shouldHandleJsonSerializationError() { /* ... */ }

// Use descriptive test names
@Test
@DisplayName("Should cache processing statistics with 1-hour TTL")
void cacheProcessingStats_ValidInput_SetsCorrectTTL() { /* ... */ }
```

### 6. **Monitoring and Alerting**
```java
// Log Redis health status
logger.info("Redis health check: {}", redisService.isHealthy() ? "HEALTHY" : "UNHEALTHY");

// Metrics for monitoring
CloudWatch.putMetric("Redis/ConnectionFailures", connectionFailureCount);
CloudWatch.putMetric("Redis/ResponseTime", responseTimeMs);
```

## Conclusion

Redis/ElastiCache integration with Lambda provides:

1. **State Persistence**: Maintain data across stateless Lambda invocations
2. **Duplicate Detection**: Prevent reprocessing of the same data
3. **Performance Monitoring**: Track processing statistics and trends
4. **Debugging Support**: Cache intermediate results for analysis
5. **Resilience**: Graceful degradation when Redis is unavailable

The comprehensive unit testing approach ensures:

- **Reliability**: All Redis operations are tested for correct behavior
- **Error Handling**: Proper fallback when Redis is unavailable
- **Performance**: Fast test execution without external dependencies
- **Maintainability**: Clear test structure and documentation

This integration pattern is production-ready and follows AWS best practices for serverless applications with caching layers.