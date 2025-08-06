package com.example;

import com.amazonaws.services.lambda.runtime.events.KinesisEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Test data builder utility class for creating test objects.
 * 
 * This class follows the Builder pattern to make test data creation more readable
 * and maintainable. It provides methods to create various test objects needed
 * for unit testing.
 * 
 * Benefits of using a test data builder:
 * 1. Reduces code duplication in tests
 * 2. Makes tests more readable
 * 3. Provides flexibility in test data creation
 * 4. Encapsulates complex object creation logic
 */
public class TestDataBuilder {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * Creates a simple fruit data record for testing.
     * 
     * @param fruit The fruit name
     * @param color The fruit color
     * @return Map containing fruit data
     */
    public static Map<String, Object> createFruitRecord(String fruit, String color) {
        Map<String, Object> record = new HashMap<>();
        record.put("fruit", fruit);
        record.put("color", color);
        return record;
    }
    
    /**
     * Creates a base64-encoded JSON string from a data map.
     * This simulates how data comes from Kinesis streams.
     * 
     * @param data The data to encode
     * @return Base64-encoded JSON string
     */
    public static String createBase64JsonRecord(Map<String, Object> data) {
        try {
            String json = objectMapper.writeValueAsString(data);
            return Base64.getEncoder().encodeToString(json.getBytes());
        } catch (Exception e) {
            throw new RuntimeException("Failed to create base64 record", e);
        }
    }
    
    /**
     * Creates a Kinesis event record with the given base64 data.
     * 
     * @param base64Data The base64-encoded data
     * @return KinesisEvent.KinesisEventRecord
     */
    public static KinesisEvent.KinesisEventRecord createKinesisEventRecord(String base64Data) {
        KinesisEvent.KinesisEventRecord record = new KinesisEvent.KinesisEventRecord();
        KinesisEvent.Record kinesisRecord = new KinesisEvent.Record();
        
        kinesisRecord.setData(base64Data);
        kinesisRecord.setSequenceNumber("12345");
        kinesisRecord.setPartitionKey("test-partition");
        
        record.setKinesis(kinesisRecord);
        record.setEventSource("aws:kinesis");
        record.setEventSourceARN("arn:aws:kinesis:us-east-1:123456789012:stream/test-stream");
        
        return record;
    }
    
    /**
     * Creates a complete Kinesis event with multiple records.
     * 
     * @param base64Records Array of base64-encoded data strings
     * @return Complete KinesisEvent
     */
    public static KinesisEvent createKinesisEvent(String... base64Records) {
        KinesisEvent event = new KinesisEvent();
        
        KinesisEvent.KinesisEventRecord[] records = Arrays.stream(base64Records)
                .map(TestDataBuilder::createKinesisEventRecord)
                .toArray(KinesisEvent.KinesisEventRecord[]::new);
        
        event.setRecords(Arrays.asList(records));
        return event;
    }
    
    /**
     * Builder class for creating more complex test scenarios.
     */
    public static class KinesisEventBuilder {
        private final java.util.List<String> base64Records = new java.util.ArrayList<>();
        
        public KinesisEventBuilder withFruitRecord(String fruit, String color) {
            Map<String, Object> record = createFruitRecord(fruit, color);
            String base64Record = createBase64JsonRecord(record);
            base64Records.add(base64Record);
            return this;
        }
        
        public KinesisEventBuilder withCustomRecord(Map<String, Object> record) {
            String base64Record = createBase64JsonRecord(record);
            base64Records.add(base64Record);
            return this;
        }
        
        public KinesisEventBuilder withBase64Record(String base64Data) {
            base64Records.add(base64Data);
            return this;
        }
        
        public KinesisEvent build() {
            return createKinesisEvent(base64Records.toArray(new String[0]));
        }
    }
    
    /**
     * Creates a new KinesisEventBuilder instance.
     * 
     * Usage example:
     * KinesisEvent event = TestDataBuilder.kinesisEvent()
     *     .withFruitRecord("apple", "red")
     *     .withFruitRecord("banana", "yellow")
     *     .build();
     */
    public static KinesisEventBuilder kinesisEvent() {
        return new KinesisEventBuilder();
    }
    
    /**
     * Creates test data for Redis service testing.
     */
    public static class RedisTestDataBuilder {
        
        /**
         * Creates a list of record hashes for testing duplicate detection.
         */
        public static java.util.List<String> createRecordHashes(int count) {
            java.util.List<String> hashes = new java.util.ArrayList<>();
            for (int i = 1; i <= count; i++) {
                hashes.add("hash" + i);
            }
            return hashes;
        }
        
        /**
         * Creates transformed data for caching tests.
         */
        public static java.util.List<Map<String, Object>> createTransformedData(int count) {
            java.util.List<Map<String, Object>> data = new java.util.ArrayList<>();
            for (int i = 1; i <= count; i++) {
                Map<String, Object> record = new HashMap<>();
                record.put("id", i);
                record.put("fruit", "fruit" + i);
                record.put("color", "color" + i);
                record.put("row_number", i);
                record.put("processed_at", "2023-12-01T10:30:00.000");
                data.add(record);
            }
            return data;
        }
        
        /**
         * Creates a processing ID for test scenarios.
         */
        public static String createProcessingId() {
            return "kinesis-" + System.currentTimeMillis() + "-test123";
        }
        
        /**
         * Creates a test date string.
         */
        public static String createTestDate() {
            return "2023-12-01";
        }
    }
    
    /**
     * Creates a Redis test data builder instance.
     */
    public static RedisTestDataBuilder redisTestData() {
        return new RedisTestDataBuilder();
    }
}