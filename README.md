# Kinesis Lambda Data Processor

Java Lambda function that processes data from Amazon Kinesis, transforms it, and stores the results in Amazon S3.

## Features

- Processes Kinesis stream records
- Adds row numbers and processing timestamps to data
- Converts data to CSV format
- Uploads processed data to S3

## Prerequisites

- Java 21
- Gradle
- AWS CLI configured
- S3 bucket for output

## Environment Variables

Set the following environment variable in your Lambda function:

- `S3_BUCKET`: The name of the S3 bucket where processed files will be stored

## Building

```bash
./gradlew build
```

## Deployment

1. Build the JAR file:
   ```bash
   ./gradlew build
   ```

2. Upload the JAR file (`build/libs/kinesis-lambda-processor-1.0.0.jar`) to AWS Lambda

3. Set the handler to: `com.example.KinesisLambdaHandler`

4. Configure the Kinesis trigger for your Lambda function

## Sample Data

The project includes `sample-data.csv` with fruit and color data for testing.

## Architecture

1. Kinesis sends records to Lambda
2. Lambda decodes base64 data and parses JSON
3. Adds row numbers and processing timestamps
4. Converts to CSV format
5. Uploads to S3 with timestamped path structure