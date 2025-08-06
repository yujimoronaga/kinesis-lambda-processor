# Project Structure and File Organization

This document provides a comprehensive overview of the project structure, file organization, and navigation guide for the Kinesis Lambda Data Processor with Redis integration.

## 📁 Project Overview

```
kinesis-lambda-processor/
├── 📋 README.md                           # Main project documentation
├── 📋 PROJECT_STRUCTURE.md                # This file - project organization guide
├── 🔧 build.gradle                        # Gradle build configuration and dependencies
├── 🐳 docker-compose.yml                  # LocalStack configuration for local development
├── 📊 sample-data.csv                     # Sample test data (fruits and colors)
├── 📁 docs/                               # Documentation directory
│   ├── 🧪 TESTING_GUIDE.md               # Unit testing concepts and practices
│   ├── 🔴 REDIS_ELASTICACHE_GUIDE.md     # Redis integration and caching guide
│   └── 📈 JACOCO_COVERAGE_GUIDE.md       # Test coverage analysis with JaCoCo
├── 📁 gradle/                             # Gradle wrapper configuration
│   └── wrapper/
│       ├── gradle-wrapper.properties      # Gradle version and distribution config
│       └── gradle-wrapper.jar            # Gradle wrapper JAR (auto-generated)
├── 🚀 gradlew                             # Gradle wrapper script (Unix/macOS)
├── 🚀 gradlew.bat                         # Gradle wrapper script (Windows)
├── 📁 src/                                # Source code directory
│   ├── main/java/com/example/            # Main application code
│   │   ├── ⚡ KinesisLambdaHandler.java   # Main Lambda function handler
│   │   ├── 🔄 DataTransformer.java       # Business logic for data transformation
│   │   └── 🔴 RedisService.java          # Redis operations and caching service
│   └── test/java/com/example/            # Test code directory
│       ├── 🧪 KinesisLambdaHandlerTest.java        # Lambda handler unit tests
│       ├── 🧪 DataTransformerTest.java             # Data transformation unit tests
│       ├── 🧪 RedisServiceTest.java                # Redis service unit tests
│       ├── 🛠️ TestDataBuilder.java                # Test data creation utilities
│       └── 🐳 LocalStackTestConfiguration.java     # LocalStack test setup
└── 📁 .git/                              # Git repository metadata (hidden)
```

## 📋 File Descriptions and Purpose

### Root Level Files

#### `README.md`
**Purpose**: Main project documentation and entry point
**Contains**:
- Project overview and features
- Quick start guide
- Build and deployment instructions
- Environment setup requirements
- Architecture overview

#### `build.gradle`
**Purpose**: Gradle build configuration and dependency management
**Contains**:
- Java 21 configuration
- AWS Lambda dependencies (Core, Events, S3 SDK)
- Redis dependencies (Jedis, Spring Data Redis)
- Testing framework setup (JUnit 5, Mockito, AssertJ)
- JaCoCo coverage configuration
- TestContainers for integration testing

#### `docker-compose.yml`
**Purpose**: LocalStack configuration for local AWS service emulation
**Contains**:
- LocalStack service configuration (S3, Kinesis, Lambda)
- Environment variables for testing
- Port mappings and network setup

#### `sample-data.csv`
**Purpose**: Test data for development and demonstration
**Contains**: 10 rows of fruit and color data for testing transformations

### Documentation Directory (`docs/`)

#### `TESTING_GUIDE.md` (350+ lines)
**Purpose**: Comprehensive unit testing guide for beginners
**Key Topics**:
- Unit testing fundamentals and AAA pattern
- Mocking strategies with Mockito
- JUnit 5 features and annotations
- LocalStack integration for AWS services
- Test data builders and utilities
- Best practices and common pitfalls

#### `REDIS_ELASTICACHE_GUIDE.md` (600+ lines)
**Purpose**: Complete Redis/ElastiCache integration documentation
**Key Topics**:
- Redis concepts and benefits for Lambda functions
- Caching strategies and duplicate detection
- Connection pooling and error handling
- Unit testing Redis operations with mocks
- Production deployment and monitoring
- Performance optimization and troubleshooting

#### `JACOCO_COVERAGE_GUIDE.md` (500+ lines)
**Purpose**: Test coverage analysis and visualization guide
**Key Topics**:
- JaCoCo setup and configuration
- Coverage metrics (line, branch, method, instruction)
- HTML report navigation and interpretation
- Coverage thresholds and build integration
- CI/CD pipeline integration
- Best practices for meaningful coverage

### Source Code Structure

#### Main Application (`src/main/java/com/example/`)

**`KinesisLambdaHandler.java`** - Main Lambda Function
- **Purpose**: AWS Lambda entry point and request handler
- **Features**:
  - Kinesis event processing
  - Structured logging with MDC (correlation IDs)
  - Redis integration for caching and duplicate detection
  - Error handling and performance monitoring
  - Health checks for external dependencies
- **Key Methods**:
  - `handleRequest()`: Main Lambda execution method
  - `uploadToS3()`: S3 upload with metadata
  - `generateRecordHashes()`: SHA-256 hashing for duplicate detection
  - `performHealthChecks()`: Startup dependency validation

**`DataTransformer.java`** - Business Logic
- **Purpose**: Pure business logic for data transformation
- **Features**:
  - Base64 decoding and JSON parsing
  - Row number addition (1 to N)
  - Timestamp addition with ISO format
  - CSV generation with headers
  - Error handling with graceful degradation
- **Key Methods**:
  - `transformRecords()`: Main transformation pipeline
  - `convertToCsv()`: CSV format conversion
  - `generateS3Key()`: Timestamped S3 key generation

**`RedisService.java`** - Caching Layer
- **Purpose**: Redis operations and connection management
- **Features**:
  - Connection pooling with Jedis
  - Processing statistics caching
  - Duplicate record detection
  - Daily counter management
  - Health monitoring and circuit breaker pattern
- **Key Methods**:
  - `cacheProcessingStats()`: Store processing metrics
  - `hasRecentlyProcessedRecords()`: Duplicate detection
  - `markRecordsAsProcessed()`: Cache processed record hashes
  - `isHealthy()`: Redis connectivity check

#### Test Code (`src/test/java/com/example/`)

**`KinesisLambdaHandlerTest.java`** - Integration Tests
- **Purpose**: Test Lambda handler with all dependencies mocked
- **Features**:
  - End-to-end processing flow validation
  - Redis failure resilience testing
  - Duplicate detection scenario testing
  - Error handling and logging verification
- **Test Categories**:
  - Successful processing scenarios
  - Redis connection failures
  - Duplicate record handling
  - Performance metric validation

**`DataTransformerTest.java`** - Business Logic Tests
- **Purpose**: Test data transformation logic in isolation
- **Features**:
  - Single and multiple record processing
  - Error handling with invalid data
  - CSV generation validation
  - Edge case handling (empty data, malformed JSON)
- **Test Categories**:
  - Happy path transformations
  - Error recovery scenarios
  - Input validation
  - Output format verification

**`RedisServiceTest.java`** - Caching Layer Tests
- **Purpose**: Test Redis operations with mocked Jedis
- **Features**:
  - All Redis operations tested with mocks
  - Connection failure simulation
  - JSON serialization error handling
  - Resource management verification
- **Test Categories**:
  - Successful caching operations
  - Connection failure resilience
  - Data serialization/deserialization
  - Resource cleanup validation

**`TestDataBuilder.java`** - Test Utilities
- **Purpose**: Builder pattern for creating test data
- **Features**:
  - Kinesis event creation
  - Base64 JSON record generation
  - Redis test data helpers
  - Fluent API for test data construction

**`LocalStackTestConfiguration.java`** - Integration Setup
- **Purpose**: LocalStack container configuration for integration tests
- **Features**:
  - LocalStack container lifecycle management
  - AWS client configuration for testing
  - S3 bucket creation for tests

## 🏗️ Architecture and Data Flow

```
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│   AWS Kinesis   │────▶│ Lambda Handler  │────▶│      AWS S3     │
│   Data Stream   │    │                 │    │     Bucket      │
└─────────────────┘    └─────────────────┘    └─────────────────┘
                              │
                              ▼
                       ┌─────────────────┐
                       │ Redis/ElastiCache│
                       │   (Caching)     │
                       └─────────────────┘
```

### Processing Flow:
1. **Kinesis Event** → Lambda receives base64-encoded JSON records
2. **Duplicate Check** → Redis lookup for recently processed records
3. **Data Transformation** → Add row numbers and timestamps
4. **CSV Generation** → Convert to CSV format with headers
5. **S3 Upload** → Store with timestamped path and metadata
6. **Cache Results** → Store statistics and mark records as processed

## 🧪 Testing Strategy

### Test Pyramid Implementation:
- **Unit Tests (Fast)**: Business logic testing with mocks
- **Integration Tests (Medium)**: Component interaction testing
- **Contract Tests (Slow)**: External service interface validation

### Coverage Targets:
- **Overall Project**: 80% line coverage, 75% branch coverage
- **Individual Classes**: 85% line coverage minimum
- **Critical Methods**: 90% line coverage minimum

### Mock Strategy:
- **AWS Services**: Mocked for unit tests, LocalStack for integration
- **Redis Operations**: Mocked Jedis for unit tests
- **External Dependencies**: All mocked to ensure test isolation

## 🚀 Build and Deployment

### Local Development:
```bash
# Start LocalStack for AWS services
docker-compose up -d

# Run tests with coverage
./gradlew test jacocoTestReport

# Build deployment package
./gradlew build

# Clean and rebuild
./gradlew clean build
```

### CI/CD Integration:
- **Coverage Reports**: XML format for SonarQube, Codecov
- **Build Artifacts**: JAR file for AWS Lambda deployment
- **Test Results**: JUnit XML for CI platforms

## 📚 Documentation Navigation

### For New Developers:
1. **Start with**: `README.md` - Project overview
2. **Then read**: `docs/TESTING_GUIDE.md` - Testing fundamentals
3. **Deep dive**: `docs/REDIS_ELASTICACHE_GUIDE.md` - Caching concepts
4. **Analysis**: `docs/JACOCO_COVERAGE_GUIDE.md` - Coverage analysis

### For DevOps/Deployment:
1. **Build**: `build.gradle` - Dependencies and build configuration
2. **Local Testing**: `docker-compose.yml` - LocalStack setup
3. **Monitoring**: Redis and coverage documentation for production monitoring

### For Code Review:
1. **Main Logic**: `src/main/java/` - Application code
2. **Test Coverage**: `src/test/java/` - Test implementations
3. **Quality Metrics**: JaCoCo reports in `build/reports/jacoco/`

This structure provides a clear separation of concerns, comprehensive documentation, and maintainable test coverage for a production-ready serverless application.