# 🐳 Docker & Docker Compose Usage Guide

## 🚀 **Quick Start Commands**

### **Basic Application Stack**
```bash
# Start the full application stack
docker-compose up -d

# View logs
docker-compose logs -f auth

# Stop the stack
docker-compose down
```

### **Development Mode**
```bash
# Build and start with live reloading
docker-compose up --build auth cassandra redis kafka vault

# Check health status
curl http://localhost:8080/q/health/ready
```

## 🧪 **Testing Profiles**

### **Run Comprehensive Test Suite**
```bash
# Start infrastructure and run tests
docker-compose --profile testing up test-runner

# View test results
docker-compose logs test-runner

# Copy test reports locally
docker cp auth-test-runner:/test-reports ./test-reports
```

### **Quality Assurance Profile**
```bash
# Run static analysis and mutation testing
docker-compose --profile qa up qa-runner

# View QA results
docker cp auth-qa-runner:/qa-reports ./qa-reports
```

### **SonarQube Analysis**
```bash
# Start SonarQube
docker-compose --profile sonar up -d sonarqube sonar-db

# Wait for SonarQube to start (check http://localhost:9000)
# Default credentials: admin/admin

# Run analysis
mvn sonar:sonar \
  -Dsonar.projectKey=kintara-auth-service \
  -Dsonar.host.url=http://localhost:9000 \
  -Dsonar.login=admin \
  -Dsonar.password=admin
```

## 🏗️ **Build Configurations**

### **JVM Build (Default)**
```bash
docker-compose build auth
```

### **Native Build**
```bash
docker-compose build --build-arg BUILD_TYPE=native auth
```

### **Build with Tests**
```bash
docker-compose build --build-arg RUN_TESTS=true auth
```

### **Build with Quality Assurance**
```bash
docker-compose build --build-arg QA_PROFILE=true auth
```

## 📊 **Monitoring & Observability**

### **Prometheus Metrics**
```bash
# Start monitoring stack
docker-compose up -d prometheus grafana

# Access Prometheus
open http://localhost:9090

# Access Grafana
open http://localhost:3000
# Credentials: admin/grafana
```

### **Application Metrics**
- **Health**: http://localhost:8080/q/health
- **Metrics**: http://localhost:8080/q/metrics
- **OpenAPI**: http://localhost:8080/q/openapi
- **GraphQL UI**: http://localhost:8080/q/graphql-ui

### **Infrastructure Monitoring**
- **Prometheus**: http://localhost:9090
- **Grafana**: http://localhost:3000
- **SonarQube**: http://localhost:9000

## 🗄️ **Database Management**

### **Cassandra Operations**
```bash
# Connect to Cassandra
docker-compose exec cassandra cqlsh

# View keyspaces
docker-compose exec cassandra cqlsh -e "DESCRIBE keyspaces;"

# Backup data
docker-compose exec cassandra nodetool snapshot auth

# Restore from backup
docker-compose exec cassandra nodetool refresh auth users
```

### **Redis Operations**
```bash
# Connect to Redis
docker-compose exec redis redis-cli

# Monitor Redis
docker-compose exec redis redis-cli monitor

# Get Redis info
docker-compose exec redis redis-cli info
```

## 🔧 **Development Workflows**

### **Local Development**
```bash
# Start only infrastructure
docker-compose up -d cassandra redis kafka vault

# Run app locally with Quarkus dev mode
mvn quarkus:dev
```

### **Integration Testing**
```bash
# Start test infrastructure
docker-compose up -d cassandra redis kafka vault

# Run integration tests
mvn verify -P integration-tests
```

### **Performance Testing**
```bash
# Start full stack
docker-compose up -d

# Run Gatling tests
mvn gatling:test -P performance-tests
```

## 🛠️ **Troubleshooting**

### **Check Service Health**
```bash
# Check all container status
docker-compose ps

# View specific service logs
docker-compose logs auth
docker-compose logs cassandra
docker-compose logs kafka

# Restart problematic service
docker-compose restart auth
```

### **Database Connection Issues**
```bash
# Test Cassandra connectivity
docker-compose exec auth curl -f http://localhost:8080/q/health/ready

# Check Cassandra logs
docker-compose logs cassandra

# Manually test Cassandra
docker-compose exec cassandra cqlsh -e "SELECT cluster_name FROM system.local;"
```

### **Memory and Performance**
```bash
# View resource usage
docker stats

# Increase JVM memory
docker-compose up -e JAVA_OPTS_APPEND="-Xmx2g" auth

# Check application logs
docker-compose logs auth | grep -i error
```

### **Network Issues**
```bash
# Check network connectivity
docker network ls
docker network inspect auth-service_auth-network

# Test service communication
docker-compose exec auth ping cassandra
docker-compose exec auth curl kafka:29092
```

## 📁 **Volume Management**

### **Backup Volumes**
```bash
# Backup Cassandra data
docker run --rm -v auth-service_cassandra_data:/data -v $(pwd):/backup alpine tar czf /backup/cassandra-backup.tar.gz -C /data .

# Backup Redis data
docker run --rm -v auth-service_redis_data:/data -v $(pwd):/backup alpine tar czf /backup/redis-backup.tar.gz -C /data .
```

### **Restore Volumes**
```bash
# Restore Cassandra data
docker run --rm -v auth-service_cassandra_data:/data -v $(pwd):/backup alpine tar xzf /backup/cassandra-backup.tar.gz -C /data

# Restore Redis data
docker run --rm -v auth-service_redis_data:/data -v $(pwd):/backup alpine tar xzf /backup/redis-backup.tar.gz -C /data
```

### **Clean Up Volumes**
```bash
# Remove all volumes (⚠️ DATA LOSS)
docker-compose down -v

# Remove specific volume
docker volume rm auth-service_cassandra_data
```

## 🔄 **CI/CD Integration**

### **GitHub Actions Example**
```yaml
# In .github/workflows/ci.yml
- name: Build and Test with Docker
  run: |
    docker-compose build --build-arg RUN_TESTS=true auth
    docker-compose --profile testing up --abort-on-container-exit test-runner
    docker cp auth-test-runner:/test-reports ./test-reports

- name: Quality Assurance
  run: |
    docker-compose --profile qa up --abort-on-container-exit qa-runner
    docker cp auth-qa-runner:/qa-reports ./qa-reports
```

### **Production Deployment**
```bash
# Build production image
docker-compose build --build-arg BUILD_TYPE=native auth

# Deploy to production
docker-compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

## 📈 **Performance Optimization**

### **Resource Limits**
```yaml
# Add to docker-compose.yml
deploy:
  resources:
    limits:
      cpus: '2.0'
      memory: 2G
    reservations:
      cpus: '1.0'
      memory: 1G
```

### **JVM Tuning**
```bash
# Optimized JVM settings
docker-compose up -e JAVA_OPTS_APPEND="-Xmx2g -XX:+UseG1GC -XX:MaxGCPauseMillis=200" auth
```

## 🔐 **Security Considerations**

### **Production Secrets**
```bash
# Use Docker secrets
echo "your-secret" | docker secret create jwt-secret -

# Or use external secret management
docker-compose up -e JWT_SECRET_FILE=/run/secrets/jwt-secret auth
```

### **Network Security**
```bash
# Use custom networks
docker network create --driver bridge auth-secure-network

# Limit container capabilities
docker-compose up --cap-drop ALL --cap-add NET_BIND_SERVICE auth
```

## 📋 **Quick Reference**

### **Essential Commands**
| Command | Description |
|---------|-------------|
| `docker-compose up -d` | Start all services in background |
| `docker-compose up --profile testing` | Run with testing profile |
| `docker-compose logs -f auth` | Follow auth service logs |
| `docker-compose ps` | List running containers |
| `docker-compose restart auth` | Restart auth service |
| `docker-compose down` | Stop and remove containers |
| `docker-compose down -v` | Stop and remove volumes |

### **Service Ports**
| Service | Port | URL |
|---------|------|-----|
| Auth Service | 8080 | http://localhost:8080 |
| Cassandra | 9042 | CQL Protocol |
| Redis | 6379 | Redis Protocol |
| Kafka | 9092 | Kafka Protocol |
| Vault | 8200 | http://localhost:8200 |
| Prometheus | 9090 | http://localhost:9090 |
| Grafana | 3000 | http://localhost:3000 |
| SonarQube | 9000 | http://localhost:9000 |

---

**Develop by Bil Awal** - Docker & Testing Suite Integration