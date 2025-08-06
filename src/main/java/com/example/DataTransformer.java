package com.example;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * Service class responsible for transforming Kinesis data.
 * 
 * This class is separated from the Lambda handler to make it easily testable.
 * It contains pure business logic without dependencies on AWS services.
 */
public class DataTransformer {
    
    private static final Logger logger = LoggerFactory.getLogger(DataTransformer.class);
    private final ObjectMapper objectMapper;
    
    public DataTransformer() {
        this.objectMapper = new ObjectMapper();
    }
    
    // Constructor for dependency injection in tests
    public DataTransformer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }
    
    /**
     * Transforms a list of base64-encoded JSON records by:
     * 1. Decoding base64 data
     * 2. Parsing JSON
     * 3. Adding row numbers (starting from 1)
     * 4. Adding processing timestamp
     * 
     * @param base64Records List of base64-encoded JSON strings
     * @return List of transformed data maps
     */
    public List<Map<String, Object>> transformRecords(List<String> base64Records) {
        List<Map<String, Object>> transformedData = new ArrayList<>();
        int rowNumber = 1;
        
        for (String base64Record : base64Records) {
            try {
                // Decode the base64 encoded data
                String jsonData = new String(Base64.getDecoder().decode(base64Record), 
                        StandardCharsets.UTF_8);
                
                logger.debug("Processing record: {}", jsonData);
                
                // Parse JSON data
                @SuppressWarnings("unchecked")
                Map<String, Object> recordData = objectMapper.readValue(jsonData, Map.class);
                
                // Transform: Add row number and timestamp
                recordData.put("row_number", rowNumber++);
                recordData.put("processed_at", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
                
                transformedData.add(recordData);
                
            } catch (Exception e) {
                logger.error("Error processing individual record: {}", base64Record, e);
                // Continue processing other records instead of failing completely
            }
        }
        
        return transformedData;
    }
    
    /**
     * Converts a list of data maps to CSV format.
     * 
     * The CSV headers are derived from the keys of the first record.
     * All records are assumed to have the same structure.
     * 
     * @param data List of data maps to convert
     * @return CSV content as string
     * @throws Exception if CSV generation fails
     */
    public String convertToCsv(List<Map<String, Object>> data) throws Exception {
        if (data == null || data.isEmpty()) {
            return "";
        }
        
        StringWriter stringWriter = new StringWriter();
        
        // Get headers from the first record
        Map<String, Object> firstRecord = data.get(0);
        String[] headers = firstRecord.keySet().toArray(new String[0]);
        
        try (CSVPrinter csvPrinter = new CSVPrinter(stringWriter, 
                CSVFormat.DEFAULT.withHeader(headers))) {
            
            for (Map<String, Object> record : data) {
                Object[] values = new Object[headers.length];
                for (int i = 0; i < headers.length; i++) {
                    values[i] = record.get(headers[i]);
                }
                csvPrinter.printRecord(values);
            }
        }
        
        return stringWriter.toString();
    }
    
    /**
     * Generates a timestamped S3 key for storing processed data.
     * 
     * Format: processed-data/YYYY/MM/DD/HH-mm-ss/kinesis-data.csv
     * 
     * @return S3 key string
     */
    public String generateS3Key() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd/HH-mm-ss"));
        return String.format("processed-data/%s/kinesis-data.csv", timestamp);
    }
}