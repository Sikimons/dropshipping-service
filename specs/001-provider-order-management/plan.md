# Implementation Plan: Gestión de Órdenes para Proveedor

**Branch**: `001-provider-order-management` | **Date**: 2026-06-27 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `specs/001-provider-order-management/spec.md`

---

## Summary

Implementar un endpoint REST que permita al proveedor autenticado listar sus órdenes Dropshipping
asignadas, aceptarlas con una fecha estimada de despacho, o rechazarlas con un motivo. El servicio
se construye en Java 21 + Spring Boot 3.3 siguiendo Clean Architecture estricta, con el contrato
OpenAPI como fuente de verdad (API First), BDD testing con Cucumber, y cobertura mínima del 80%
validada por JaCoCo.

---

## Technical Context

**Language/Version**: Java 21 (LTS)

**Primary Dependencies**:
- Spring Boot 3.3.x (Web, Data JPA, Security, Validation)
- openapi-generator-maven-plugin 7.x (generación de stubs desde contrato)
- Cucumber 7.x + JUnit 5 (BDD funcional)
- Mockito 5.x (mocks en unit tests)
- Testcontainers 1.20 (PostgreSQL real en integration tests)
- ArchUnit 1.x (validación de Clean Architecture en CI)
- JaCoCo Maven Plugin (cobertura con umbrales de build)

**Storage**: PostgreSQL 16 — tablas `dropshipping_orders` y `order_audit_log`

**Testing**:
- Unit: JUnit 5 + Mockito → `*UnitTest`
- Integration: JUnit 5 + Spring Boot Test + Testcontainers → `*IntegrationTest`
- Functional/BDD: Cucumber + JUnit 5 + Spring Boot Test → `*FunctionalTest` + `.feature` files

**Target Platform**: Linux server / JVM (microservicio REST)

**Project Type**: Web service (REST API — backend only)

**Performance Goals**: Respuesta < 500ms p95 bajo carga normal; notificaciones en < 1 min (SC-005, SC-006)

**Constraints**: Stubs REST generados con openapi-generator; sin controladores escritos a mano;
cobertura global ≥ 80% y per-class ≥ 80%; build falla si umbrales no se cumplen

**Scale/Scope**: US-01 (3 user stories, 9 functional requirements); se implementa el bounded
context de gestión de órdenes por proveedor

---

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Verificación | Estado |
|---|---|---|
| **I. Clean Architecture** | Capas `domain → application → adapters → infrastructure`; Regla de Dependencia enforced por ArchUnit; dominio sin imports de Spring/JPA | ✅ PASS |
| **II. BDD Testing** | 3 niveles obligatorios: `*UnitTest` (dominio + use cases), `*IntegrationTest` (adaptadores + Testcontainers), `*FunctionalTest` (Cucumber end-to-end); feature files en Gherkin Given/When/Then; TDD Red→Green→Refactor | ✅ PASS |
| **III. SOLID/DRY/YAGNI** | SRP: cada clase tiene una responsabilidad; DIP: use cases dependen de puertos (interfaces), no implementaciones; YAGNI: estado simple con enum (sin framework de state machine); DRY: lógica de validación centralizada en el aggregate | ✅ PASS |
| **IV. API First + OpenAPI** | Contrato `contracts/dropshipping-api.yml` aprobado antes de implementar; stubs generados con `openapi-generator-maven-plugin`; ningún controller escrito a mano | ✅ PASS |
| **V. Coverage + JaCoCo** | JaCoCo configurado con `haltOnFailure=true`; umbral per-class ≥ 80% y global ≥ 80%; exclusiones explícitas (clases generadas por openapi-generator); ArchUnit en test suite | ✅ PASS |

**Re-check post-Phase 1**: ✅ Todos los principios se mantienen. El modelo de datos y el contrato
OpenAPI son consistentes con las reglas de Clean Architecture. No hay violaciones de DIP.

---

## Project Structure

### Documentation (this feature)

```text
specs/001-provider-order-management/
├── spec.md              # Especificación de usuario (input)
├── plan.md              # Este archivo
├── research.md          # Decisiones tecnológicas (Phase 0)
├── data-model.md        # Modelo de datos y esquema DB (Phase 1)
├── quickstart.md        # Guía de validación end-to-end (Phase 1)
├── contracts/
│   └── dropshipping-api.yml   # Contrato OpenAPI 3.0 (fuente de verdad)
├── checklists/
│   └── requirements.md        # Checklist de calidad de spec
└── tasks.md             # Generado por /speckit-tasks (siguiente paso)
```

### Source Code (repository root)

```text
src/
├── main/
│   ├── java/com/dropshipping/
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   ├── DropshippingOrder.java        # Aggregate root
│   │   │   │   ├── OrderStatus.java              # Enum: PENDING, ACCEPTED, REJECTED
│   │   │   │   ├── DeliveryAddress.java          # Value object (inmutable)
│   │   │   │   ├── CustomerContact.java          # Value object (inmutable)
│   │   │   │   └── OrderAuditEntry.java          # Value object (inmutable)
│   │   │   └── exception/
│   │   │       ├── OrderNotFoundException.java
│   │   │       ├── InvalidOrderStateTransitionException.java
│   │   │       └── InvalidDispatchDateException.java
│   │   ├── application/
│   │   │   ├── usecase/
│   │   │   │   ├── GetProviderOrdersUseCase.java
│   │   │   │   ├── AcceptOrderUseCase.java
│   │   │   │   └── RejectOrderUseCase.java
│   │   │   └── port/
│   │   │       ├── in/
│   │   │       │   ├── GetProviderOrdersPort.java   # Interface (input port)
│   │   │       │   ├── AcceptOrderPort.java         # Interface (input port)
│   │   │       │   └── RejectOrderPort.java         # Interface (input port)
│   │   │       └── out/
│   │   │           ├── OrderRepositoryPort.java     # Interface (output port)
│   │   │           ├── OrderAuditRepositoryPort.java
│   │   │           └── NotificationPort.java        # Interface (output port)
│   │   ├── adapters/
│   │   │   ├── in/
│   │   │   │   └── rest/
│   │   │   │       ├── ProviderOrderController.java  # Implementa la API generada
│   │   │   │       └── mapper/
│   │   │   │           └── OrderApiMapper.java       # domain ↔ API DTO
│   │   │   └── out/
│   │   │       ├── persistence/
│   │   │       │   ├── OrderJpaEntity.java
│   │   │       │   ├── OrderAuditJpaEntity.java
│   │   │       │   ├── OrderJpaRepository.java       # Spring Data JPA
│   │   │       │   ├── OrderAuditJpaRepository.java
│   │   │       │   └── OrderPersistenceAdapter.java  # Implementa puertos de salida
│   │   │       └── notification/
│   │   │           └── NotificationAdapter.java      # Implementa NotificationPort
│   │   └── infrastructure/
│   │       └── config/
│   │           ├── ApplicationConfig.java            # Wiring de use cases
│   │           └── OpenApiConfig.java
│   └── resources/
│       ├── openapi/
│       │   └── dropshipping-api.yml                  # Contrato (copiado desde specs/)
│       ├── db/
│       │   ├── migration/                            # Flyway migraciones versionadas (DDL — siempre run)
│       │   │   ├── V1__create_dropshipping_orders.sql   # Crea tabla dropshipping_orders
│       │   │   └── V2__create_order_audit_log.sql        # Crea tabla order_audit_log
│       │   └── seed/                                 # Flyway migraciones repetibles (datos — solo dev/local)
│       │       ├── R__01_seed_providers.sql              # Proveedores de prueba preconfigurados
│       │       └── R__02_seed_orders.sql                 # Órdenes Dropshipping de ejemplo (PENDING/ACCEPTED/REJECTED)
│       └── application.yml
└── test/
    ├── java/com/dropshipping/
    │   ├── domain/model/
    │   │   ├── DropshippingOrderUnitTest.java         # Aggregate root: transiciones de estado
    │   │   └── DeliveryAddressUnitTest.java           # Value object: validaciones
    │   ├── application/usecase/
    │   │   ├── GetProviderOrdersUseCaseUnitTest.java
    │   │   ├── AcceptOrderUseCaseUnitTest.java
    │   │   └── RejectOrderUseCaseUnitTest.java
    │   ├── adapters/
    │   │   ├── in/rest/
    │   │   │   └── ProviderOrderControllerIntegrationTest.java
    │   │   └── out/persistence/
    │   │       └── OrderPersistenceAdapterIntegrationTest.java
    │   ├── architecture/
    │   │   └── CleanArchitectureRulesTest.java        # ArchUnit rules
    │   └── functional/
    │       └── ProviderOrderManagementFunctionalTest.java   # Cucumber runner
    └── resources/
        ├── db/                                       # Fixtures SQL para tests (cargados con @Sql)
        │   ├── fixtures/
        │   │   ├── provider-test-fixture.sql             # INSERT proveedor de prueba con UUID fijo
        │   │   └── order-test-fixture.sql                # INSERT órdenes en estados PENDING, ACCEPTED, REJECTED
        │   └── cleanup.sql                               # DELETE * para limpieza entre integration tests
        ├── features/
        │   ├── ver_ordenes_asignadas.feature
        │   ├── aceptar_orden.feature
        │   └── rechazar_orden.feature
        └── application-test.yml
```

**Structure Decision**: Single project (Option 1). Backend REST microservice exclusivamente.
El portal frontend es un sistema separado que consume esta API. La estructura sigue las capas
de Clean Architecture: `domain`, `application`, `adapters`, `infrastructure`.

---

## Complexity Tracking

> No hay violaciones de la Constitución que requieran justificación.

---

## Phase 0: Research — Completed

Ver `research.md` para decisiones completas. Resumen de resoluciones clave:

| Ítem | Resolución |
|---|---|
| Lenguaje/Framework | Java 21 + Spring Boot 3.3.x |
| Build Tool | Maven 3.9.x + `openapi-generator-maven-plugin` |
| Persistencia | PostgreSQL 16 + Spring Data JPA (Hibernate 6) |
| State Machine | Enum `OrderStatus` + validación en Use Case (YAGNI) |
| Notificaciones | Puerto de salida `NotificationPort` + Spring Events |
| Autenticación | JWT Bearer — `providerId` extraído en adaptador REST |
| BDD Framework | Cucumber 7.x + JUnit 5 + Testcontainers |
| Auditoría | Tabla `order_audit_log` separada, inmutable |
| Seed Data | Flyway Repeatable Migrations (`R__*.sql`) en `db/seed/` para perfiles dev/local; fixtures `@Sql` para integration tests |
| Cobertura | JaCoCo + ArchUnit en test suite |

---

## Phase 1: Design — Completed

### Artefactos generados

| Artefacto | Ubicación | Estado |
|---|---|---|
| Modelo de datos | `data-model.md` | ✅ Completo |
| Contrato OpenAPI 3.0 | `contracts/dropshipping-api.yml` | ✅ Completo |
| Guía de validación | `quickstart.md` | ✅ Completo |

### Resumen de API (3 endpoints)

| Método | Endpoint | Operación | US |
|---|---|---|---|
| GET | `/api/v1/providers/me/orders` | Listar órdenes del proveedor | US1 |
| POST | `/api/v1/providers/me/orders/{orderId}/accept` | Aceptar orden | US2 |
| POST | `/api/v1/providers/me/orders/{orderId}/reject` | Rechazar orden | US3 |

### Decisiones de diseño clave

1. **URL design**: `/providers/me/orders` — el proveedor accede solo a sus propias órdenes;
   el `providerId` nunca va en la URL (se extrae del JWT), eliminando riesgos de autorización.

2. **Respuesta HTTP 200 en aceptar/rechazar**: Se retorna el estado actualizado de la orden,
   no 204, para que el cliente pueda confirmar visualmente el nuevo estado sin una segunda llamada.

3. **HTTP 409 Conflict** para transiciones de estado inválidas: semánticamente correcto
   (la orden existe pero hay un conflicto de estado), distinto del 400 que es para datos inválidos.

4. **Auditoría desacoplada**: El registro en `order_audit_log` se hace en el adaptador de
   persistencia como parte de la misma transacción DB que el cambio de estado de la orden,
   garantizando atomicidad sin complejidad de eventos distribuidos.

5. **Seed data con Flyway Repeatable Migrations**: Los datos preconfigurados se gestionan como
   migraciones repetibles de Flyway (`R__*.sql`) activadas solo en perfiles `dev` y `local`
   vía `spring.flyway.locations` en `application-dev.yml`. Los tests de integración usan
   SQL fixtures dedicados cargados con `@Sql` (no dependen del seed de desarrollo), garantizando
   aislamiento y reproducibilidad independientemente del perfil activo.

---

## Phase 2: Implementation Tasks

Ver `tasks.md` (generado por `/speckit-tasks`).

**Nota**: Las tareas de implementación siguen el orden: tests BDD (fail) → dominio → use cases
→ adaptadores → integración. La regla de no-merge sin coverage ≥ 80% se enforcea en el pipeline.
