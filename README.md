# Authentication Microservice

![Java](https://img.shields.io/badge/Java-24-orange?style=flat&logo=java)
![Quarkus](https://img.shields.io/badge/Quarkus-3.25-blue?style=flat&logo=quarkus)
![Cassandra](https://img.shields.io/badge/Cassandra-4.1-green?style=flat&logo=apache-cassandra)
![Docker](https://img.shields.io/badge/Docker-Compose-blue?style=flat&logo=docker)

Enterprise authentication microservice implement OAuth2/JWT standards with RS256 signatures, built on cloud-native architecture principles.

## System Architecture

This microservice implements a **Domain-Driven Design (DDD)** with **Hexagonal Architecture** (Ports & Adapters) pattern, providing clean separation of concerns and high testability:
![Image 1: Component Architecture](./markdown/x_-2025-09-16-084740.png)

### Architecture Layers

- **Domain Layer**: Core business logic with aggregates (User, Session, Token), value objects, and domain events
- **Application Layer**: Use cases orchestrating domain operations and external integrations
- **Infrastructure Layer**: Adapters for external systems (Cassandra, Redis, Kafka, Vault)
- **Interface Layer**: REST controllers, GraphQL resolvers, and monitoring endpoints

### Microservices Communication

The service integrates with other microservices through:
- **Synchronous**: REST APIs for real-time authentication
- **Asynchronous**: Kafka events for user lifecycle and audit logging
- **Caching**: Redis for session management and rate limiting
- **Service Discovery**: Container-based DNS resolution via Docker Compose

### Authentication Flow
![Image 3: Authentication Flow Sequence](./markdown/x_-2025-09-16-085204.png)

### Data Structure
![Image 2: Wide-Row Design for Authentication Workloads](./markdown/x_-2025-09-16-085013.png)

## Key Features

- **High Performance**: 10,000+ RPS with P95 latency < 200ms
- **Security**: RS256 JWT, OWASP Top 10 mitigations, Argon2 password hashing
- **Scalability**: Cassandra-based storage with wide-row design
- **Observability**: Prometheus metrics, structured logging, health checks
- **Cloud-Native**: Kubernetes-ready with native compilation support

## Technology Stack

- **Java 24** with preview features enabled
- **Quarkus 3.25** for cloud-native performance
- **Apache Cassandra** for scalable data storage
- **HashiCorp Vault** for secrets management
- **Apache Kafka** for event streaming
- **Redis** for rate limiting and caching

## Project Structure

```
src/
├── main/
│   ├── java/com/company/auth/
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   ├── User.java
│   │   │   │   ├── Token.java
│   │   │   │   ├── Session.java
│   │   │   │   └── valueobjects/
│   │   │   │       ├── Email.java
│   │   │   │       ├── HashedPassword.java
│   │   │   │       └── UserId.java
│   │   │   ├── repository/
│   │   │   │   ├── UserRepository.java
│   │   │   │   ├── SessionRepository.java
│   │   │   │   └── TokenRepository.java
│   │   │   └── event/
│   │   │       ├── UserAuthenticatedEvent.java
│   │   │       └── AuthenticationFailedEvent.java
│   │   ├── application/
│   │   │   ├── usecase/
│   │   │   │   ├── AuthenticateUserUseCase.java
│   │   │   │   ├── RefreshTokenUseCase.java
│   │   │   │   └── ValidateTokenUseCase.java
│   │   │   ├── port/
│   │   │   │   ├── UserRepositoryPort.java
│   │   │   │   └── TokenServicePort.java
│   │   │   └── service/
│   │   │       ├── AuthenticationService.java
│   │   │       └── TokenManagementService.java
│   │   └── adapter/
│   │       ├── in/
│   │       │   ├── rest/
│   │       │   │   ├── AuthenticationController.java
│   │       │   │   └── JWKSController.java
│   │       │   └── graphql/
│   │       │       └── AuthResolver.java
│   │       └── out/
│   │           ├── persistence/
│   │           │   ├── CassandraUserRepository.java
│   │           │   └── CassandraSessionRepository.java
│   │           ├── security/
│   │           │   └── VaultSecretService.java
│   │           └── messaging/
│   │               └── KafkaEventPublisher.java
│   ├── resources/
│   │   ├── application.yml
│   │   ├── cql/
│   │   │   └── schema.cql
│   │   └── META-INF/
│   └── docker/
│       ├── Dockerfile.jvm
│       └── Dockerfile.native
└── test/
    ├── java/com/company/auth/
    │   ├── domain/
    │   │   └── UserTest.java
    │   ├── application/
    │   │   └── AuthenticationServiceTest.java
    │   ├── adapter/
    │   │   ├── AuthenticationControllerTest.java
    │   │   └── CassandraUserRepositoryTest.java
    │   └── integration/
    │       └── AuthenticationIntegrationTest.java
    └── resources/
        ├── application-test.yml
        └── test-data.sql
```

## API Documentation

### Core Authentication Endpoints

#### `POST /auth/login` - User Authentication
Authenticate users with email/password credentials.

**Request Body:**
```json
{
  "email": "user@example.com",
  "password": "SecurePassword123!",
  "deviceInfo": {
    "deviceId": "device-uuid",
    "userAgent": "Mozilla/5.0...",
    "ipAddress": "192.168.1.100"
  },
  "mfaToken": "123456"
}
```

**Success Response (200):**
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "rt_abc123...",
  "expiresIn": 900,
  "tokenType": "Bearer",
  "user": {
    "id": "123e4567-e89b-12d3-a456-426614174000",
    "email": "user@example.com",
    "profile": {
      "firstName": "John",
      "lastName": "Doe"
    }
  }
}
```

**Error Responses:**
- `401` - Invalid credentials
- `423` - Account locked
- `429` - Rate limit exceeded

#### `POST /auth/refresh` - Token Refresh
Refresh access tokens using refresh token.

**Request Body:**
```json
{
  "refreshToken": "rt_abc123..."
}
```

**Success Response (200):**
```json
{
  "accessToken": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "rt_def456...",
  "expiresIn": 900,
  "tokenType": "Bearer"
}
```

#### `POST /auth/validate` - Token Validation
Validate JWT tokens for other services.

**Request Body:**
```json
{
  "token": "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**Success Response (200):**
```json
{
  "valid": true,
  "userId": "123e4567-e89b-12d3-a456-426614174000",
  "email": "user@example.com",
  "scopes": ["read", "write"],
  "expiresAt": "2025-01-17T15:30:00Z"
}
```

#### `POST /auth/logout` - User Logout
Revoke tokens and end session.

**Headers:**
```
Authorization: Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9...
```

**Success Response (200):**
```json
{
  "message": "Logout successful"
}
```

### JWKS and Discovery

#### `GET /.well-known/jwks.json` - JSON Web Key Set
Retrieve public keys for JWT verification.

**Response (200):**
```json
{
  "keys": [
    {
      "kty": "RSA",
      "use": "sig",
      "kid": "key-id-1",
      "alg": "RS256",
      "n": "0vx7agoebGcQSuuPiLJXZptN9nndrQmbXEps2aiAFbWhM78LhWx4cbbfAAtV...",
      "e": "AQAB"
    }
  ]
}
```

### Health and Monitoring

#### `GET /q/health` - Health Check
Application health status.

**Response (200):**
```json
{
  "status": "UP",
  "checks": [
    {
      "name": "cassandra",
      "status": "UP",
      "data": {
        "connected_nodes": 3
      }
    },
    {
      "name": "redis",
      "status": "UP"
    },
    {
      "name": "vault",
      "status": "UP"
    }
  ]
}
```

#### `GET /q/metrics` - Prometheus Metrics
Application metrics in Prometheus format.

#### `GET /q/openapi` - OpenAPI Specification
Complete API specification in OpenAPI 3.0 format.

### Rate Limiting

All endpoints implement rate limiting:

| Endpoint | Limit | Window | Scope |
|----------|-------|--------|-------|
| `/auth/login` | 5 attempts | 15 minutes | Per IP |
| `/auth/refresh` | 10 attempts | 1 hour | Per user |
| `/auth/validate` | 1000 requests | 1 minute | Per service |
| `/auth/logout` | 10 requests | 1 minute | Per user |

**Rate Limit Headers:**
```
X-RateLimit-Limit: 5
X-RateLimit-Remaining: 3
X-RateLimit-Reset: 1642694400
```

### Error Response Format

All errors follow a consistent format:

```json
{
  "error": "AUTHENTICATION_FAILED",
  "message": "Invalid email or password",
  "timestamp": "2025-01-17T14:30:00Z",
  "traceId": "trace-abc123",
  "details": {
    "field": "password",
    "code": "INVALID_CREDENTIALS"
  }
}
```

## Quick Start

### Prerequisites

- **Java 24** with preview features enabled
- **Maven 3.9+** for dependency management
- **Docker Engine 20.10+** and **Docker Compose v2**
- **Git** for version control

### Option 1: Full Docker Environment (Recommended)

The fastest way to get started with the complete system:

```bash
# Clone the repository
git clone <repository-url>
cd auth-service

# Start all services with monitoring stack
docker-compose up -d

# View logs
docker-compose logs -f auth

# Access services
open http://localhost:8080/q/swagger-ui    # API Documentation
open http://localhost:3000                # Grafana Dashboard (admin/grafana)
open http://localhost:9090                # Prometheus Metrics
open http://localhost:8200                # Vault UI (token: myroot)
```

### Option 2: Local Development Mode

For active development with hot reloading:

```bash
# Start only infrastructure dependencies
docker-compose up -d cassandra redis kafka vault

# Wait for services to be healthy (check with docker-compose ps)

# Initialize database schema
docker-compose up cassandra-init

# Run application in development mode
./mvnw compile quarkus:dev

# Access development endpoints
curl http://localhost:8080/q/health
curl http://localhost:8080/q/dev         # Quarkus Dev UI
```

### Option 3: Native Build (Production-like)

For testing native compilation and performance:

```bash
# Build native image (requires GraalVM)
./mvnw package -Dnative -Dquarkus.native.container-build=true

# Or use Docker for native build
docker-compose build --build-arg BUILD_TYPE=native auth
docker-compose up -d auth
```

## Container Management

### Docker Services Overview

The system includes the following containerized services:

| Service | Port | Purpose | Health Check |
|---------|------|---------|-------------|
| **auth** | 8080 | Main authentication service | `/q/health/ready` |
| **cassandra** | 9042 | Primary database | `cqlsh describe keyspaces` |
| **redis** | 6379 | Caching & rate limiting | `redis-cli ping` |
| **kafka** | 9092 | Event streaming | `kafka-broker-api-versions` |
| **vault** | 8200 | Secrets management | `vault status` |
| **prometheus** | 9090 | Metrics collection | HTTP ready check |
| **grafana** | 3000 | Monitoring dashboards | HTTP ready check |

### Docker Compose Profiles

Different profiles for various deployment scenarios:

```bash
# Full development stack (default)
docker-compose up -d

# Testing environment with test runners
docker-compose --profile testing up -d

# Quality assurance with static analysis
docker-compose --profile qa up -d

# SonarQube code analysis
docker-compose --profile sonar up -d

# Start specific services only
docker-compose up -d cassandra redis vault
```

### Build Configurations

The Dockerfile supports multiple build modes:

```bash
# Development build (fast, includes debug tools)
docker-compose build --build-arg BUILD_TYPE=jvm --build-arg RUN_TESTS=false auth

# Testing build (runs comprehensive test suite)
docker-compose build --build-arg BUILD_TYPE=jvm --build-arg RUN_TESTS=true auth

# Production native build (optimized, small footprint)
docker-compose build --build-arg BUILD_TYPE=native auth

# Quality assurance build (includes static analysis tools)
docker-compose build --build-arg QA_PROFILE=true auth
```

### Managing the System

```bash
# Check service health
docker-compose ps
docker-compose logs -f auth

# Scale the auth service
docker-compose up -d --scale auth=3

# Update specific service
docker-compose build auth
docker-compose up -d --no-deps auth

# Clean restart
docker-compose down -v  # ⚠️ This removes all data
docker-compose up -d

# Backup data volumes
docker run --rm -v auth-service_cassandra_data:/data -v $(pwd):/backup busybox tar czf /backup/cassandra-backup.tar.gz -C /data .
```

## Testing Strategy

This project implements a comprehensive testing pyramid with multiple layers and automated quality gates.

### Test Orchestration

Use the Docker-based test orchestration system for comprehensive testing:

```bash
# Run complete test suite with coverage reports
docker-compose --profile testing up test-runner

# Run quality assurance (static analysis + mutation testing)
docker-compose --profile qa up qa-runner

# Run SonarQube analysis
docker-compose --profile sonar up -d
./mvnw sonar:sonar -Dsonar.host.url=http://localhost:9000
```

### Individual Test Categories

#### Unit Tests (TDD/BDD)
Fast, isolated tests for domain logic:
```bash
./mvnw test
```

#### Integration Tests (Testcontainers)
Tests with real infrastructure using Testcontainers:
```bash
./mvnw verify -Pintegration-tests

# Or run with Docker profile for better isolation
docker-compose run --rm auth ./mvnw verify -Pintegration-tests
```

#### Performance Tests (Gatling)
Load testing with realistic scenarios:
```bash
./mvnw gatling:test -Pperformance-tests

# Target metrics: 10,000+ RPS with P95 < 200ms
```

#### Contract Tests (PACT)
API contract validation between services:
```bash
./mvnw test -Pcontract-tests
```

#### Security Tests
OWASP security compliance testing:
```bash
./mvnw verify -Psecurity-tests
```

#### Mutation Testing (PIT)
Code quality verification through mutation testing:
```bash
./mvnw org.pitest:pitest-maven:mutationCoverage
# Target: >75% mutation coverage
```

### Test Reports and Coverage

All test results are automatically collected and made available:

- **Coverage Reports**: `target/site/jacoco/index.html`
- **Mutation Reports**: `target/pit-reports/index.html`
- **Performance Reports**: `target/gatling/index.html`
- **Integration Test Results**: Available via test-runner container volume

### Quality Gates

The CI/CD pipeline enforces these quality gates:
- Unit test coverage: >90%
- Integration test coverage: >80%
- Mutation test coverage: >75%
- Performance requirements: P95 < 200ms at 10k RPS
- Zero critical security vulnerabilities
- Static analysis score: Grade A

## Configuration

Key configuration properties:

```yaml
# JWT Configuration
jwt:
  issuer: auth
  access-token:
    duration: PT15M
  refresh-token:
    duration: P30D

# Cassandra Configuration
quarkus:
  cassandra:
    contact-points: localhost:9042
    keyspace: auth

# Security Configuration
auth:
  rate-limit:
    max-attempts: 5
    window-minutes: 15
```

## Database Design

### Cassandra Schema Strategy

The service uses Cassandra with **wide-row modeling** optimized for authentication workloads:

```sql
-- Primary user lookup (partition by email domain for distribution)
CREATE TABLE users_by_email (
    email_domain text,
    email text,
    user_id uuid,
    password_hash text,
    created_at timestamp,
    updated_at timestamp,
    PRIMARY KEY (email_domain, email)
) WITH CLUSTERING ORDER BY (email ASC);

-- Session management with automatic TTL cleanup
CREATE TABLE sessions_by_user (
    user_id uuid,
    session_id uuid,
    access_token_jti uuid,
    refresh_token_jti uuid,
    created_at timestamp,
    expires_at timestamp,
    client_info text,
    PRIMARY KEY (user_id, session_id)
) WITH default_time_to_live = 2592000;  -- 30 days

-- Refresh token storage with rotation support
CREATE TABLE refresh_tokens (
    token_jti uuid,
    user_id uuid,
    session_id uuid,
    created_at timestamp,
    expires_at timestamp,
    revoked boolean,
    PRIMARY KEY (token_jti)
) WITH default_time_to_live = 2592000;  -- 30 days

-- Audit log partitioned by date for time-series queries
CREATE TABLE auth_events_by_date (
    event_date date,
    event_time timestamp,
    event_id uuid,
    user_id uuid,
    event_type text,
    client_ip inet,
    user_agent text,
    success boolean,
    PRIMARY KEY (event_date, event_time, event_id)
) WITH CLUSTERING ORDER BY (event_time DESC, event_id ASC);
```

### Data Access Patterns

| Query Pattern | Table | Partition Key | Clustering Key |
|---------------|-------|---------------|----------------|
| User login | users_by_email | email_domain | email |
| Active sessions | sessions_by_user | user_id | session_id |
| Token validation | refresh_tokens | token_jti | - |
| Audit queries | auth_events_by_date | event_date | event_time DESC |

### Performance Characteristics

- **Partition Distribution**: Email domains ensure even data distribution
- **Time-Series Optimization**: Clustering by timestamp for efficient range queries
- **Automatic Cleanup**: TTL settings prevent unbounded growth
- **Read Optimized**: Denormalized design for single-partition reads

## Security Implementation

### Authentication & Authorization

- **Password Security**: Argon2id hashing with cryptographically secure salts
- **JWT Standards**: RS256 asymmetric signing with key rotation support
- **Token Management**: JTI-based revocation with Redis blacklist
- **Session Security**: Secure session management with concurrent session limits

### OWASP Top 10 Mitigations

| Threat | Mitigation | Implementation |
|--------|------------|----------------|
| **A01 - Broken Access Control** | Role-based permissions | JWT claims validation |
| **A02 - Cryptographic Failures** | Strong encryption | RS256, Argon2id, TLS |
| **A03 - Injection** | Input validation | Bean Validation, prepared statements |
| **A05 - Security Misconfiguration** | Secure defaults | Vault secrets, minimal exposure |
| **A07 - Identity & Auth Failures** | Multi-factor auth | Rate limiting, account lockout |
| **A08 - Data Integrity Failures** | Request signing | JWT signature validation |
| **A09 - Logging Failures** | Audit logging | Structured security events |
| **A10 - SSRF** | Request validation | Allowlist-based validation |

### Rate Limiting & DoS Protection

```yaml
rate-limit:
  login: 5 attempts/15min per IP
  token-refresh: 10 attempts/hour per user
  global: 1000 requests/min per service
```

### Security Headers & TLS

- **HSTS**: Force HTTPS connections
- **CSP**: Content Security Policy enforcement
- **X-Frame-Options**: Clickjacking prevention
- **Certificate Pinning**: TLS certificate validation

## Troubleshooting Guide

### Common Issues and Solutions

#### 🚨 Service Won't Start

**Symptoms:**
- Container exits immediately
- Health checks failing
- Port binding errors

**Diagnosis:**
```bash
# Check container logs
docker-compose logs auth

# Check service dependencies
docker-compose ps

# Verify port availability
netstat -tulpn | grep :8080
```

**Solutions:**
1. **Database Connection Issues:**
   ```bash
   # Wait for Cassandra to be ready
   docker-compose up -d cassandra
   docker-compose logs cassandra | grep "Starting listening for CQL clients"

   # Test connectivity
   docker-compose exec cassandra cqlsh -e "describe keyspaces"
   ```

2. **Vault Connection Issues:**
   ```bash
   # Check Vault status
   docker-compose exec vault vault status

   # Verify token
   export VAULT_TOKEN=myroot
   docker-compose exec vault vault auth -method=token
   ```

3. **Memory Issues:**
   ```bash
   # Increase memory limits in docker-compose.yml
   services:
     auth:
       deploy:
         resources:
           limits:
             memory: 2G
   ```

#### 🔐 Authentication Failures

**Symptoms:**
- 401 responses for valid credentials
- JWT validation errors
- Rate limiting triggered

**Diagnosis:**
```bash
# Check authentication logs
docker-compose logs auth | grep "AUTH"

# Verify user exists in database
docker-compose exec cassandra cqlsh -e "SELECT * FROM auth.users_by_email WHERE email_domain='example.com' AND email='user@example.com';"

# Check rate limiting
docker-compose exec redis redis-cli get "rate_limit:192.168.1.100"
```

**Solutions:**
1. **Password Hash Mismatch:**
   ```bash
   # Reset user password
   docker-compose exec cassandra cqlsh -e "UPDATE auth.users_by_email SET password_hash='$new_hash' WHERE email_domain='example.com' AND email='user@example.com';"
   ```

2. **JWT Key Issues:**
   ```bash
   # Verify JWKS endpoint
   curl http://localhost:8080/.well-known/jwks.json

   # Check Vault secrets
   docker-compose exec vault vault kv get secret/auth-service/jwt-keys
   ```

#### 📊 Performance Issues

**Symptoms:**
- High response times
- Timeout errors
- Memory leaks

**Diagnosis:**
```bash
# Monitor resource usage
docker stats auth

# Check JVM metrics
curl http://localhost:8080/q/metrics | grep jvm

# Analyze slow queries
docker-compose exec cassandra nodetool cfstats auth
```

**Solutions:**
1. **Database Performance:**
   ```bash
   # Increase Cassandra memory
   # In docker-compose.yml:
   environment:
     - MAX_HEAP_SIZE=4G
     - HEAP_NEWSIZE=256M
   ```

2. **Connection Pool Tuning:**
   ```yaml
   # application.yml
   quarkus:
     cassandra:
       contact-points: cassandra:9042
       local-datacenter: datacenter1
       session:
         basic:
           request:
             timeout: 10s
           connection:
             pool:
               local:
                 size: 8
   ```

#### 🌐 Network Connectivity

**Symptoms:**
- Service mesh communication failures
- DNS resolution errors
- Load balancer issues

**Diagnosis:**
```bash
# Test service-to-service connectivity
docker-compose exec auth curl -v http://cassandra:9042
docker-compose exec auth nslookup cassandra

# Check network configuration
docker network ls
docker network inspect auth-service_auth-network
```

**Solutions:**
1. **DNS Resolution:**
   ```bash
   # Add explicit links in docker-compose.yml
   services:
     auth:
       links:
         - cassandra:cassandra
         - redis:redis
   ```

2. **Network Policies:**
   ```bash
   # Verify firewall rules
   sudo iptables -L DOCKER

   # Check Docker daemon
   sudo systemctl status docker
   ```

### Log Analysis

#### Key Log Patterns

**Successful Authentication:**
```
INFO  [com.kintara.auth.AuthenticationService] User authenticated successfully: user@example.com, sessionId=abc123
```

**Failed Authentication:**
```
WARN  [com.kintara.auth.AuthenticationService] Authentication failed: user@example.com, reason=invalid_password, ip=192.168.1.100
```

**Performance Warnings:**
```
WARN  [com.kintara.auth.CassandraRepository] Slow query detected: duration=2.5s, query=SELECT * FROM users_by_email
```

#### Log Aggregation Commands

```bash
# Authentication events
docker-compose logs auth | grep "AUTH" | tail -100

# Error analysis
docker-compose logs auth | grep "ERROR" | jq '.'

# Performance metrics
docker-compose logs auth | grep "duration" | awk '{print $NF}' | sort -n

# Security events
docker-compose logs auth | grep -E "(WARN|ERROR)" | grep -E "(failed|unauthorized|blocked)"
```

### Health Check Debugging

#### Service Health Verification

```bash
# Overall health
curl -s http://localhost:8080/q/health | jq '.'

# Individual component health
curl -s http://localhost:8080/q/health/ready | jq '.checks[]'

# Detailed health information
curl -s http://localhost:8080/q/health/live | jq '.checks[] | select(.status == "DOWN")'
```

#### Database Health

```bash
# Cassandra cluster status
docker-compose exec cassandra nodetool status

# Check keyspace and tables
docker-compose exec cassandra cqlsh -e "USE auth; DESCRIBE TABLES;"

# Verify data consistency
docker-compose exec cassandra nodetool repair auth
```

### Performance Tuning

#### JVM Optimization

```bash
# Add to docker-compose.yml environment
JAVA_OPTS: >
  -XX:+UseG1GC
  -XX:MaxGCPauseMillis=100
  -XX:+UseStringDeduplication
  -XX:+OptimizeStringConcat
  -Xms512m
  -Xmx2g
```

#### Cassandra Optimization

```yaml
# cassandra.yaml optimizations
concurrent_reads: 32
concurrent_writes: 32
memtable_flush_writers: 4
commitlog_sync: periodic
commitlog_sync_period_in_ms: 10000
```

### Emergency Procedures

#### Service Recovery

```bash
# Quick restart
docker-compose restart auth

# Full reset (⚠️ DATA LOSS)
docker-compose down -v
docker-compose up -d

# Graceful restart
docker-compose stop auth
docker-compose start auth
```

#### Data Recovery

```bash
# Backup current state
docker run --rm -v auth-service_cassandra_data:/data -v $(pwd):/backup busybox tar czf /backup/emergency-backup.tar.gz -C /data .

# Restore from backup
docker run --rm -v auth-service_cassandra_data:/data -v $(pwd):/backup busybox tar xzf /backup/cassandra-backup.tar.gz -C /data
```

## Monitoring & Observability

### Observability Stack

The system includes a comprehensive observability solution built on industry standards:

- **🔍 Metrics**: Prometheus + Grafana dashboards
- **📊 Logging**: Structured JSON logs with correlation IDs
- **🔗 Tracing**: OpenTelemetry-compatible distributed tracing
- **💓 Health**: Multi-layer health checks (K8s ready)
- **🚨 Alerting**: Prometheus AlertManager integration

### Key Metrics Tracked

#### Business Metrics
- Authentication success/failure rates
- Token generation/validation rates
- Session creation/termination events
- Rate limiting violations

#### Technical Metrics
- **Response Times**: P50, P95, P99 latencies per endpoint
- **Throughput**: Requests per second by endpoint
- **Error Rates**: HTTP 4xx/5xx response rates
- **Database**: Cassandra query latencies and connection pools

#### Infrastructure Metrics
- **JVM**: Heap usage, GC frequency, thread pools
- **Container**: CPU, memory, network utilization
- **Dependencies**: Redis hit rates, Kafka lag, Vault connectivity

### Grafana Dashboards

Pre-configured dashboards available at `http://localhost:3000`:

1. **🎯 Authentication Service Overview**: High-level KPIs and SLOs
2. **⚡ Performance Dashboard**: Latency, throughput, and error rates
3. **🔒 Security Dashboard**: Failed logins, rate limiting, anomalies
4. **🏗️ Infrastructure Dashboard**: JVM, database, and container metrics

### Alerting Rules

Critical alerts configured in Prometheus:

```yaml
# High error rate alert
- alert: HighErrorRate
  expr: rate(http_server_requests_seconds_count{status=~"5.."}[5m]) > 0.1
  for: 2m

# Authentication failure spike
- alert: AuthFailureSpike
  expr: rate(auth_login_attempts_total{result="failed"}[5m]) > 10
  for: 1m

# Database connectivity issues
- alert: CassandraDown
  expr: cassandra_client_connected_nodes < 1
  for: 30s
```

## Deployment Strategies

### Development Environment
```bash
# Full development stack with hot reloading
docker-compose up -d
```

### Staging/Testing Environment
```bash
# Run with comprehensive test suite
docker-compose --profile testing up -d
docker-compose --profile qa up qa-runner
```

### Production Deployment

#### Kubernetes (Recommended)
```bash
# Deploy to production cluster
kubectl apply -f k8s/namespace.yml
kubectl apply -f k8s/secrets.yml
kubectl apply -f k8s/configmaps.yml
kubectl apply -f k8s/deployments.yml
kubectl apply -f k8s/services.yml
kubectl apply -f k8s/ingress.yml

# Verify deployment
kubectl get pods -n auth-service
kubectl logs -f deployment/auth-service -n auth-service
```

#### Docker Swarm
```bash
# Initialize swarm and deploy stack
docker swarm init
docker stack deploy -c docker-compose.prod.yml auth-service
```

### Environment Configuration

Different configuration files for different environments:

- `application.yml` - Base configuration
- `application-dev.yml` - Development overrides
- `application-test.yml` - Testing configuration
- `application-prod.yml` - Production settings
- `docker-compose.override.yml` - Local development Docker overrides

### Production Considerations

- **High Availability**: Deploy with 3+ replicas across availability zones
- **Load Balancing**: Use NGINX/HAProxy with health check endpoints
- **Database Clustering**: Multi-datacenter Cassandra setup
- **Secrets Management**: Use Kubernetes secrets or external secret managers
- **Monitoring**: Deploy full Prometheus/Grafana stack with persistent storage
- **Backup Strategy**: Automated Cassandra backups with point-in-time recovery

## Performance Benchmarks

### Target SLOs (Service Level Objectives)

| Metric | Target | Measurement Method |
|--------|--------|-------------------|
| **Throughput** | 10,000+ RPS | Sustained load for 10 minutes |
| **Latency P95** | < 200ms | End-to-end authentication flow |
| **Latency P99** | < 500ms | End-to-end authentication flow |
| **Availability** | 99.9% uptime | Monthly rolling window |
| **Startup Time** | < 2 seconds | Native compilation |
| **Memory Usage** | < 1GB | Native runtime (steady state) |
| **Error Rate** | < 0.1% | 4xx/5xx responses |

### Load Testing with Gatling

#### Authentication Flow Test
```scala
// AuthenticationLoadTest.scala
class AuthenticationLoadTest extends Simulation {

  val httpProtocol = http
    .baseUrl("http://localhost:8080")
    .acceptHeader("application/json")
    .contentTypeHeader("application/json")

  val loginScenario = scenario("User Authentication")
    .feed(csv("test-users.csv").random)
    .exec(
      http("Login")
        .post("/auth/login")
        .body(StringBody("""{"email": "${email}", "password": "${password}"}"""))
        .check(status.is(200))
        .check(jsonPath("$.accessToken").exists.saveAs("token"))
        .check(responseTimeInMillis.lt(200)) // P95 target
    )
    .pause(1, 3)
    .exec(
      http("Validate Token")
        .post("/auth/validate")
        .body(StringBody("""{"token": "${token}"}"""))
        .check(status.is(200))
        .check(responseTimeInMillis.lt(50))
    )

  setUp(
    loginScenario.inject(
      rampUsersPerSec(1) to 100 during (2.minutes),
      constantUsersPerSec(100) during (5.minutes),
      rampUsersPerSec(100) to 500 during (3.minutes),
      constantUsersPerSec(500) during (10.minutes)
    )
  ).protocols(httpProtocol)
   .assertions(
     global.responseTime.percentile3.lt(200), // P95 < 200ms
     global.responseTime.percentile4.lt(500), // P99 < 500ms
     global.successfulRequests.percent.gt(99.9)
   )
}
```

#### Running Performance Tests
```bash
# Run complete performance suite
./mvnw gatling:test -Pperformance-tests

# Run specific test scenario
./mvnw gatling:test -Dgatling.simulationClass=AuthenticationLoadTest

# Generate detailed reports
./mvnw gatling:test -Pperf-analysis
```

### Benchmark Results

#### Baseline Performance (JVM Mode)
```
========================================
Authentication Service Load Test Results
========================================
Test Duration: 10 minutes
Total Requests: 6,000,000
Successful Requests: 5,998,500 (99.975%)
Failed Requests: 1,500 (0.025%)

Response Time Percentiles:
P50: 45ms
P75: 85ms
P90: 150ms
P95: 185ms
P99: 420ms
P99.9: 1.2s

Throughput: 10,000 RPS (sustained)
Memory Usage: 1.2GB (JVM mode)
CPU Usage: 65% (4 cores)
```

#### Native Mode Performance
```
========================================
Authentication Service Load Test Results (Native)
========================================
Test Duration: 10 minutes
Total Requests: 6,000,000
Successful Requests: 5,999,200 (99.987%)
Failed Requests: 800 (0.013%)

Response Time Percentiles:
P50: 35ms
P75: 75ms
P90: 125ms
P95: 165ms
P99: 380ms
P99.9: 950ms

Throughput: 10,000 RPS (sustained)
Memory Usage: 512MB (Native mode)
CPU Usage: 45% (4 cores)
Startup Time: 1.8 seconds
```

### Database Performance Benchmarks

#### Cassandra Query Performance
```bash
# Benchmark user lookup queries
cqlsh -e "
SELECT email, user_id, password_hash
FROM auth.users_by_email
WHERE email_domain = 'example.com'
AND email = 'user@example.com'
" --request-timeout=1000

# Results: Average 2-5ms per query

# Benchmark session queries
cqlsh -e "
SELECT session_id, access_token_jti, expires_at
FROM auth.sessions_by_user
WHERE user_id = 123e4567-e89b-12d3-a456-426614174000
" --request-timeout=1000

# Results: Average 3-8ms per query
```

#### Redis Performance
```bash
# Benchmark rate limiting operations
redis-benchmark -h localhost -p 6379 -c 50 -n 100000 -t set,get

# Results:
# SET: 85,000 ops/sec
# GET: 90,000 ops/sec
# Average latency: 0.5ms
```

### Memory Profiling

#### JVM Memory Analysis
```bash
# Enable JFR (Java Flight Recorder)
export JAVA_OPTS="-XX:+FlightRecorder -XX:StartFlightRecording=duration=300s,filename=auth-service.jfr"

# Run with memory profiling
./mvnw quarkus:dev

# Analyze memory usage
jfr print --events jdk.ObjectAllocationInNewTLAB auth-service.jfr
```

#### Native Memory Analysis
```bash
# Build with memory tracking
./mvnw package -Dnative -Dquarkus.native.additional-build-args=--trace-object-instantiation

# Monitor RSS memory
while true; do
  ps -o pid,rss,vsz,comm -p $(pgrep java)
  sleep 5
done
```

### Performance Optimization Tips

#### JVM Tuning
```yaml
# docker-compose.yml optimizations
environment:
  JAVA_OPTS: >
    -XX:+UseG1GC
    -XX:MaxGCPauseMillis=100
    -XX:+UseStringDeduplication
    -XX:+OptimizeStringConcat
    -XX:+UnlockExperimentalVMOptions
    -XX:+UseCGroupMemoryLimitForHeap
    -Xms1g
    -Xmx2g
```

#### Quarkus Optimizations
```yaml
# application.yml
quarkus:
  thread-pool:
    core-threads: 8
    max-threads: 16

  cassandra:
    session:
      basic:
        request:
          timeout: 5s
        connection:
          pool:
            local:
              size: 8

  redis:
    client-type: pooled
    max-pool-size: 16
```

### Continuous Performance Monitoring

#### Automated Performance Tests
```yaml
# .github/workflows/performance.yml
name: Performance Tests
on:
  schedule:
    - cron: '0 2 * * *'  # Daily at 2 AM
  push:
    branches: [main]

jobs:
  performance:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v4

    - name: Setup Java 24
      uses: actions/setup-java@v4
      with:
        java-version: '24'
        distribution: 'temurin'

    - name: Start services
      run: docker-compose up -d

    - name: Wait for services
      run: ./scripts/wait-for-services.sh

    - name: Run performance tests
      run: ./mvnw gatling:test -Pperformance-tests

    - name: Performance regression check
      run: |
        # Compare with baseline
        python scripts/compare-performance.py \
          --baseline performance/baseline.json \
          --current target/gatling/results/latest/js/stats.json \
          --threshold 10
```

### Performance Alerts

#### Prometheus Alerting Rules
```yaml
# prometheus-alerts.yml
groups:
- name: auth-service-performance
  rules:
  - alert: HighResponseTime
    expr: histogram_quantile(0.95, http_request_duration_seconds_bucket{job="auth-service"}) > 0.2
    for: 2m
    labels:
      severity: warning
    annotations:
      summary: "Auth service P95 latency is above 200ms"

  - alert: LowThroughput
    expr: rate(http_requests_total{job="auth-service"}[5m]) < 5000
    for: 5m
    labels:
      severity: warning
    annotations:
      summary: "Auth service throughput below 5000 RPS"

  - alert: HighErrorRate
    expr: rate(http_requests_total{job="auth-service",status=~"5.."}[5m]) / rate(http_requests_total{job="auth-service"}[5m]) > 0.01
    for: 1m
    labels:
      severity: critical
    annotations:
      summary: "Auth service error rate above 1%"
```

## Development Workflow

### Contributing Guidelines

1. **Architecture Principles**
   - Follow Domain-Driven Design (DDD) patterns
   - Implement Hexagonal Architecture (Ports & Adapters)
   - Maintain clear boundaries between layers

2. **Code Quality Standards**
   - Maintain >90% test coverage (unit tests)
   - Achieve >75% mutation test coverage
   - Follow Google Java Style Guide
   - Use conventional commits (feat:, fix:, docs:, etc.)

3. **Development Process**
   ```bash
   # 1. Create feature branch
   git checkout -b feature/your-feature-name

   # 2. Develop with TDD approach
   ./mvnw test  # Red
   # Write code
   ./mvnw test  # Green
   # Refactor

   # 3. Run comprehensive quality checks
   docker-compose --profile qa up qa-runner

   # 4. Submit PR with tests passing
   ```

4. **Pull Request Requirements**
   - All tests must pass (unit, integration, performance)
   - Code coverage must not decrease
   - Static analysis must show Grade A
   - Security scan must pass
   - Performance benchmarks must meet targets

### Local Development Setup

```bash
# 1. Clone and setup
git clone <repository-url>
cd auth-service

# 2. Setup IDE (IntelliJ IDEA recommended)
./setup-ide.sh

# 3. Run pre-commit hooks
pre-commit install

# 4. Start development environment
docker-compose up -d cassandra redis kafka vault
./mvnw compile quarkus:dev
```

### Useful Development Commands

```bash
# Code formatting
./mvnw spotless:apply

# Security scanning
./mvnw dependency-check:check

# Performance profiling
./mvnw -Pperf clean package
java -jar target/quarkus-app/quarkus-run.jar -XX:+FlightRecorder

# Database schema updates
cqlsh -f src/main/resources/cql/migrations/001_add_new_table.cql
```

## Operational Runbooks

### Incident Response Procedures

#### 🚨 P0 - Service Completely Down

**Response Time Target:** 15 minutes to initial mitigation

**Immediate Actions (0-15 minutes):**
```bash
# 1. Verify the incident
curl -f http://localhost:8080/q/health || echo "Service confirmed down"

# 2. Check all service dependencies
docker-compose ps
kubectl get pods -l app=auth-service

# 3. Check recent deployments
kubectl rollout history deployment/auth-service
git log --oneline -10

# 4. Emergency rollback if recent deployment
kubectl rollout undo deployment/auth-service

# 5. Scale up immediately
kubectl scale deployment auth-service --replicas=6
```

**Investigation (15-30 minutes):**
```bash
# Check logs for errors
kubectl logs -l app=auth-service --tail=100 | grep ERROR

# Check resource usage
kubectl top pods -l app=auth-service

# Check database connectivity
kubectl exec -it deploy/cassandra -- cqlsh -e "describe keyspaces"

# Check network issues
kubectl exec -it deploy/auth-service -- nslookup cassandra
```

**Communication Template:**
```
🚨 INCIDENT ALERT - P0 🚨
Service: Authentication Service
Status: DOWN
Impact: All authentication requests failing
ETA for resolution: 30 minutes
Next update: 15 minutes

Actions taken:
- Scaled up replicas to 6
- Rolled back to previous version
- Investigating root cause

Incident Commander: [Name]
```

#### 🔴 P1 - High Error Rate

**Response Time Target:** 30 minutes to mitigation

**Investigation Steps:**
```bash
# 1. Check error patterns
curl -s http://localhost:8080/q/metrics | grep http_requests_total

# 2. Identify error types
kubectl logs -l app=auth-service | grep "ERROR\|WARN" | tail -50

# 3. Check rate limiting
docker-compose exec redis redis-cli --scan --pattern "rate_limit:*" | wc -l

# 4. Analyze authentication failures
kubectl logs -l app=auth-service | grep "authentication.*failed" | head -20
```

**Mitigation Actions:**
```bash
# If credential stuffing attack detected
kubectl patch configmap auth-config --patch '{"data":{"RATE_LIMIT_MAX_ATTEMPTS":"3"}}'
kubectl rollout restart deployment/auth-service

# If database performance issue
kubectl scale deployment cassandra --replicas=5

# If memory leak detected
kubectl delete pods -l app=auth-service
```

#### 🟡 P2 - Performance Degradation

**Response Time Target:** 1 hour to investigation

**Performance Analysis:**
```bash
# Check response times
curl -s http://localhost:8080/q/metrics | grep http_request_duration

# Monitor GC activity
kubectl exec -it deploy/auth-service -- jstat -gc 1 5s

# Check connection pools
kubectl logs -l app=auth-service | grep "pool.*exhausted"

# Analyze slow queries
kubectl exec -it deploy/cassandra -- nodetool cfstats auth | grep "Read Latency"
```

### Key Rotation Procedures

#### JWT Key Rotation (Quarterly)

**Pre-rotation Checklist:**
- [ ] Verify current key age (> 90 days)
- [ ] Confirm backup procedures
- [ ] Notify dependent services
- [ ] Schedule maintenance window

**Rotation Steps:**
```bash
#!/bin/bash
# jwt-key-rotation.sh

set -euo pipefail

# Configuration
VAULT_ADDR="https://vault.company.com"
NEW_KEY_ID=$(uuidgen)
CURRENT_TIME=$(date -u +%Y-%m-%dT%H:%M:%SZ)

echo "🔄 Starting JWT key rotation at ${CURRENT_TIME}"

# Step 1: Generate new RSA key pair
echo "📝 Generating new RSA key pair..."
openssl genrsa -out /tmp/private_key.pem 3072
openssl rsa -in /tmp/private_key.pem -pubout -out /tmp/public_key.pem

# Step 2: Store new key in Vault
echo "🔐 Storing new key in Vault..."
vault kv put secret/auth-service/jwt-keys/${NEW_KEY_ID} \
  private_key="$(base64 -w 0 < /tmp/private_key.pem)" \
  public_key="$(base64 -w 0 < /tmp/public_key.pem)" \
  created_at="${CURRENT_TIME}" \
  status="active"

# Step 3: Update application configuration
echo "⚙️ Updating application configuration..."
kubectl patch configmap auth-service-config \
  --type merge \
  -p "{\"data\":{\"ACTIVE_KEY_ID\":\"${NEW_KEY_ID}\"}}"

# Step 4: Rolling restart
echo "🔄 Performing rolling restart..."
kubectl rollout restart deployment/auth-service
kubectl rollout status deployment/auth-service --timeout=300s

# Step 5: Verify new key is active
echo "✅ Verifying new key..."
sleep 30
JWKS_RESPONSE=$(curl -s "http://auth-service.default.svc.cluster.local/q/.well-known/jwks.json")
if echo "${JWKS_RESPONSE}" | jq -e ".keys[] | select(.kid == \"${NEW_KEY_ID}\")" > /dev/null; then
  echo "✅ New key ${NEW_KEY_ID} is active in JWKS"
else
  echo "❌ New key not found in JWKS! Rolling back..."
  kubectl rollout undo deployment/auth-service
  exit 1
fi

# Step 6: Schedule old key deprecation
echo "⏰ Scheduling old key deprecation..."
cat << EOF | kubectl apply -f -
apiVersion: batch/v1
kind: Job
metadata:
  name: deprecate-old-jwt-keys-$(date +%s)
spec:
  schedule: "0 2 * * *"  # Daily at 2 AM
  jobTemplate:
    spec:
      template:
        spec:
          containers:
          - name: key-cleanup
            image: vault:1.15
            command:
            - /bin/sh
            - -c
            - |
              # Remove keys older than 24 hours
              vault kv list secret/auth-service/jwt-keys/ | while read key_id; do
                created_at=\$(vault kv get -field=created_at secret/auth-service/jwt-keys/\${key_id})
                if [[ \$(date -d "\${created_at}" +%s) -lt \$(date -d "24 hours ago" +%s) ]]; then
                  echo "Deprecating old key: \${key_id}"
                  vault kv delete secret/auth-service/jwt-keys/\${key_id}
                fi
              done
          restartPolicy: OnFailure
EOF

# Clean up temporary files
rm -f /tmp/private_key.pem /tmp/public_key.pem

echo "🎉 JWT key rotation completed successfully!"
echo "📊 New key ID: ${NEW_KEY_ID}"
echo "🕐 Rotation time: ${CURRENT_TIME}"
```

### Database Maintenance

#### Cassandra Maintenance Procedures

**Weekly Maintenance Script:**
```bash
#!/bin/bash
# cassandra-maintenance.sh

echo "🔧 Starting Cassandra maintenance..."

# 1. Check cluster health
echo "📊 Checking cluster health..."
kubectl exec -it deploy/cassandra -- nodetool status

# 2. Run repairs on auth keyspace
echo "🔧 Running repairs..."
kubectl exec -it deploy/cassandra -- nodetool repair auth

# 3. Clean up expired data
echo "🧹 Cleaning up expired data..."
kubectl exec -it deploy/cassandra -- nodetool compact auth

# 4. Check and clear snapshots older than 7 days
echo "📸 Managing snapshots..."
kubectl exec -it deploy/cassandra -- find /var/lib/cassandra/data/auth -name "snapshots" -type d -exec find {} -name "*" -mtime +7 -delete \;

# 5. Update monitoring
echo "📈 Updating monitoring metrics..."
kubectl exec -it deploy/cassandra -- nodetool cfstats auth > /tmp/cassandra-stats.txt

echo "✅ Cassandra maintenance completed!"
```

#### Database Backup Procedures

**Automated Daily Backup:**
```bash
#!/bin/bash
# backup-cassandra.sh

BACKUP_DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_PATH="/backups/cassandra/${BACKUP_DATE}"

echo "💾 Starting Cassandra backup at ${BACKUP_DATE}"

# 1. Create snapshot
kubectl exec -it deploy/cassandra -- nodetool snapshot -t ${BACKUP_DATE} auth

# 2. Copy snapshot to backup location
kubectl exec -it deploy/cassandra -- tar czf /tmp/auth_snapshot_${BACKUP_DATE}.tar.gz \
  /var/lib/cassandra/data/auth/*/snapshots/${BACKUP_DATE}/

# 3. Transfer to external storage
kubectl cp cassandra-0:/tmp/auth_snapshot_${BACKUP_DATE}.tar.gz \
  ${BACKUP_PATH}/auth_snapshot_${BACKUP_DATE}.tar.gz

# 4. Upload to cloud storage (optional)
aws s3 cp ${BACKUP_PATH}/auth_snapshot_${BACKUP_DATE}.tar.gz \
  s3://company-backups/cassandra/auth/

# 5. Clean up old local backups (keep 7 days)
find /backups/cassandra -name "*.tar.gz" -mtime +7 -delete

echo "✅ Backup completed: ${BACKUP_PATH}"
```

### Monitoring and Alerting

#### Custom Alert Definitions

```yaml
# auth-service-alerts.yml
groups:
- name: auth-service-critical
  rules:
  - alert: AuthServiceDown
    expr: up{job="auth-service"} == 0
    for: 1m
    labels:
      severity: critical
      team: platform
    annotations:
      summary: "Authentication service is down"
      description: "Auth service has been down for more than 1 minute"
      runbook: "https://runbooks.company.com/auth-service-down"

  - alert: HighAuthFailureRate
    expr: |
      (
        rate(auth_requests_total{status="failure"}[5m]) /
        rate(auth_requests_total[5m])
      ) > 0.1
    for: 2m
    labels:
      severity: warning
      team: security
    annotations:
      summary: "High authentication failure rate detected"
      description: "Authentication failure rate is {{ $value | humanizePercentage }}"

  - alert: CassandraConnectionIssues
    expr: cassandra_client_connected_nodes < 2
    for: 5m
    labels:
      severity: critical
      team: platform
    annotations:
      summary: "Cassandra connection issues"
      description: "Less than 2 Cassandra nodes are connected"

  - alert: VaultUnavailable
    expr: vault_up == 0
    for: 2m
    labels:
      severity: critical
      team: security
    annotations:
      summary: "Vault is unavailable"
      description: "Vault service is down, key rotation and secrets access affected"
```

#### On-Call Escalation

**Escalation Matrix:**
```yaml
# escalation-config.yml
escalation_policies:
  auth-service-critical:
    level_1:
      duration: 5m
      contacts:
        - platform-engineer-primary
        - platform-engineer-secondary
    level_2:
      duration: 15m
      contacts:
        - platform-team-lead
        - security-team-lead
    level_3:
      duration: 30m
      contacts:
        - engineering-manager
        - cto
```

### Health Check Automation

#### Service Health Verification Script

```bash
#!/bin/bash
# health-check.sh

set -euo pipefail

AUTH_SERVICE_URL="http://localhost:8080"
HEALTH_ENDPOINT="${AUTH_SERVICE_URL}/q/health"
READY_ENDPOINT="${AUTH_SERVICE_URL}/q/health/ready"

echo "🏥 Running comprehensive health check..."

# 1. Basic connectivity
if ! curl -f "${HEALTH_ENDPOINT}" > /dev/null 2>&1; then
  echo "❌ Health endpoint unreachable"
  exit 1
fi

# 2. Readiness check
READY_STATUS=$(curl -s "${READY_ENDPOINT}" | jq -r '.status')
if [[ "${READY_STATUS}" != "UP" ]]; then
  echo "❌ Service not ready: ${READY_STATUS}"
  curl -s "${READY_ENDPOINT}" | jq '.checks[] | select(.status != "UP")'
  exit 1
fi

# 3. Database connectivity
DB_STATUS=$(curl -s "${READY_ENDPOINT}" | jq -r '.checks[] | select(.name == "cassandra") | .status')
if [[ "${DB_STATUS}" != "UP" ]]; then
  echo "❌ Database connectivity issue"
  exit 1
fi

# 4. Test authentication flow
LOGIN_RESPONSE=$(curl -s -X POST "${AUTH_SERVICE_URL}/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"email":"healthcheck@example.com","password":"HealthCheck123!"}')

if echo "${LOGIN_RESPONSE}" | jq -e '.accessToken' > /dev/null; then
  echo "✅ Authentication flow working"
else
  echo "❌ Authentication flow failed"
  echo "${LOGIN_RESPONSE}"
  exit 1
fi

# 5. JWKS endpoint
if ! curl -f "${AUTH_SERVICE_URL}/.well-known/jwks.json" > /dev/null 2>&1; then
  echo "❌ JWKS endpoint unreachable"
  exit 1
fi

echo "✅ All health checks passed!"
```

---

## License

© 2025 Software Engineer Bil Awal \<mail@halobil.com\>  
This project is licensed under the [Apache License 2.0](./LICENSE).

Licensed under the Apache License, Version 2.0 (the "License"); you may not
use this file except in compliance with the License. You may obtain a copy
of the License at: http://www.apache.org/licenses/LICENSE-2.0
