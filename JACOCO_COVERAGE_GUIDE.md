# JaCoCo Test Coverage Guide

This guide explains how to use JaCoCo for test coverage visualization and analysis in the Java Lambda function project.

## Table of Contents
1. [What is JaCoCo?](#what-is-jacoco)
2. [Coverage Setup](#coverage-setup)
3. [Running Coverage Reports](#running-coverage-reports)
4. [Understanding Coverage Metrics](#understanding-coverage-metrics)
5. [Coverage Report Types](#coverage-report-types)
6. [Interpreting Results](#interpreting-results)
7. [Coverage Rules and Thresholds](#coverage-rules-and-thresholds)
8. [Best Practices](#best-practices)
9. [Troubleshooting](#troubleshooting)

## What is JaCoCo?

**JaCoCo (Java Code Coverage)** is a free code coverage library for Java that creates test reports showing which parts of your code are tested and which are not.

### Key Benefits:
- **Visual Coverage Reports**: HTML reports with line-by-line coverage
- **Multiple Formats**: XML, CSV, and HTML output formats
- **Integration**: Works seamlessly with Gradle and IDEs
- **Threshold Enforcement**: Fail builds if coverage drops below targets
- **Detailed Metrics**: Line, branch, instruction, and method coverage

### Coverage Types:
- **Line Coverage**: Percentage of code lines executed by tests
- **Branch Coverage**: Percentage of conditional branches tested
- **Instruction Coverage**: Percentage of bytecode instructions executed
- **Method Coverage**: Percentage of methods called by tests
- **Class Coverage**: Percentage of classes with at least one method executed

## Coverage Setup

### Gradle Configuration
JaCoCo is configured in `build.gradle`:

```gradle
plugins {
    id 'java'
    id 'application'
    id 'jacoco'  // JaCoCo plugin
}

// JaCoCo Configuration
jacoco {
    toolVersion = "0.8.11"  // Latest JaCoCo version
}

test {
    useJUnitPlatform()
    finalizedBy jacocoTestReport  // Generate report after tests
}

jacocoTestReport {
    dependsOn test
    
    reports {
        xml.required = true   // For CI/CD integration
        csv.required = true   // For data analysis
        html.required = true  // For visual inspection
        html.outputLocation = layout.buildDirectory.dir('reports/jacoco/test/html')
    }
    
    finalizedBy jacocoTestCoverageVerification
}
```

### Coverage Exclusions
Certain classes are excluded from strict coverage requirements:

```gradle
afterEvaluate {
    classDirectories.setFrom(files(classDirectories.files.collect {
        fileTree(dir: it, exclude: [
            '**/KinesisLambdaHandler.class',  // Main handler (integration complexity)
            '**/*$*'                         // Generated inner classes
        ])
    }))
}
```

## Running Coverage Reports

### Command Line Usage

```bash
# Run tests and generate coverage report
./gradlew test jacocoTestReport

# Generate coverage report only (after tests)
./gradlew jacocoTestReport

# Run coverage verification (enforces thresholds)
./gradlew jacocoTestCoverageVerification

# Clean and run full coverage analysis
./gradlew clean test jacocoTestReport
```

### Generated Files Location
After running coverage, files are generated in:

```
build/
├── reports/
│   └── jacoco/
│       └── test/
│           ├── html/
│           │   ├── index.html        # Main coverage report
│           │   ├── com.example/      # Package-level reports
│           │   └── jacoco-sessions.html
│           ├── jacocoTestReport.xml  # XML format (CI/CD)
│           └── jacocoTestReport.csv  # CSV format (data analysis)
└── jacoco/
    └── test.exec                     # Raw coverage data
```

## Understanding Coverage Metrics

### Coverage Percentages
JaCoCo provides several coverage metrics:

#### Line Coverage
```
Total Lines: 150
Covered Lines: 135
Coverage: 90%
```
- **Green lines**: Executed by tests
- **Red lines**: Not executed by tests
- **Yellow lines**: Partially covered (branches)

#### Branch Coverage
```java
if (condition) {          // Branch point
    doSomething();        // Branch 1
} else {
    doSomethingElse();    // Branch 2
}
```
- **100% Branch Coverage**: Both branches tested
- **50% Branch Coverage**: Only one branch tested

#### Method Coverage
- **Covered**: Method called at least once during tests
- **Uncovered**: Method never called during tests

### Coverage Quality Levels
- **90-100%**: Excellent coverage
- **80-89%**: Good coverage
- **70-79%**: Acceptable coverage
- **Below 70%**: Needs improvement

## Coverage Report Types

### 1. HTML Reports
**Location**: `build/reports/jacoco/test/html/index.html`

**Features**:
- Visual line-by-line coverage
- Sortable package and class views
- Clickable drill-down navigation
- Color-coded coverage indicators

**How to View**:
```bash
# Generate and open report
./gradlew jacocoTestReport
open build/reports/jacoco/test/html/index.html
```

### 2. XML Reports
**Location**: `build/reports/jacoco/test/jacocoTestReport.xml`

**Uses**:
- CI/CD pipeline integration
- SonarQube analysis
- Automated coverage tracking

**Sample XML Structure**:
```xml
<report name="kinesis-lambda-processor">
  <package name="com/example">
    <class name="com/example/DataTransformer">
      <method name="transformRecords" line="45" coverage="0.95"/>
    </class>
  </package>
</report>
```

### 3. CSV Reports
**Location**: `build/reports/jacoco/test/jacocoTestReport.csv`

**Uses**:
- Data analysis and trending
- Custom reporting tools
- Coverage metrics tracking

**Sample CSV Format**:
```csv
GROUP,PACKAGE,CLASS,INSTRUCTION_MISSED,INSTRUCTION_COVERED,LINE_MISSED,LINE_COVERED
kinesis-lambda-processor,com.example,DataTransformer,5,95,2,48
```

## Interpreting Results

### HTML Report Navigation

#### 1. Overview Page (`index.html`)
```
Package               Line Coverage    Branch Coverage    Method Coverage
com.example           89% (120/135)    78% (14/18)       95% (19/20)
```

#### 2. Package View (`com.example/index.html`)
```
Class                 Line Coverage    Branch Coverage    Complexity
DataTransformer       95% (48/50)      85% (11/13)       15
RedisService         85% (68/80)      75% (12/16)       25
KinesisLambdaHandler  70% (28/40)      60% (6/10)        18
```

#### 3. Class View (`com.example/DataTransformer.html`)
Shows line-by-line coverage with color coding:
- **Green background**: Line covered by tests
- **Red background**: Line not covered by tests
- **Yellow background**: Partial branch coverage
- **Gray background**: Non-executable lines (comments, braces)

### Coverage Indicators

#### Line Coverage Colors
```java
public String transform(String input) {     // Green: covered
    if (input == null) {                    // Yellow: partial branch
        return "";                          // Red: not covered
    }
    return input.toUpperCase();             // Green: covered
}
```

#### Branch Coverage Details
```
Missed Branches: 1 of 4
- if (input == null): both branches covered ✓
- if (input.isEmpty()): only true branch covered ✗
```

## Coverage Rules and Thresholds

### Project-Level Rules
```gradle
violationRules {
    rule {
        // Overall project minimums
        limit {
            counter = 'LINE'
            value = 'COVEREDRATIO'
            minimum = 0.80  // 80% line coverage
        }
        limit {
            counter = 'BRANCH'
            value = 'COVEREDRATIO'
            minimum = 0.75  // 75% branch coverage
        }
    }
}
```

### Class-Level Rules
```gradle
rule {
    element = 'CLASS'
    excludes = ['com.example.KinesisLambdaHandler']
    
    limit {
        counter = 'LINE'
        value = 'COVEREDRATIO'
        minimum = 0.85  // 85% for individual classes
    }
}
```

### Method-Level Rules
```gradle
rule {
    element = 'METHOD'
    includes = [
        'com.example.DataTransformer.*',
        'com.example.RedisService.*'
    ]
    
    limit {
        counter = 'LINE'
        value = 'COVEREDRATIO'
        minimum = 0.90  // 90% for critical methods
    }
}
```

### Threshold Violation Handling
When coverage falls below thresholds:
```
> Task :jacocoTestCoverageVerification FAILED

Rule violated for bundle kinesis-lambda-processor: 
lines covered ratio is 0.75, but expected minimum is 0.80

BUILD FAILED in 15s
```

## Best Practices

### 1. Aim for Meaningful Coverage
```java
// Good: Test actual business logic
@Test
void shouldTransformDataCorrectly() {
    String result = transformer.transform(inputData);
    assertThat(result).contains("expected_value");
}

// Avoid: Testing just for coverage numbers
@Test
void shouldCallMethod() {
    transformer.someMethod(); // No assertions
}
```

### 2. Focus on Critical Paths
- **High Priority**: Business logic, data transformation, error handling
- **Medium Priority**: Configuration, validation, utilities
- **Low Priority**: Getters/setters, simple constructors

### 3. Use Coverage to Find Missing Tests
```java
// Coverage report shows this line is never tested
if (criticalCondition) {
    handleCriticalCase();  // RED: Not covered
}

// Add test for this scenario
@Test
void shouldHandleCriticalCondition() {
    // Test the critical case
}
```

### 4. Don't Ignore Branch Coverage
```java
public String process(String input) {
    if (input == null) {          // Test both branches
        return DEFAULT_VALUE;     // Need test for null case
    }
    return input.trim();          // Need test for non-null case
}
```

### 5. Regular Coverage Monitoring
```bash
# Add to CI/CD pipeline
./gradlew test jacocoTestReport jacocoTestCoverageVerification

# Fail build if coverage drops
if [ $? -ne 0 ]; then
    echo "Coverage threshold not met"
    exit 1
fi
```

### 6. Exclude Appropriately
Exclude from coverage requirements:
- Main methods and application entry points
- Configuration classes
- Data transfer objects (DTOs/POJOs)
- Generated code
- Third-party integrations (test separately)

## Troubleshooting

### Common Issues

#### 1. No Coverage Data Generated
**Problem**: `test.exec` file is empty or missing

**Solution**:
```bash
# Ensure tests run before coverage
./gradlew clean test jacocoTestReport

# Check test execution
./gradlew test --info
```

#### 2. HTML Report Not Generated
**Problem**: Reports directory is empty

**Solution**:
```gradle
// Ensure HTML report is enabled
reports {
    html.required = true
    html.outputLocation = layout.buildDirectory.dir('reports/jacoco/test/html')
}
```

#### 3. Coverage Verification Fails
**Problem**: Build fails due to low coverage

**Options**:
```gradle
// Option 1: Lower thresholds temporarily
minimum = 0.70  // Reduced from 0.80

// Option 2: Exclude problematic classes
excludes = ['com.example.ProblematicClass']

// Option 3: Disable verification temporarily
// jacocoTestCoverageVerification.enabled = false
```

#### 4. IDE Integration Issues
**Problem**: Coverage not showing in IDE

**Solution**:
- IntelliJ IDEA: Import Gradle project, run "Run with Coverage"
- Eclipse: Install EclEmma plugin, refresh project
- VS Code: Use Java Test Runner extension

### Performance Considerations

#### Large Projects
```gradle
// Parallel test execution
test {
    maxParallelForks = Runtime.runtime.availableProcessors()
}

// Exclude slow integration tests from coverage
test {
    exclude '**/*IntegrationTest.class'
}
```

#### Memory Issues
```gradle
// Increase memory for coverage analysis
test {
    jvmArgs = ['-Xmx2g', '-Xms1g']
}
```

## Integration with CI/CD

### GitHub Actions Example
```yaml
name: Test Coverage

on: [push, pull_request]

jobs:
  coverage:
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
      with:
        file: build/reports/jacoco/test/jacocoTestReport.xml
```

### SonarQube Integration
```gradle
plugins {
    id "org.sonarqube" version "4.0.0.2929"
}

sonarqube {
    properties {
        property "sonar.coverage.jacoco.xmlReportPaths", 
                 "build/reports/jacoco/test/jacocoTestReport.xml"
    }
}
```

## Conclusion

JaCoCo provides comprehensive test coverage analysis for Java projects. Key takeaways:

1. **Meaningful Coverage**: Focus on testing business logic, not achieving 100% for the sake of metrics
2. **Multiple Perspectives**: Use line, branch, and method coverage together
3. **Visual Analysis**: HTML reports help identify untested code paths
4. **Threshold Management**: Set realistic, achievable coverage targets
5. **Continuous Monitoring**: Integrate coverage checks into your CI/CD pipeline
6. **Quality Over Quantity**: Well-written tests that cover critical paths are more valuable than many shallow tests

The current project is configured with:
- **80% line coverage** minimum overall
- **75% branch coverage** minimum overall  
- **85% line coverage** for individual classes
- **90% line coverage** for critical business logic methods

Use `./gradlew test jacocoTestReport` to generate your coverage reports and start analyzing your test quality!