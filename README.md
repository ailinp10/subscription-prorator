# Subscription Prorator

> A production-ready Spring Boot microservice that calculates prorated billing when subscribers change plans mid-billing-cycle.

[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

---

## Table of Contents

- [Problem Statement](#problem-statement)
- [Solution](#solution)
- [Architecture](#architecture)
- [Getting Started](#getting-started)
- [API Reference](#api-reference)
- [Proration Formula](#proration-formula)
- [Testing](#testing)
- [Project Structure](#project-structure)
- [Technologies](#technologies)

---

## Problem Statement

When a subscriber switches plans mid-billing-cycle, the system must calculate a fair adjustment:

1. **Credit** the unused portion of the current plan.
2. **Charge** the proportional cost of the new plan for remaining days.
3. **Return** the net amount — a charge (upgrade) or refund (downgrade).

### Example

| | |
|---|---|
| Old Plan (Basic) | $10.00 / month |
| New Plan (Premium) | $30.00 / month |
| Billing Cycle | 30 days |
| Switch Day | Day 15 |
| **Credit** | **$5.00** |
| **Charge** | **$15.00** |
| **Net Charge** | **$10.00** |

---

## Solution

A layered Spring Boot application with:

- **BigDecimal arithmetic** for financial precision (no floating-point errors)
- **Jakarta Bean Validation** for input constraints
- **Custom business-rule exceptions** with structured error responses
- **Parameterised test suites** covering upgrades, downgrades, edge cases, and validation
- **Static HTML/JS frontend** served by Spring Boot

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   CLIENT  (Browser)                     │
│               HTML / CSS / Vanilla JS                   │
└────────────────────────┬────────────────────────────────┘
                         │  POST /api/prorate
                         ▼
┌─────────────────────────────────────────────────────────┐
│                   SPRING BOOT APPLICATION               │
│                                                         │
│  ┌─────────────────┐    ┌────────────────────────────┐  │
│  │  Controller      │───▶│  Service (Business Logic) │  │
│  │  @RestController │    │  BigDecimal calculations   │  │
│  └─────────────────┘    └────────────────────────────┘  │
│          │                                              │
│  ┌───────▼─────────┐    ┌────────────────────────────┐  │
│  │  DTOs            │    │  Exception Handler         │  │
│  │  Request/Response│    │  @RestControllerAdvice     │  │
│  └─────────────────┘    └────────────────────────────┘  │
│                                                         │
│  ┌─────────────────┐    ┌────────────────────────────┐  │
│  │  Model           │    │  ErrorResponse (record)    │  │
│  │  ChangeType enum │    │  InvalidProrationException │  │
│  └─────────────────┘    └────────────────────────────┘  │
└─────────────────────────────────────────────────────────┘
```

---

## Getting Started

### Prerequisites

| Tool | Version |
|------|---------|
| JDK  | 17+     |
| Maven| 3.8+    |

### Run

```bash
git clone https://github.com/your-org/subscription-prorator.git
cd subscription-prorator
mvn spring-boot:run
```

Open **http://localhost:8080** in your browser.

### Run Tests

```bash
mvn clean test
```

---

## API Reference

### `POST /api/prorate`

Calculate prorated billing for a plan change.

#### Request

```json
{
  "oldPlanPrice": 10.00,
  "newPlanPrice": 30.00,
  "totalDaysInCycle": 30,
  "dayOfChange": 15
}
```

| Field | Type | Constraints |
|-------|------|-------------|
| `oldPlanPrice` | `BigDecimal` | Required, ≥ 0 |
| `newPlanPrice` | `BigDecimal` | Required, ≥ 0 |
| `totalDaysInCycle` | `Integer` | Required, 1–366 |
| `dayOfChange` | `Integer` | Required, ≥ 1, < totalDaysInCycle |

#### Response — `200 OK`

```json
{
  "credit": 5.00,
  "charge": 15.00,
  "netCharge": 10.00,
  "remainingDays": 15,
  "changeType": "UPGRADE",
  "message": "Plan upgrade: Credit $5.00 for unused old plan, Charge $15.00 for new plan. Net charge: $10.00"
}
```

#### Error — `400 Bad Request` (validation)

```json
{
  "timestamp": "2026-04-23T06:30:00Z",
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields have invalid values",
  "fieldErrors": [
    "oldPlanPrice: Old plan price must be non-negative"
  ]
}
```

#### Error — `422 Unprocessable Entity` (business rule)

```json
{
  "timestamp": "2026-04-23T06:30:00Z",
  "status": 422,
  "error": "Business Rule Violation",
  "message": "Day of change (30) must be strictly less than total days in cycle (30)"
}
```

---

## Proration Formula

```
remainingDays  = totalDaysInCycle − dayOfChange
credit         = (remainingDays / totalDaysInCycle) × oldPlanPrice
charge         = (remainingDays / totalDaysInCycle) × newPlanPrice
netCharge      = charge − credit
```

| Net Result | Meaning |
|-----------|---------|
| Positive | User owes money (upgrade) |
| Negative | User receives refund (downgrade) |
| Zero | Plans cost the same |

All arithmetic uses `BigDecimal` with 10-digit intermediate precision and `HALF_UP` rounding to 2 decimal places.

---

## Testing

| Category | Framework | Count | Coverage |
|----------|-----------|-------|----------|
| Unit tests | JUnit 5 | 14 | Service logic — upgrades, downgrades, edge cases, validation, parameterised |
| Integration tests | MockMvc | 9 | Full HTTP round-trips — 200, 400, 422 responses |
| BDD specs | Gherkin | 8 | Human-readable acceptance scenarios |
| **Total** | | **31+** | |

```bash
mvn test          # Run all tests
mvn test -pl .    # Unit + integration
```

---

## Project Structure

```
src/
├── main/java/com/teesnap/prorator/
│   ├── SubscriptionProratorApplication.java
│   ├── controller/
│   │   └── ProrationController.java
│   ├── service/
│   │   └── ProrationService.java
│   ├── dto/
│   │   ├── ProrationRequest.java        # Input (BigDecimal fields)
│   │   └── ProrationResponse.java       # Output (with remainingDays)
│   ├── model/
│   │   └── ChangeType.java              # UPGRADE | DOWNGRADE | NO_CHANGE
│   └── exception/
│       ├── ErrorResponse.java           # Standardised error record
│       ├── GlobalExceptionHandler.java  # @RestControllerAdvice
│       └── InvalidProrationException.java
├── main/resources/
│   ├── application.properties
│   └── static/index.html               # Frontend UI
└── test/
    ├── java/.../service/ProrationServiceTest.java
    ├── java/.../controller/ProrationControllerIntegrationTest.java
    └── resources/features/subscription_proration.feature
```

---

## Technologies

| Technology | Purpose |
|-----------|---------|
| Java 17 | Language |
| Spring Boot 3.2 | Application framework |
| Jakarta Validation | Declarative input constraints |
| BigDecimal | Financial-grade arithmetic |
| JUnit 5 | Unit & integration testing |
| Spring MockMvc | HTTP-layer testing |
| Gherkin | BDD acceptance specs |
| SLF4J + Logback | Structured logging |
| Maven | Build & dependency management |
| HTML / CSS / JS | Lightweight frontend |

---

## License

MIT — see [LICENSE](LICENSE) for details.
