# Supplier Classification Microservice

## Overview

This Spring Boot microservice replicates and enhances the functionality of the Python-based Supplier Classification Module. It provides a comprehensive REST API for supplier data enrichment, matching, classification, and reporting using Google Search API, OpenAI GPT models, and advanced text matching algorithms.

## Architecture

### Technology Stack
- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17
- **Database**: PostgreSQL
- **ORM**: Spring Data JPA with Hibernate
- **Migration**: Flyway
- **Cache**: Caffeine
- **API Documentation**: SpringDoc OpenAPI (Swagger)
- **Build Tool**: Maven

### External Integrations
- **Google Custom Search API**: For web enrichment
- **OpenAI API**: For AI-powered classification
- **TF-IDF & Fuzzy Matching**: For database matching

## Features

### 1. **Four-Step Processing Pipeline**

#### Step 1: Google Enrichment
- Searches Google for supplier information
- Extracts company websites, descriptions, and offerings
- Filters blocked domains
- Stores enrichment data in database

#### Step 2: Database Matching
- Matches suppliers against reference database
- Uses multiple algorithms:
  - TF-IDF vectorization
  - Fuzzy string matching
  - Levenshtein distance
- Assigns confidence scores

#### Step 3: AI Classification
- Classifies suppliers using OpenAI GPT models
- Supports both GPT-3.5 and GPT-4
- Maps to predefined taxonomy
- Tracks token usage and costs

#### Step 4: Data Combination
- Combines all processing results
- Generates comprehensive reports
- Exports to multiple formats (Excel, CSV, JSON)

### 2. **Processing Modes**
- **Manual Mode**: Step-by-step execution with control
- **Automatic Mode**: Sequential execution of all steps

### 3. **Database Design**
- **suppliers**: Main supplier records
- **enrichment_data**: Google search results
- **classifications**: AI categorization results
- **match_results**: Database matching outcomes
- **reference_suppliers**: Known supplier database
- **taxonomy**: Category hierarchies
- **processing_batches**: Job tracking
- **api_usage_logs**: Cost tracking

## API Endpoints

### File Upload
```
POST /api/v1/suppliers/upload
Content-Type: multipart/form-data
Parameters:
- file: Excel file (.xlsx, .xls)
- mode: MANUAL or AUTOMATIC
```

### Processing Steps
```
POST /api/v1/suppliers/{batchId}/process/step1  # Google Enrichment
POST /api/v1/suppliers/{batchId}/process/step2  # Database Matching
POST /api/v1/suppliers/{batchId}/process/step3  # AI Classification
POST /api/v1/suppliers/{batchId}/process/step4  # Data Combination
POST /api/v1/suppliers/{batchId}/process/automatic  # Run all steps
```

### Status & Reporting
```
GET /api/v1/suppliers/{batchId}/status  # Get processing status
GET /api/v1/suppliers/{batchId}/download?format=EXCEL  # Download results
GET /api/v1/suppliers/batches  # List all batches
DELETE /api/v1/suppliers/{batchId}  # Cancel processing
```

## Installation & Setup

### Prerequisites
- Java 17+
- PostgreSQL 13+
- Maven 3.8+

### Database Setup
```sql
CREATE DATABASE supplier_classification;
CREATE USER supplier_admin WITH PASSWORD 'supplier_pass';
GRANT ALL PRIVILEGES ON DATABASE supplier_classification TO supplier_admin;
```

### Configuration
Update `application.yml` with your credentials:
```yaml
external:
  google:
    api-key: YOUR_GOOGLE_API_KEY
    cse-id: YOUR_CSE_ID
  openai:
    api-key: YOUR_OPENAI_API_KEY
```

### Running the Application
```bash
# Build
mvn clean package

# Run
java -jar target/supplier-classification-service-1.0.0.jar

# Or using Maven
mvn spring-boot:run
```

### Docker Deployment
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/supplier-classification-service-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

```bash
# Build Docker image
docker build -t supplier-classification-service .

# Run with PostgreSQL
docker-compose up -d
```

## Usage Example

### 1. Upload Supplier File
```bash
curl -X POST http://localhost:8080/api/v1/suppliers/upload \
  -F "file=@suppliers.xlsx" \
  -F "mode=AUTOMATIC"
```

Response:
```json
{
  "batchId": "BATCH_20241223_143052",
  "success": true,
  "message": "File uploaded successfully",
  "totalRecords": 150,
  "fileName": "suppliers.xlsx"
}
```

### 2. Manual Processing
```bash
# Step 1: Enrichment
curl -X POST http://localhost:8080/api/v1/suppliers/BATCH_20241223_143052/process/step1

# Step 2: Matching
curl -X POST http://localhost:8080/api/v1/suppliers/BATCH_20241223_143052/process/step2

# Step 3: Classification (using GPT-4)
curl -X POST http://localhost:8080/api/v1/suppliers/BATCH_20241223_143052/process/step3 \
  -H "Content-Type: application/json" \
  -d '{"useGpt4": true}'

# Step 4: Combination
curl -X POST http://localhost:8080/api/v1/suppliers/BATCH_20241223_143052/process/step4
```

### 3. Check Status
```bash
curl http://localhost:8080/api/v1/suppliers/BATCH_20241223_143052/status
```

### 4. Download Results
```bash
curl -O http://localhost:8080/api/v1/suppliers/BATCH_20241223_143052/download?format=EXCEL
```

## Performance Optimizations

- **Batch Processing**: Processes suppliers in configurable batch sizes
- **Async Operations**: All steps run asynchronously
- **Caching**: Results cached using Caffeine
- **Connection Pooling**: HikariCP for database connections
- **Rate Limiting**: Built-in API rate limiting
- **Retry Logic**: Automatic retry with exponential backoff

## Monitoring & Health

### Health Check
```
GET http://localhost:8080/actuator/health
```

### Metrics
```
GET http://localhost:8080/actuator/metrics
```

### API Documentation
```
http://localhost:8080/swagger-ui.html
```

## Cost Tracking

The system tracks API usage and costs:
- Token usage per model (GPT-3.5, GPT-4)
- Cost calculation based on current pricing
- Per-batch cost reporting

## Security Considerations

- API keys should be stored in environment variables
- Use HTTPS in production
- Implement authentication (OAuth2/JWT)
- Rate limiting per user/API key
- Input validation and sanitization
- SQL injection prevention through parameterized queries

## Database Schema Migration

Flyway handles database migrations automatically. Migration scripts are in:
```
src/main/resources/db/migration/
```

## Error Handling

- Comprehensive error logging
- Graceful degradation on API failures
- Batch failure recovery
- Transaction rollback on errors

## Testing

```bash
# Run unit tests
mvn test

# Run integration tests
mvn verify

# Generate coverage report
mvn jacoco:report
```

## Scaling Considerations

- Horizontal scaling with load balancer
- Database read replicas for matching operations
- Redis for distributed caching
- Message queue for async processing (RabbitMQ/Kafka)
- Kubernetes deployment for container orchestration

## Troubleshooting

### Common Issues

1. **Out of Memory**: Increase heap size
```bash
java -Xmx4g -jar app.jar
```

2. **Database Connection Issues**: Check PostgreSQL connectivity
```bash
psql -h localhost -U supplier_admin -d supplier_classification
```

3. **API Rate Limits**: Adjust rate limiting in configuration

## Contributing

1. Fork the repository
2. Create feature branch
3. Commit changes
4. Push to branch
5. Create Pull Request

## License

MIT License

## Support

For issues and questions, please create a GitHub issue or contact the development team.

## Version History

- **1.0.0** - Initial release with full feature parity with Python version
  - Database storage replacing file system
  - REST API implementation
  - Async processing support
  - Comprehensive error handling
