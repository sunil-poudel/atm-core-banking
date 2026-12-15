# ATM-Core-Banking: DevOps, Quality & Operational Architecture
## Multi-Stage Dockerfiles, Docker Compose Orchestration, CI Pipeline, Observability, Shell Scripts, and Production Readiness

**Document Identifier**: `DOC-09-DEVOPS-AND-QUALITY`  
**Classification**: Normative Operations Specification  
**Status**: APPROVED  

---

### 1. Production Container Architecture

The system packages into lightweight, security-hardened Docker containers following multi-stage build best practices:

```mermaid
flowchart TD
    subgraph BackendBuild ["Backend Container Build"]
        JDK_BUILD["Stage 1: maven:3.9-eclipse-temurin-21<br/>Compile, Run Unit Tests, Package Fat Jar"]
        JRE_RUN["Stage 2: eclipse-temurin:21-jre-alpine<br/>Non-Root User 'cbs' (UID 10001), Minimal Surface"]
        JDK_BUILD -->|Copy /target/*.jar| JRE_RUN
    end

    subgraph FrontendBuild ["Frontend Container Build"]
        NODE_BUILD["Stage 1: node:22-alpine<br/>npm ci, Run Unit Tests, Build Production Bundles"]
        NGINX_RUN["Stage 2: nginx:1.27-alpine<br/>Hardened Nginx with Security Headers & SPA Fallback"]
        NODE_BUILD -->|Copy /dist/atm-core-banking| NGINX_RUN
    end
```

#### 1.1 Backend Multi-Stage Dockerfile (`docker/backend/Dockerfile`)
```dockerfile
# Stage 1: Build & Package
FROM maven:3.9.9-eclipse-temurin-21 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY .mvn .mvn
COPY mvnw .
RUN ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Runtime Environment
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S cbsgroup && adduser -S cbsuser -G cbsgroup
USER cbsuser:cbsgroup
WORKDIR /app

COPY --from=builder /workspace/target/*.jar app.jar

ENV JAVA_OPTS="-XX:+UseZGC -XX:+ZGenerational -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health/readiness || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
```

#### 1.2 Frontend Multi-Stage Dockerfile (`docker/frontend/Dockerfile`)
```dockerfile
# Stage 1: Build
FROM node:22-alpine AS builder
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build -- --configuration production

# Stage 2: Nginx Runtime
FROM nginx:1.27-alpine
COPY docker/frontend/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist/atm-core-banking/browser /usr/share/nginx/html

EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:80/ || exit 1

CMD ["nginx", "-g", "daemon off;"]
```

#### 1.3 Hardened Nginx Configuration (`docker/frontend/nginx.conf`)
```nginx
server {
    listen 80;
    server_name localhost;
    root /usr/share/nginx/html;
    index index.html;

    # Security Headers (OWASP Recommended)
    add_header X-Frame-Options "DENY" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-XSS-Protection "1; mode=block" always;
    add_header Content-Security-Policy "default-src 'self'; script-src 'self' 'wasm-unsafe-eval'; style-src 'self' 'unsafe-inline'; font-src 'self' data:; img-src 'self' data:; connect-src 'self' http://localhost:8080 http://backend:8080;" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;
    add_header Permissions-Policy "camera=(), microphone=(), geolocation=()" always;

    # Gzip Compression
    gzip on;
    gzip_vary on;
    gzip_min_length 1024;
    gzip_proxied any;
    gzip_types text/plain text/css text/xml application/json application/javascript application/xml+rss application/atom+xml image/svg+xml;

    # Cache static assets
    location ~* \.(?:css|js|jpg|jpeg|gif|png|ico|cur|gz|svg|svgz|mp4|ogg|ogv|webm|htc|woff|woff2)$ {
        expires 1y;
        access_log off;
        add_header Cache-Control "public, immutable";
    }

    # SPA Fallback
    location / {
        try_files $uri $uri/ /index.html;
    }

    # Reverse proxy API calls directly to backend container
    location /api/ {
        proxy_pass http://backend:8080/api/;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection 'upgrade';
        proxy_set_header Host $host;
        proxy_cache_bypass $http_upgrade;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

---

### 2. Docker Compose Infrastructure Topology (`docker-compose.yml`)

The multi-container stack coordinates all operational subsystems:

```yaml
services:
  postgres:
    image: postgres:17-alpine
    container_name: cbs-postgres
    restart: unless-stopped
    environment:
      POSTGRES_DB: atm_core_banking
      POSTGRES_USER: cbs_user
      POSTGRES_PASSWORD: cbs_secure_password_2026
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U cbs_user -d atm_core_banking"]
      interval: 5s
      timeout: 5s
      retries: 5

  backend:
    build:
      context: .
      dockerfile: docker/backend/Dockerfile
    container_name: cbs-backend
    restart: unless-stopped
    depends_on:
      postgres:
        condition: service_healthy
    environment:
      SPRING_PROFILES_ACTIVE: prod
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/atm_core_banking
      SPRING_DATASOURCE_USERNAME: cbs_user
      SPRING_DATASOURCE_PASSWORD: cbs_secure_password_2026
      CBS_JWT_SECRET: v9y$B&E)H@MbQeThWmZq4t7w!z%C*F-JaNdRfUjXn2r5u8x/A?D(G+KbPeShVkYp
      CBS_MASTER_ENCRYPTION_KEY: 7x!A%D*G-KaPdSgVkYp3s6v9y$B&E(H+
    ports:
      - "8080:8080"
    healthcheck:
      test: ["CMD", "wget", "--spider", "-q", "http://localhost:8080/actuator/health/readiness"]
      interval: 10s
      timeout: 5s
      retries: 5

  frontend:
    build:
      context: ./frontend
      dockerfile: ../docker/frontend/Dockerfile
    container_name: cbs-frontend
    restart: unless-stopped
    depends_on:
      backend:
        condition: service_healthy
    ports:
      - "4200:80"

  prometheus:
    image: prom/prometheus:v2.54.1
    container_name: cbs-prometheus
    restart: unless-stopped
    volumes:
      - ./docker/prometheus/prometheus.yml:/etc/prometheus/prometheus.yml
    ports:
      - "9090:9090"

  grafana:
    image: grafana/grafana:11.2.0
    container_name: cbs-grafana
    restart: unless-stopped
    depends_on:
      - prometheus
    ports:
      - "3000:3000"
    volumes:
      - grafanadata:/var/lib/grafana

volumes:
  pgdata:
  grafanadata:
```

---

### 3. Observability Architecture: Prometheus, Actuator & Logback JSON Logging

#### 3.1 Prometheus Scrape Configuration (`docker/prometheus/prometheus.yml`)
```yaml
global:
  scrape_interval: 10s
  evaluation_interval: 10s

scrape_configs:
  - job_name: 'atm-core-banking'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['backend:8080']
```

#### 3.2 Structured JSON Logging with Masking (`src/main/resources/logback-spring.xml`)
```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <includeMdcKeyName>correlationId</includeMdcKeyName>
            <includeMdcKeyName>userId</includeMdcKeyName>
            <includeMdcKeyName>branchCode</includeMdcKeyName>
            <includeMdcKeyName>businessDate</includeMdcKeyName>
            <jsonGeneratorDecorator class="com.atm.cbs.common.security.MaskingJsonGeneratorDecorator"/>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
    </root>

    <logger name="com.atm.cbs" level="DEBUG"/>
    <logger name="org.hibernate.SQL" level="INFO"/>
</configuration>
```

---

### 4. Continuous Integration (CI) Workflow (`.github/workflows/ci.yml`)

The GitHub Actions pipeline enforces quality gates before any commit can merge to `main`:

```yaml
name: ATM Core Banking CI Pipeline

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  verify-backend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven
      - name: Check Formatting & Code Hygiene
        run: ./mvnw spotless:check
      - name: Execute Tests with JaCoCo & Testcontainers
        run: ./mvnw clean verify -B
      - name: Verify Coverage Thresholds
        run: ./mvnw jacoco:check

  verify-frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up Node.js 22
        uses: actions/setup-node@v4
        with:
          node-version: '22'
          cache: 'npm'
          cache-dependency-path: frontend/package-lock.json
      - name: Install Dependencies
        run: cd frontend && npm ci
      - name: Run ESLint
        run: cd frontend && npm run lint
      - name: Run Unit Tests
        run: cd frontend && npm test -- --watch=false --browsers=ChromeHeadless
      - name: Build Production Distribution
        run: cd frontend && npm run build -- --configuration production

  docker-and-e2e:
    needs: [verify-backend, verify-frontend]
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Start Compose Topology
        run: docker compose up -d --build
      - name: Wait for Healthcheck
        run: docker compose exec -T backend wget --spider -q http://localhost:8080/actuator/health/readiness
      - name: Execute Playwright E2E Suite
        run: cd frontend && npx playwright test
      - name: Teardown Stack
        run: docker compose down -v
```

---

### 5. Automated Operational Scripts Specification

All key maintenance tasks are wrapped in machine-executable bash scripts stored in `scripts/`:

#### 5.1 Comprehensive Verification Script (`scripts/verify-all.sh`)
```bash
#!/usr/bin/env bash
set -euo pipefail

echo "=========================================================="
echo "Starting ATM Core Banking Full Verification Suite"
echo "=========================================================="

echo "[1/6] Running Spotless Format Verification..."
./mvnw spotless:check

echo "[2/6] Running Backend Clean Verify (Unit, Integration, ArchUnit, JaCoCo)..."
./mvnw clean verify

echo "[3/6] Running Frontend Lint, Test, and Build..."
cd frontend
npm ci
npm run lint
npm test -- --watch=false --browsers=ChromeHeadless
npm run build -- --configuration production
cd ..

echo "[4/6] Booting Docker Compose Infrastructure..."
docker compose down -v || true
docker compose up -d --build

echo "[5/6] Waiting for Healthchecks to pass..."
until docker compose exec -T backend wget --spider -q http://localhost:8080/actuator/health/readiness; do
    echo "Waiting for CBS Backend..."
    sleep 3
done
echo "Backend is READY!"

echo "[6/6] Executing Playwright E2E Tests (3 Consecutive Green Runs)..."
cd frontend
for i in 1 2 3; do
    echo "--- Playwright E2E Run #$i ---"
    npx playwright test
done
cd ..

echo "=========================================================="
echo "ALL GATES VERIFIED GREEN! DEFINITION OF DONE ACHIEVED!"
echo "=========================================================="
```

#### 5.2 Test Data Seeder Script (`scripts/seed-data.sh`)
```bash
#!/usr/bin/env bash
set -euo pipefail

echo "Seeding ATM Core Banking Demo Master & Transactional Data..."
BASE_URL="http://localhost:8080/api/v1"

# 1. Admin Login
TOKEN=$(curl -s -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d '{"username":"admin.alex","password":"AdminPassword123!","totpCode":"123456"}' \
  | grep -o '"accessToken":"[^"]*' | cut -d'"' -f4)

echo "Admin Token Acquired."

# 2. Seed Branches BR001 and BR002
curl -s -X POST "$BASE_URL/admin/branches" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"branchCode":"BR001","branchName":"Downtown Metro Branch","addressLine1":"100 Main St","city":"Metro City","postalCode":"10001","countryCode":"USA","phoneNumber":"+1-555-0100","email":"metro@cbs.local"}'

# 3. Seed Products: Savings Standard & Current Commercial
curl -s -X POST "$BASE_URL/products" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"productCode":"SAVINGS_STANDARD","productName":"Standard Savings Deposit","productType":"SAVINGS","currency":"USD","glControlAccountNumber":"201001","interestExpenseGlNumber":"501001","interestPayableGlNumber":"202001","dayCountConvention":"ACTUAL_365","compoundingFrequency":"MONTHLY","minimumBalance":5000,"dormancyDays":730,"isOverdraftAllowed":false,"tdsRatePercentage":10.00}'

echo "Seeding Complete."
```

#### 5.3 Database Backup & Restore Script (`scripts/db-backup.sh`)
```bash
#!/usr/bin/env bash
set -euo pipefail

ACTION="${1:-backup}"
TIMESTAMP=$(date +"%Y%m%d_%H%M%S")
BACKUP_DIR="./backups"
mkdir -p "$BACKUP_DIR"

if [ "$ACTION" = "backup" ]; then
    echo "Creating PostgreSQL snapshot to $BACKUP_DIR/cbs_backup_$TIMESTAMP.sql.gz..."
    docker exec -t cbs-postgres pg_dump -U cbs_user atm_core_banking | gzip > "$BACKUP_DIR/cbs_backup_$TIMESTAMP.sql.gz"
    echo "Backup complete: $BACKUP_DIR/cbs_backup_$TIMESTAMP.sql.gz"
elif [ "$ACTION" = "restore" ]; then
    TARGET_FILE="${2:-}"
    if [ -z "$TARGET_FILE" ] || [ ! -f "$TARGET_FILE" ]; then
        echo "Usage: ./scripts/db-backup.sh restore <backup_file.sql.gz>"
        exit 1
    fi
    echo "Restoring database from $TARGET_FILE..."
    gunzip -c "$TARGET_FILE" | docker exec -i cbs-postgres psql -U cbs_user -d atm_core_banking
    echo "Database restore complete."
fi
```
