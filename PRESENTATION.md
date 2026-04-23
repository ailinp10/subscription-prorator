# Subscription Prorator — Presentation

---

## Slide 1: Problem Statement

**Challenge:** When users switch subscription plans mid-billing-cycle, how do we calculate fair billing?

- A user on a **$10/month Basic** plan upgrades to **$30/month Premium** on **day 15** of a **30-day** cycle
- The system must **credit** unused old-plan value and **charge** for remaining new-plan days
- Expected result: **Net charge = $10.00**

**Goal:** Automate prorated billing to ensure accuracy and fairness.

---

## Slide 2: Solution Architecture

```
   Browser (HTML/JS)
         │
         │  POST /api/prorate (JSON)
         ▼
   ┌─────────────────────────┐
   │   ProrationController   │  ← Input validation
   │         │                │
   │   ProrationService      │  ← Business logic (BigDecimal precision)
   │         │                │
   │   GlobalExceptionHandler│  ← Structured error responses
   └─────────────────────────┘
         │
         ▼
   JSON Response (credit, charge, netCharge, changeType)
```

- **Layered Architecture:** Controller → Service → DTO / Model
- **Validation:** Jakarta Bean Validation + custom business rules
- **Error Handling:** Global @RestControllerAdvice

---

## Slide 3: Proration Logic

### Formula

```
remainingDays = totalDaysInCycle − dayOfChange
credit        = (remainingDays / totalDays) × oldPrice
charge        = (remainingDays / totalDays) × newPrice
netCharge     = charge − credit
```

### Applied to Test Case

| Step | Calculation | Result |
|------|------------|--------|
| Remaining Days | 30 − 15 | 15 |
| Credit | (15/30) × $10 | **$5.00** |
| Charge | (15/30) × $30 | **$15.00** |
| Net Charge | $15 − $5 | **$10.00** ✅ |

### Directions

| Net Charge | Meaning |
|-----------|---------|
| Positive | User pays (upgrade) |
| Negative | User gets refund (downgrade) |
| Zero | Same price |

---

## Slide 4: Demo Flow

1. **Open** → http://localhost:8080
2. **Enter** old plan price, new plan price, cycle days, day of change
3. **Click** "Calculate Proration"
4. **See** credit, charge, net charge, and change type badge
5. **Try** edge cases: downgrade, same price, last day, free plan

### API Demo (cURL)

```bash
curl -X POST http://localhost:8080/api/prorate \
  -H "Content-Type: application/json" \
  -d '{"oldPlanPrice":10,"newPlanPrice":30,"totalDaysInCycle":30,"dayOfChange":15}'
```

---

## Slide 5: Tools & Technologies

| Layer | Technology |
|-------|-----------|
| Language | Java 17 |
| Framework | Spring Boot 3.2 |
| Build | Maven |
| Validation | Jakarta Bean Validation |
| Precision | java.math.BigDecimal |
| Testing | JUnit 5, MockMvc |
| BDD | Gherkin Feature Files |
| Frontend | HTML5, CSS3, Vanilla JS |
| Logging | SLF4J + Logback |
| VCS | Git + GitHub |

### Quality Measures
- ✅ Input validation (annotations + business rules)
- ✅ Global exception handling
- ✅ Structured error responses
- ✅ Unit + integration tests
- ✅ BigDecimal for financial precision
- ✅ JavaDoc on all public methods
- ✅ Clean layered architecture

