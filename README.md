# ATM Core Banking System

> A full-featured core banking platform with a double-entry general ledger, branch teller counter, 12-stage end-of-day batch pipeline, and internet banking portal built with Spring Boot, PostgreSQL, and Angular.

[![View Live](https://img.shields.io/badge/View_Live-atm--core--banking.sunilpoudel01.com.np-00D8F6?style=for-the-badge&logo=cloudflare&logoColor=white)](https://atm-core-banking.sunilpoudel01.com.np)

---

## Screenshots

| Home Portal Launcher | Branch / Teller Cash Desk |
| :---: | :---: |
| ![Home](docs/screenshots/home.png) | ![Teller Cash Desk](docs/screenshots/teller-cash-desk.png) |

| 12-Stage End-of-Day Monitor | Chart of Accounts & General Ledger |
| :---: | :---: |
| ![EOD Monitor](docs/screenshots/admin-eod.png) | ![GL Explorer](docs/screenshots/admin-gl.png) |

| Customer Internet Banking (Dark Mode) | Fixed Term Deposit Booking |
| :---: | :---: |
| ![Customer Portal](docs/screenshots/customer-portal.png) | ![Term Deposits](docs/screenshots/term-deposits.png) |

---

## Core Features

- **Double-Entry General Ledger**: Append-only journal engine enforcing $\sum \text{Debits} \equiv \sum \text{Credits}$ on every transaction. Corrections are posted strictly via `REVERSAL` journals, never in-place edits.
- **Immutable Minor-Unit Money**: Balances and monetary calculations use 64-bit integer (`long`) minor units to eliminate floating-point drift, with `BigDecimal` isolated to interest rate slabs (`HALF_UP`).
- **Deadlock-Free Concurrency Control**: Mutating financial endpoints enforce `Idempotency-Key` deduplication and pessimistic row locking (`SELECT ... FOR UPDATE`) acquired in ascending primary-key order.
- **Maker-Checker Dual Control**: Account opening, overdraft limit adjustments, fee waivers, and freezes enforce segregation of duties ($Maker \ne Checker$).
- **12-Stage EOD Batch Pipeline**: Restartable nightly batch processing (till checks, standing instructions, daily interest accruals, TDS withholding, dormancy sweep, balance snapshots, subledger reconciliation, and business date roll).
- **AML & Sanctions Screening**: Currency Transaction Report (CTR) thresholds, 72-hour structuring detection, and fuzzy Levenshtein OFAC/sanctions matching.
- **Three Operational Portals**: Angular 22 standalone UI with signal-based state and light/dark themes covering **Branch / Teller**, **Back-Office / Operations**, and **Customer Internet Banking**.

---

## Tech Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 4.1.2, Spring Security (JWT + TOTP 2FA), Flyway, ArchUnit |
| **Frontend** | Angular 22 (Standalone Components & Signals), TypeScript, SCSS Tokens, Playwright |
| **Database** | PostgreSQL 17 |
| **DevOps** | Docker, Docker Compose, Nginx, Prometheus, Grafana |

---

## Quick Start (Docker)

### 1. Prerequisites
- Docker & Docker Compose v2

### 2. Run the Application
```bash
# Clone the repository
git clone https://github.com/sunil-poudel/atm-core-banking.git
cd atm-core-banking

# Configure environment variables
cp deploy/.env.example deploy/.env

# Build and start all services
docker compose -f deploy/docker-compose.yml --env-file deploy/.env up --build -d
```

### 3. Access Endpoints
- **Web Portals**: [http://localhost:4200](http://localhost:4200) (`/teller`, `/admin`, `/portal`)
- **Backend API & Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)
- **Actuator Health**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- **Prometheus / Grafana**: [http://localhost:9090](http://localhost:9090) / [http://localhost:3000](http://localhost:3000)

---

## Local Development

```bash
# 1. Start PostgreSQL
docker compose -f deploy/docker-compose.yml up -d postgres

# 2. Run Spring Boot backend (port 8080)
./mvnw spring-boot:run

# 3. Run Angular dev server (port 4200)
cd frontend && npm install && npm start
```

---

## Testing & Verification

```bash
# Backend unit, slice, ArchUnit & PostgreSQL Testcontainers suites
./mvnw test

# Code formatting check
./mvnw spotless:check

# Frontend unit tests & formatting
cd frontend
npm run lint
npm test

# Playwright end-to-end tests
npx playwright test
```

---

## Documentation

Further architecture notes and domain references live in [`docs/`](docs/):
- [`docs/00-INDEX.md`](docs/00-INDEX.md) — Documentation index & glossary
- [`docs/CODE-TOUR.md`](docs/CODE-TOUR.md) — Modular monolith tour
- [`docs/02-ARCHITECTURE.md`](docs/02-ARCHITECTURE.md) — Architecture & ADRs
- [`docs/03-DOMAIN-AND-DATABASE.md`](docs/03-DOMAIN-AND-DATABASE.md) — ERD & Flyway schema (`V1`–`V17`)
- [`docs/05-BUSINESS-RULES.md`](docs/05-BUSINESS-RULES.md) — Interest, TDS, and accounting formulas
