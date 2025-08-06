# 🚀 Kinesis Lambda Data Processor with Redis Integration

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/projects/jdk/21/)
[![Gradle](https://img.shields.io/badge/Gradle-8.5-blue.svg)](https://gradle.org/)
[![AWS Lambda](https://img.shields.io/badge/AWS-Lambda-orange.svg)](https://aws.amazon.com/lambda/)
[![Redis](https://img.shields.io/badge/Redis-ElastiCache-red.svg)](https://redis.io/)
[![Coverage](https://img.shields.io/badge/Coverage-JaCoCo-green.svg)](https://www.jacoco.org/)

A production-ready Java Lambda function that processes data from Amazon Kinesis streams, transforms it with row numbers and timestamps, caches results in Redis/ElastiCache for duplicate detection and analytics, and stores the processed data in Amazon S3 as CSV files.

## 📑 Table of Contents

- [🎯 **Project Overview**](#-project-overview) - High-level architecture and key features
- [✨ **Key Features**](#-key-features) - What this project provides
- [🏗️ **Architecture**](#️-architecture) - System design and data flow
- [📁 **Project Structure**](#-project-structure) - File organization and navigation
- [🚀 **Quick Start**](#-quick-start) - Get up and running in minutes
- [🔧 **Prerequisites**](#-prerequisites) - Required tools and services
- [⚙️ **Environment Setup**](#️-environment-setup) - Configuration and deployment
- [🧪 **Testing Strategy**](#-testing-strategy) - Comprehensive testing approach
- [📈 **Coverage Analysis**](#-coverage-analysis) - Test coverage with JaCoCo
- [🔴 **Redis Integration**](#-redis-integration) - Caching and duplicate detection
- [📊 **Monitoring & Logging**](#-monitoring--logging) - Observability features
- [🔧 **Build & Deploy**](#-build--deploy) - Build process and deployment guide
- [📚 **Documentation**](#-documentation) - Detailed guides and references
- [🤝 **Contributing**](#-contributing) - Development workflow and standards
- [📄 **License**](#-license) - Usage terms and conditions

## 🎯 Project Overview

This project demonstrates a **production-ready serverless data processing pipeline** using AWS Lambda, Kinesis, S3, and Redis/ElastiCache. It showcases modern Java development practices, comprehensive testing strategies, and enterprise-grade monitoring and caching solutions.

### 🎪 **Demo Scenario**
The Lambda function processes fruit and color data from a Kinesis stream:
```
Input:  {"fruit": "apple", "color": "red"}
Output: apple,red,1,2023-12-01T10:30:15.123  (CSV with row number and timestamp)
```

### 🎯 **Business Value**
- **Data Transformation**: Adds sequential row numbers and processing timestamps
- **Duplicate Prevention**: Redis-based deduplication prevents reprocessing
- **Analytics Ready**: Structured CSV output for data analysis
- **Monitoring**: Comprehensive logging and performance metrics
- **Scalability**: Serverless architecture with automatic scaling

## ✨ Key Features

### 🔄 **Data Processing**
- **Kinesis Integration**: Processes streaming data from AWS Kinesis
- **Base64 Decoding**: Handles Kinesis base64-encoded data
- **JSON Parsing**: Flexible JSON data structure support
- **Row Numbering**: Sequential numbering from 1 to N
- **Timestamp Addition**: ISO-formatted processing timestamps
- **CSV Generation**: Structured output with headers

### 🔴 **Redis/ElastiCache Integration**
- **Duplicate Detection**: SHA-256 hashing prevents reprocessing
- **Processing Statistics**: Performance metrics and analytics
- **Daily Counters**: Volume tracking across Lambda invocations
- **Connection Pooling**: Optimized Redis connection management
- **Circuit Breaker**: Graceful degradation when Redis is unavailable
- **Health Monitoring**: Redis connectivity checks

### 🧪 **Testing Excellence**
- **Unit Tests**: 25+ test cases with mocked dependencies
- **Integration Tests**: LocalStack for AWS service testing
- **Coverage Analysis**: JaCoCo with 80%+ coverage targets
- **Error Scenarios**: Comprehensive failure testing
- **Test Data Builders**: Reusable test utilities
- **Performance Testing**: Processing time validation

### 📊 **Observability**
- **Structured Logging**: MDC with correlation IDs
- **Performance Metrics**: Processing time and record counts
- **Error Context**: Detailed error information for debugging
- **Health Checks**: Startup validation of external dependencies
- **Request Tracing**: End-to-end request tracking

## 🏗️ Architecture

```mermaid
graph TD
    A[AWS Kinesis Stream] -->|Base64 JSON Records| B[Lambda Function]
    B -->|Check Duplicates| C[Redis/ElastiCache]
    B -->|Transform Data| D[Data Transformer]
    D -->|Add Row Numbers & Timestamps| E[CSV Generator]
    E -->|Upload CSV| F[Amazon S3]
    B -->|Cache Statistics| C
    B -->|Store Processing Metrics| G[CloudWatch Logs]
    
    style A fill:#ff9900
    style B fill:#ff9900
    style C fill:#dc382d
    style F fill:#569a31
    style G fill:#ff9900
```

### **Data Flow:**
1. **Kinesis Stream** → Receives JSON records and base64 encodes them
2. **Lambda Trigger** → Function processes batch of records
3. **Duplicate Check** → Redis lookup using SHA-256 hashes
4. **Data Transformation** → Add row numbers and timestamps
5. **CSV Conversion** → Structure data with headers
6. **S3 Storage** → Upload with timestamped path: `processed-data/YYYY/MM/DD/HH-mm-ss/`
7. **Cache Update** → Store processing statistics and mark records as processed

## 📁 Project Structure

```
kinesis-lambda-processor/
├── 📋 README.md                    # This file - project overview and guide
├── 📋 PROJECT_STRUCTURE.md         # Detailed file organization guide
├── 🔧 build.gradle                 # Gradle build configuration and dependencies
├── 🐳 docker-compose.yml           # LocalStack for local AWS services
├── 📊 sample-data.csv              # Sample test data (10 rows of fruits/colors)
├── 📁 docs/                        # Comprehensive documentation
│   ├── 🧪 TESTING_GUIDE.md         # Unit testing guide for beginners (350+ lines)
│   ├── 🔴 REDIS_ELASTICACHE_GUIDE.md # Redis integration deep-dive (600+ lines)
│   └── 📈 JACOCO_COVERAGE_GUIDE.md # Coverage analysis guide (500+ lines)
├── 📁 src/main/java/com/example/   # Application source code
│   ├── ⚡ KinesisLambdaHandler.java # Main Lambda function with Redis integration
│   ├── 🔄 DataTransformer.java     # Business logic for data transformation
│   └── 🔴 RedisService.java        # Redis operations and caching
└── 📁 src/test/java/com/example/   # Comprehensive test suite
    ├── 🧪 KinesisLambdaHandlerTest.java      # Lambda handler tests with mocking
    ├── 🧪 DataTransformerTest.java           # Business logic unit tests
    ├── 🧪 RedisServiceTest.java              # Redis operations tests
    ├── 🛠️ TestDataBuilder.java               # Test data creation utilities
    └── 🐳 LocalStackTestConfiguration.java   # LocalStack integration setup
```

## 🚀 Quick Start

### 1️⃣ **Clone and Build**
```bash
git clone https://github.com/your-username/kinesis-lambda-processor.git
cd kinesis-lambda-processor

# Build the project
./gradlew build
```

### 2️⃣ **Run Tests with Coverage**
```bash
# Run all tests and generate coverage report
./gradlew test jacocoTestReport

# View coverage report
open build/reports/jacoco/test/html/index.html
```

### 3️⃣ **Local Development with LocalStack**
```bash
# Start LocalStack (AWS services locally)
docker-compose up -d

# Verify LocalStack is running
curl http://localhost:4566/health

# Run integration tests
./gradlew test --tests "*LocalStack*"

# Stop LocalStack
docker-compose down
```

### 4️⃣ **Deploy to AWS Lambda**
```bash
# Build deployment package
./gradlew build

# Upload JAR to AWS Lambda
aws lambda create-function \
  --function-name kinesis-data-processor \
  --runtime java21 \
  --handler com.example.KinesisLambdaHandler::handleRequest \
  --zip-file fileb://build/libs/kinesis-lambda-processor-1.0.0.jar
```

## 🔧 Prerequisites

### **Required Tools**
- ☕ **Java 21** - Latest LTS version with modern features
- 🐘 **Gradle 8.5+** - Build automation and dependency management
- 🐳 **Docker** - For LocalStack and Redis containers
- ☁️ **AWS CLI** - For deployment and AWS service interaction

### **AWS Services**
- 🌊 **Amazon Kinesis** - Data streaming service
- ⚡ **AWS Lambda** - Serverless compute platform
- 🗄️ **Amazon S3** - Object storage for processed data
- 🔴 **Amazon ElastiCache** - Managed Redis service

### **Development Tools (Recommended)**
- 💡 **IntelliJ IDEA** or **VS Code** - IDE with Java support
- 🔧 **AWS SAM CLI** - Local Lambda testing
- 📊 **Postman** - API testing (for REST endpoints)

## ⚙️ Environment Setup

### **Lambda Environment Variables**
```bash
# Required
S3_BUCKET=your-processing-bucket

# Optional Redis Configuration
REDIS_HOST=your-elasticache-cluster.cache.amazonaws.com
REDIS_PORT=6379
REDIS_PASSWORD=your-secure-password  # If AUTH enabled
```

### **AWS IAM Permissions**
```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "kinesis:GetRecords",
        "kinesis:GetShardIterator",
        "kinesis:DescribeStream",
        "kinesis:ListStreams"
      ],
      "Resource": "arn:aws:kinesis:*:*:stream/your-stream-name"
    },
    {
      "Effect": "Allow",
      "Action": [
        "s3:PutObject",
        "s3:PutObjectAcl"
      ],
      "Resource": "arn:aws:s3:::your-processing-bucket/*"
    }
  ]
}
```

### **VPC Configuration (For ElastiCache)**
```yaml
VpcConfig:
  SecurityGroupIds:
    - sg-lambda-redis-access
  SubnetIds:
    - subnet-private-a
    - subnet-private-b
```

## 🧪 Testing Strategy

### **Test Pyramid**
```
    🔺 Integration Tests (LocalStack)
   🔺🔺 Component Tests (Mocked Dependencies)
  🔺🔺🔺 Unit Tests (Pure Business Logic)
```

### **Coverage Targets**
- **Overall Project**: 80% line coverage, 75% branch coverage
- **Individual Classes**: 85% line coverage minimum
- **Critical Methods**: 90% line coverage (DataTransformer, RedisService)

### **Test Categories**
```bash
# Run all tests
./gradlew test

# Run specific test categories
./gradlew test --tests "*Unit*"        # Pure unit tests
./gradlew test --tests "*Integration*"  # LocalStack tests
./gradlew test --tests "*Redis*"        # Redis-specific tests

# Run with specific JVM args
./gradlew test -Dspring.profiles.active=test
```

### **Test Features**
- ✅ **Mocking Strategy**: All external dependencies mocked
- ✅ **Error Scenarios**: Connection failures, invalid data, timeouts
- ✅ **Edge Cases**: Empty data, malformed JSON, large datasets
- ✅ **Performance**: Processing time validation and metrics
- ✅ **Resource Management**: Connection cleanup verification

## 📈 Coverage Analysis

### **JaCoCo Integration**
```bash
# Generate HTML coverage report
./gradlew jacocoTestReport

# Enforce coverage thresholds (fails build if below targets)
./gradlew jacocoTestCoverageVerification

# View detailed coverage
open build/reports/jacoco/test/html/index.html
```

### **Coverage Reports**
- **HTML Report**: Visual line-by-line coverage with color coding
- **XML Report**: For CI/CD integration (SonarQube, Codecov)
- **CSV Report**: For data analysis and trending

### **Coverage Metrics**
- **Line Coverage**: Percentage of code lines executed
- **Branch Coverage**: Percentage of conditional paths tested
- **Method Coverage**: Percentage of methods called
- **Instruction Coverage**: Percentage of bytecode instructions executed

## 🔴 Redis Integration

### **Caching Features**
- **Processing Statistics**: Performance metrics with 1-hour TTL
- **Duplicate Detection**: SHA-256 record hashes with 1-hour TTL
- **Daily Counters**: Processing volume with 24-hour TTL
- **Debug Data**: Transformed data cache with 5-minute TTL

### **Connection Management**
```java
// Jedis connection pooling
JedisPoolConfig config = new JedisPoolConfig();
config.setMaxTotal(20);      // Max connections
config.setMaxIdle(10);       // Idle connections
config.setTestOnBorrow(true); // Validate on borrow
```

### **Error Handling**
- **Circuit Breaker**: Health checks and graceful degradation
- **Retry Logic**: Automatic retry with exponential backoff
- **Fallback Strategy**: Continue processing without Redis if unavailable

## 📊 Monitoring & Logging

### **Structured Logging**
```java
// MDC (Mapped Diagnostic Context) for correlation
MDC.put("correlationId", UUID.randomUUID().toString());
MDC.put("processingId", "kinesis-" + timestamp);
logger.info("Processing {} records", recordCount);
```

### **Log Output Format**
```
2023-12-01 10:30:15.123 INFO [correlationId=abc123, processingId=kinesis-1701427815-xyz789] 
KinesisLambdaHandler - Starting data transformation for 5 records
```

### **Performance Metrics**
- **Processing Time**: End-to-end Lambda execution time
- **Record Throughput**: Records processed per second
- **Error Rates**: Failed transformations and Redis operations
- **S3 Upload Time**: File upload performance metrics

### **Health Checks**
- **Redis Connectivity**: PING/PONG validation
- **S3 Bucket Access**: HEAD bucket operation
- **Memory Usage**: JVM heap monitoring
- **Connection Pool**: Jedis pool statistics

## 🔧 Build & Deploy

### **Local Build**
```bash
# Clean and build
./gradlew clean build

# Build without tests (faster)
./gradlew assemble

# Build with specific profile
./gradlew build -Pprofile=production
```

### **AWS Lambda Deployment**
```bash
# Package for Lambda
./gradlew build

# Deploy with AWS CLI
aws lambda update-function-code \
  --function-name kinesis-data-processor \
  --zip-file fileb://build/libs/kinesis-lambda-processor-1.0.0.jar

# Deploy with SAM (recommended)
sam build
sam deploy --guided
```

### **CI/CD Pipeline Example**
```yaml
# GitHub Actions
name: Build and Test
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v3
    - name: Set up JDK 21
      uses: actions/setup-java@v3
      with:
        java-version: '21'
    - name: Run tests with coverage
      run: ./gradlew test jacocoTestReport
    - name: Upload coverage to Codecov
      uses: codecov/codecov-action@v3
```

## 📚 Documentation

### **📖 Detailed Guides**
| Document | Purpose | Lines | Target Audience |
|----------|---------|--------|-----------------|
| [🧪 **Testing Guide**](docs/TESTING_GUIDE.md) | Unit testing fundamentals and best practices | 350+ | Developers new to testing |
| [🔴 **Redis Guide**](docs/REDIS_ELASTICACHE_GUIDE.md) | Complete Redis/ElastiCache integration | 600+ | All developers and DevOps |
| [📈 **Coverage Guide**](docs/JACOCO_COVERAGE_GUIDE.md) | JaCoCo setup and coverage analysis | 500+ | QA engineers and tech leads |
| [📁 **Structure Guide**](PROJECT_STRUCTURE.md) | Project organization and navigation | 200+ | New team members |

### **🎯 Quick References**
- **API Documentation**: Generated Javadocs in `build/docs/javadoc/`
- **Build Scripts**: Gradle tasks and configuration in `build.gradle`
- **Environment Setup**: Docker Compose for local development
- **Sample Data**: Test data examples in `sample-data.csv`

### **📋 Cheat Sheets**
```bash
# Common Commands
./gradlew test                    # Run all tests
./gradlew jacocoTestReport       # Generate coverage
./gradlew build                  # Build deployment package
docker-compose up -d             # Start LocalStack
./gradlew test --info           # Verbose test output
```

## 🤝 Contributing

### **Development Workflow**
1. **Fork** the repository
2. **Create** a feature branch: `git checkout -b feature/amazing-feature`
3. **Write** tests for your changes
4. **Run** the full test suite: `./gradlew test jacocoTestReport`
5. **Ensure** coverage targets are met (80%+ line coverage)
6. **Commit** with descriptive messages
7. **Push** to your branch: `git push origin feature/amazing-feature`
8. **Open** a Pull Request

### **Code Standards**
- **Java Code Style**: Google Java Style Guide
- **Test Naming**: `methodName_scenario_expectedBehavior`
- **Commit Messages**: Conventional Commits format
- **Documentation**: Update relevant guides for new features

### **Pull Request Requirements**
- ✅ All tests pass
- ✅ Coverage targets met (80%+ line, 75%+ branch)
- ✅ No SonarQube critical issues
- ✅ Documentation updated
- ✅ CHANGELOG.md updated

## 📄 License

This project is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.

---

## 🎉 **Ready to Get Started?**

1. **📖 Read the [Testing Guide](docs/TESTING_GUIDE.md)** to understand the testing philosophy
2. **🔴 Explore [Redis Integration](docs/REDIS_ELASTICACHE_GUIDE.md)** for caching concepts
3. **📈 Check [Coverage Analysis](docs/JACOCO_COVERAGE_GUIDE.md)** for quality metrics
4. **🚀 Follow the [Quick Start](#-quick-start)** to run your first tests

**Questions?** Open an issue or check the comprehensive documentation in the `docs/` directory!

---

*🤖 This project was built with [Claude Code](https://claude.ai/code) - demonstrating modern Java development practices, comprehensive testing strategies, and production-ready AWS serverless architecture.*