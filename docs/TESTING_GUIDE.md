# Unit Testing Guide for Java Lambda Function

This guide explains unit testing concepts and how to test Java Lambda functions effectively.

## Table of Contents
1. [What is Unit Testing?](#what-is-unit-testing)
2. [LocalStack Overview](#localstack-overview)
3. [Testing Framework Setup](#testing-framework-setup)
4. [Unit Testing Concepts](#unit-testing-concepts)
5. [Test Examples Explained](#test-examples-explained)
6. [Running Tests](#running-tests)
7. [Best Practices](#best-practices)

## What is Unit Testing?

**Unit testing** is a software testing method where individual components (units) of your application are tested in isolation. Each test focuses on a single function or method to verify it works correctly.

### Key Benefits:
- **Fast Feedback**: Catch bugs early in development
- **Documentation**: Tests serve as living documentation of how code should work
- **Refactoring Safety**: Tests ensure changes don't break existing functionality
- **Design Improvement**: Writing testable code leads to better software architecture

### Unit Tests vs Integration Tests:
- **Unit Tests**: Test individual components in isolation (fast, reliable)
- **Integration Tests**: Test how components work together (slower, more complex)

## LocalStack Overview

**LocalStack** is a cloud service emulator that runs AWS services locally for testing and development.

### Why Use LocalStack?
- **No AWS Costs**: Test AWS services without charges
- **Fast Development**: No network latency to real AWS
- **Consistent Environment**: Same behavior across different machines
- **Offline Development**: Work without internet connection

### Services Supported:
- S3 (Simple Storage Service)
- Lambda
- Kinesis
- DynamoDB
- And many more...

## Testing Framework Setup

Our project uses several testing libraries:

### Core Testing Libraries:
```gradle
// JUnit 5 - Main testing framework
testImplementation 'org.junit.jupiter:junit-jupiter:5.10.1'

// Mockito - For creating mock objects
testImplementation 'org.mockito:mockito-core:5.7.0'
testImplementation 'org.mockito:mockito-junit-jupiter:5.7.0'

// AssertJ - Fluent assertions (more readable than standard JUnit assertions)
testImplementation 'org.assertj:assertj-core:3.24.2'
```

### LocalStack Integration:
```gradle
// TestContainers - Manages Docker containers in tests
testImplementation 'org.testcontainers:junit-jupiter:1.19.3'
testImplementation 'org.testcontainers:localstack:1.19.3'
```

## Unit Testing Concepts

### 1. Test Structure (AAA Pattern)
Every good test follows the **Arrange-Act-Assert** pattern:

```java
@Test
void testMethodName() {
    // ARRANGE: Set up test data and conditions
    String input = "test input";
    
    // ACT: Execute the method under test
    String result = methodUnderTest(input);
    
    // ASSERT: Verify the results
    assertThat(result).isEqualTo("expected output");
}
```

### 2. Mocking
**Mocking** creates fake objects that simulate real dependencies:

```java
@Mock
private S3Client mockS3Client;  // Fake S3 client

@Test
void testMethod() {
    // Configure mock behavior
    when(mockS3Client.putObject(any(), any()))
        .thenReturn(PutObjectResponse.builder().build());
    
    // Use mock in test...
    
    // Verify mock was called correctly
    verify(mockS3Client).putObject(any(), any());
}
```

### 3. Test Annotations
- `@Test`: Marks a method as a test
- `@BeforeEach`: Runs before each test method
- `@DisplayName`: Provides readable test names
- `@ExtendWith`: Enables extensions like Mockito

## Test Examples Explained

### DataTransformerTest.java

This class tests the business logic without external dependencies:

#### Example 1: Basic Transformation Test
```java
@Test
@DisplayName("Should transform single record and add row number and timestamp")
void transformRecords_SingleRecord_AddsRowNumberAndTimestamp() throws Exception {
    // ARRANGE: Create test data
    Map<String, Object> originalData = Map.of("fruit", "apple", "color", "red");
    String json = new ObjectMapper().writeValueAsString(originalData);
    String base64Data = Base64.getEncoder().encodeToString(json.getBytes());
    
    // ACT: Execute transformation
    List<Map<String, Object>> result = dataTransformer.transformRecords(List.of(base64Data));
    
    // ASSERT: Verify results
    assertThat(result).hasSize(1);
    assertThat(result.get(0))
        .containsEntry("fruit", "apple")
        .containsEntry("row_number", 1)
        .containsKey("processed_at");
}
```

**What this tests:**
- Base64 decoding works correctly
- JSON parsing works correctly
- Row numbers are added correctly
- Timestamps are added correctly

#### Example 2: Error Handling Test
```java
@Test
@DisplayName("Should skip invalid base64 data and continue processing valid records")
void transformRecords_InvalidBase64_SkipsInvalidRecords() {
    // Tests that the method handles errors gracefully
    // instead of crashing the entire process
}
```

### KinesisLambdaHandlerTest.java

This class tests the Lambda handler with mocked dependencies:

#### Example: Integration Test with Mocks
```java
@Test
@DisplayName("Should successfully process Kinesis event and upload to S3")
void handleRequest_ValidKinesisEvent_ProcessesAndUploadsSuccessfully() {
    // ARRANGE: Set up mocks
    when(mockDataTransformer.transformRecords(any())).thenReturn(testData);
    when(mockS3Client.putObject(any(), any())).thenReturn(response);
    
    // ACT: Execute handler
    String result = handler.handleRequest(kinesisEvent, mockContext);
    
    // ASSERT: Verify result and interactions
    assertThat(result).contains("Successfully processed");
    verify(mockDataTransformer).transformRecords(any());
    verify(mockS3Client).putObject(any(), any());
}
```

**What this tests:**
- Handler coordinates between components correctly
- Proper data flows from Kinesis to S3
- Error messages are formatted correctly
- All dependencies are called with correct parameters

## Running Tests

### Command Line:
```bash
# Run all tests
./gradlew test

# Run specific test class
./gradlew test --tests DataTransformerTest

# Run specific test method
./gradlew test --tests "DataTransformerTest.transformRecords_SingleRecord_AddsRowNumberAndTimestamp"

# Run with detailed output
./gradlew test --info
```

### With LocalStack:
```bash
# Start LocalStack (in another terminal)
docker-compose up -d

# Run tests that use LocalStack
./gradlew test

# Stop LocalStack when done
docker-compose down
```

### IDE Integration:
Most IDEs (IntelliJ IDEA, Eclipse, VS Code) can run tests directly:
- Right-click on test method → "Run Test"
- Use green arrow buttons next to test methods
- View test results in IDE test runner

## Best Practices

### 1. Test Naming
Use descriptive names that explain what's being tested:
```java
// Good
@Test
void shouldAddRowNumberWhenTransformingSingleRecord()

// Bad
@Test
void testTransform()
```

### 2. One Assertion Per Test
Focus each test on verifying one specific behavior:
```java
// Good - Tests one specific behavior
@Test
void shouldAddRowNumber() {
    // Test only row number addition
}

@Test
void shouldAddTimestamp() {
    // Test only timestamp addition
}

// Bad - Tests multiple behaviors
@Test
void shouldTransformRecord() {
    // Tests both row number AND timestamp AND other things
}
```

### 3. Use Test Data Builders
Create reusable test data creation methods:
```java
// Using TestDataBuilder class
KinesisEvent event = TestDataBuilder.kinesisEvent()
    .withFruitRecord("apple", "red")
    .withFruitRecord("banana", "yellow")
    .build();
```

### 4. Test Edge Cases
Don't just test the happy path:
- Empty inputs
- Invalid data
- Null values
- Large datasets
- Error conditions

### 5. Keep Tests Independent
Each test should be able to run alone:
- Don't rely on test execution order
- Clean up after each test
- Use `@BeforeEach` to reset state

### 6. Mock External Dependencies
Mock anything that's outside your control:
- AWS services
- Databases
- File systems
- Network calls
- System time (sometimes)

## Understanding Test Output

### Successful Test Run:
```
BUILD SUCCESSFUL in 2s
4 actionable tasks: 2 executed, 2 up-to-date

Test results:
✓ DataTransformerTest > Should transform single record and add row number and timestamp
✓ DataTransformerTest > Should transform multiple records with sequential row numbers
✓ KinesisLambdaHandlerTest > Should successfully process Kinesis event and upload to S3
```

### Failed Test:
```
DataTransformerTest > Should transform single record FAILED
    java.lang.AssertionError: 
    Expected: 1
         but: was 0
        at DataTransformerTest.transformRecords_SingleRecord_AddsRowNumberAndTimestamp(DataTransformerTest.java:45)
```

This tells you:
- Which test failed
- What the expected vs actual values were
- Exact line number where failure occurred

## Conclusion

Unit testing is essential for reliable software development. The tests in this project demonstrate:

1. **Pure Unit Tests**: Testing business logic in isolation (DataTransformerTest)
2. **Component Tests**: Testing how components work together (KinesisLambdaHandlerTest)
3. **Mocking**: Simulating external dependencies
4. **Error Handling**: Ensuring graceful failure handling
5. **Test Utilities**: Creating reusable test helpers

By following these patterns, you can create maintainable, reliable tests that give you confidence in your code changes.