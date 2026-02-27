# Resolver DB Service

Generic microservice to resolve field values from any database. Part of the Option 2a resolver architecture where this service handles all DB-based domain resolutions.

## Overview

This service provides a generic database resolver that can be used for any domain configured to use the DB resolver type. It supports multiple databases and flexible query execution.

## Features

- **Generic Field Resolution** - Resolve any field from any database-configured domain
- **Multiple Database Support** - H2, MySQL, PostgreSQL, and other JDBC-compatible databases
- **Custom Query Support** - Allow custom SQL queries for complex resolutions
- **Dynamic Domain Mapping** - Work with any domain registered in the Domain Registry
- **Error Handling** - Graceful handling of database errors

## Configuration

### Database Setup

#### H2 (In-Memory, for testing)
Default configuration in `application.yml`:
```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb
    driver-class-name: org.h2.Driver
    username: sa
    password:
```

#### MySQL
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/resolver_db
    driver-class-name: com.mysql.cj.jdbc.Driver
    username: root
    password: your-password
```

#### PostgreSQL
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/resolver_db
    driver-class-name: org.postgresql.Driver
    username: postgres
    password: your-password
```

## API Endpoints

### Resolve Field for Domain

```
POST /resolve/{domain}
Content-Type: application/json

{
  "resKey": "COLUMN_NAME",
  "resourceId": "primary_key_value",
  "tableName": "table_name",  // Optional: defaults to {domain}_data
  "query": "custom sql query"  // Optional: use custom query instead of building one
}
```

**Example Request:**
```bash
curl -X POST http://localhost:8088/resolve/claims \
  -H "Content-Type: application/json" \
  -d '{
    "resKey": "CLAIM_AMOUNT",
    "resourceId": "CLM-001",
    "tableName": "claims_master"
  }'
```

**Response (200 OK):**
```json
{
  "success": true,
  "message": "Field resolved successfully",
  "resKey": "CLAIM_AMOUNT",
  "value": "5000.00"
}
```

**Response (400 Bad Request - Missing field):**
```json
{
  "success": false,
  "message": "Field CLAIM_AMOUNT not found for resource CLM-001",
  "resKey": "CLAIM_AMOUNT",
  "value": null
}
```

### Health Check

```
GET /resolve/health
```

**Response:**
```
DB Resolver Service is up and running
```

## Request Parameters

| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| resKey | String | Yes | Column name to resolve (field key) |
| resourceId | String | Yes | Primary key or identifier for the record |
| tableName | String | No | Table name (defaults to `{domain}_data`) |
| query | String | No | Custom SQL query (overrides default table-based query) |

## Query Building Logic

### Default Query (No custom query provided)
```sql
SELECT {resKey} FROM {tableName} WHERE id = {resourceId}
```

**Example:**
- Domain: `claims`
- resKey: `CLAIM_AMOUNT`
- resourceId: `CLM-001`
- tableName: `claims_data` (default)

Generated query:
```sql
SELECT CLAIM_AMOUNT FROM claims_data WHERE id = 'CLM-001'
```

### Custom Query
If a custom query is provided, it's executed as-is with the resourceId as a parameter:
```sql
SELECT claim_amount FROM claims_master 
WHERE claim_id = ? AND status = 'APPROVED'
```

## Database Schema Requirements

For default query execution, your database must have the following structure:

### Generic Schema
```sql
CREATE TABLE {domain}_data (
  id VARCHAR(255) PRIMARY KEY,
  {resKey} VARCHAR(255),
  ... other columns
);
```

### Example: Claims Table
```sql
CREATE TABLE claims_data (
  id VARCHAR(255) PRIMARY KEY,
  CLAIM_NUMBER VARCHAR(50),
  CLAIM_AMOUNT DECIMAL(10, 2),
  STATUS VARCHAR(20),
  CLAIMANT_NAME VARCHAR(100),
  created_at TIMESTAMP
);
```

### Example: Product Table
```sql
CREATE TABLE products_data (
  id VARCHAR(255) PRIMARY KEY,
  PRODUCT_NAME VARCHAR(100),
  PRICE DECIMAL(10, 2),
  STOCK INT,
  CATEGORY VARCHAR(50)
);
```

## Integration with Domain Registry (SAL)

### Step 1: Register Domain with SAL

```bash
curl -X POST http://localhost:8080/api/domains/register \
  -H "Content-Type: application/json" \
  -d '{
    "domain": "claims",
    "resolverType": "DB",
    "endpoint": "http://localhost:8088",
    "config": {
      "database": "claims_db",
      "tableName": "claims_master"
    },
    "active": true
  }'
```

### Step 2: Create Table in Database
```sql
CREATE TABLE claims_master (
  id VARCHAR(255) PRIMARY KEY,
  CLAIM_NUMBER VARCHAR(50),
  CLAIM_AMOUNT DECIMAL(10, 2),
  STATUS VARCHAR(20)
);
```

### Step 3: Use SAL to Resolve

```bash
curl -X POST http://localhost:8080/resolve \
  -H "Content-Type: application/json" \
  -d '{
    "domain": "claims",
    "fields": [
      {
        "name": "CLM-001",
        "resKey": "CLAIM_AMOUNT"
      }
    ]
  }'
```

SAL will automatically route to this DB resolver service at port 8088.

## Running the Service

### Build
```bash
mvn clean package
```

### Run
```bash
java -jar target/db-resolver-service-1.0.0.jar
```

Or with Maven:
```bash
mvn spring-boot:run
```

### With Custom Database
```bash
java -jar target/db-resolver-service-1.0.0.jar \
  --spring.datasource.url=jdbc:mysql://prod-db:3306/resolver \
  --spring.datasource.username=dbuser \
  --spring.datasource.password=dbpass
```

## Performance Considerations

1. **Database Connection Pooling** - Spring Boot automatically configures HikariCP
2. **Query Optimization** - Ensure proper indexes on `id` column in all resolver tables
3. **Caching** - Consider caching frequently resolved fields in SAL layer
4. **Query Timeout** - Configure via `spring.datasource.hikari.connection-timeout`

### Example Performance Tuning

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
```

## Error Handling

### Scenarios

| Scenario | HTTP Status | Message |
|----------|------------|---------|
| ResKey not provided | 400 | "ResKey cannot be empty" |
| ResourceId not provided | 400 | "ResourceId cannot be empty" |
| Database not configured | 500 | "Database not configured" |
| No result found | 200 | success: false, "Field X not found" |
| Query execution error | 500 | "Error resolving field: [exception]" |

## Testing

### Test with H2 Console
When using H2 in-memory database:
```
http://localhost:8088/h2-console
```

JDBC URL: `jdbc:h2:mem:testdb`
Username: `sa`
Password: (empty)

### Sample Test Data
```sql
CREATE TABLE claims_data (
  id VARCHAR(255) PRIMARY KEY,
  CLAIM_AMOUNT VARCHAR(50),
  STATUS VARCHAR(20)
);

INSERT INTO claims_data VALUES ('CLM-001', '5000.00', 'APPROVED');
INSERT INTO claims_data VALUES ('CLM-002', '3500.00', 'PENDING');
```

### Test Request
```bash
curl -X POST http://localhost:8088/resolve/claims \
  -H "Content-Type: application/json" \
  -d '{
    "resKey": "CLAIM_AMOUNT",
    "resourceId": "CLM-001"
  }'
```

## Limitations & Future Enhancements

### Current Limitations
- Single database connection per service instance
- No built-in caching
- Limited query validation
- No transaction support for complex queries

### Future Enhancements
1. **Multiple Database Support** - Route to different databases by domain
2. **Query Caching** - Cache frequently resolved fields
3. **Prepared Statements** - Use PreparedStatement for all queries
4. **Metrics** - Add performance metrics per domain
5. **Circuit Breaker** - Handle database downtime gracefully

## Troubleshooting

### Issue: No database configured
**Solution:** Ensure `application.yml` has proper datasource configuration

### Issue: Table not found error
**Solution:** Verify table exists with correct name (`{domain}_data` convention or custom `tableName`)

### Issue: Connection timeout
**Solution:** Increase `connection-timeout` in Hikari config or check database availability

## Related Services

- **SAL (Source Abstraction Layer)** - Routes requests based on domain registry
- **Policy Resolver (SOAP)** - Handles SOAP-based domain resolutions
- **Customer Resolver (REST)** - Handles REST-based domain resolutions

## License

Same as parent project
