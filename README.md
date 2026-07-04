# Dropshipping Service

Spring Boot 4.1.0 service implementing provider order management (US-01). Built with Clean Architecture, API First (OpenAPI 3.0), BDD testing, and JaCoCo coverage gates.

## Prerequisites

- Java 21 LTS
- Docker (for PostgreSQL via Testcontainers in integration/functional tests)
- PostgreSQL 15+ (for running the service locally)

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `dropshipping` | Database name |
| `DB_USERNAME` | *(required)* | Database username |
| `DB_PASSWORD` | *(required)* | Database password |
| `JWT_SECRET` | `dev-secret-key-32-chars-minimum-please` | JWT signing key (32+ chars, **override in production**) |
| `ANALYST_EMAIL` | `analyst@dropshipping.internal` | Notification recipient for accepted orders |
| `COMMERCIAL_TEAM_EMAIL` | `commercial@dropshipping.internal` | Notification recipient for rejected orders |

## Run the Service

```bash
# Generate OpenAPI stubs, compile, and start the service
./gradlew bootRun
```

Activate seed data (providers + sample orders) with the `dev` or `local` profile:

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

The seed data is in `src/main/resources/db/seed/` and loads automatically when the `dev` or `local` profile is active.

## Running Tests

### All tests (unit + integration + functional)

```bash
./gradlew test
```

Integration and functional tests require Docker — Testcontainers spins up a PostgreSQL container automatically.

### Only unit tests

```bash
./gradlew test --tests "*UnitTest"
```

### ArchUnit clean-architecture rules

```bash
./gradlew test --tests CleanArchitectureRulesTest
```

### BDD functional test suite (Cucumber)

```bash
./gradlew test --tests ProviderOrderManagementFunctionalTest
```

Cucumber HTML report: `build/cucumber-reports/report.html`

## Coverage Report (JaCoCo)

```bash
./gradlew check
```

Opens the report at:

```
build/reports/jacoco/test/html/index.html
```

The build fails if:
- Any class drops below 80% instruction coverage
- Global instruction coverage drops below 80%

Generated API stubs (`com.dropshipping.adapters.in.rest.api.*` and `com.dropshipping.adapters.in.rest.model.*`) are excluded from coverage gates.

## API Endpoints

All endpoints require a JWT Bearer token with the provider's UUID as the `sub` claim.

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/v1/providers/me/orders` | List orders assigned to the authenticated provider |
| `POST` | `/api/v1/providers/me/orders/{orderId}/accept` | Accept an order with estimated dispatch date |
| `POST` | `/api/v1/providers/me/orders/{orderId}/reject` | Reject an order with a mandatory reason |

OpenAPI contract: `src/main/resources/openapi/dropshipping-api.yml`

## Architecture

Clean Architecture (Robert C. Martin) with four layers:

```
domain/          ← entities, exceptions, value objects (no framework imports)
application/     ← use cases, port interfaces (no Spring, no JPA)
adapters/        ← REST controllers (generated), persistence, notifications
infrastructure/  ← Spring Boot config, security, JPA config
```

ArchUnit enforces the dependency rule at build time — see `CleanArchitectureRulesTest`.
