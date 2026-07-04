---
description: "Task list for 001-provider-order-management (v3 — remediations: C1 @Transactional fix, H1 SecurityConfig, H2 notification retry, H3 recipient config, M3 exception ordering)"
---

# Tasks: Gestión de Órdenes para Proveedor

**Input**: Design documents from `specs/001-provider-order-management/`

**Prerequisites**: plan.md ✅, spec.md ✅, research.md ✅, data-model.md ✅, contracts/ ✅

**Tests**: BDD tests (unit, integration, functional) son OBLIGATORIOS per Principio II de la
Constitución. Las tareas de test DEBEN crearse y DEBEN fallar ANTES de implementar.

**Organization**: Tareas agrupadas por user story para permitir implementación y testing
independientes. Incluye seed data (`db/seed/`) y fixtures de test (`db/fixtures/`) añadidos
al plan en la actualización del 2026-06-27.

## Format: `[ID] [P?] [Story?] Description`

- **[P]**: Puede ejecutarse en paralelo (archivos distintos, sin dependencias en tareas incompletas)
- **[Story]**: User story a la que pertenece (US1, US2, US3)
- Cada tarea incluye ruta exacta al archivo

## Path Conventions

- Source: `src/main/java/com/dropshipping/`
- Tests: `src/test/java/com/dropshipping/`
- BDD features: `src/test/resources/features/`
- DB schema migrations: `src/main/resources/db/migration/`
- DB seed data (dev/local): `src/main/resources/db/seed/`
- Test SQL fixtures: `src/test/resources/db/fixtures/`
- Test SQL cleanup: `src/test/resources/db/cleanup.sql`
- OpenAPI contract: `src/main/resources/openapi/`

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Inicialización del proyecto Maven, estructura de paquetes, y configuración base.

- [X] T001 Initialize Maven project: `mvn archetype:generate` with `spring-boot-starter-parent` 3.3.x, Java 21, groupId `com.dropshipping`, artifactId `dropshipping-service`; create directory layout src/main/java, src/test/java, src/main/resources/db/migration, src/main/resources/db/seed, src/main/resources/openapi, src/test/resources/db/fixtures, src/test/resources/features
- [X] T002 Add all dependencies and plugins to pom.xml: spring-boot-starter-web, spring-boot-starter-data-jpa, spring-boot-starter-security, spring-boot-starter-validation, postgresql, flyway-core, junit-jupiter, mockito-core, cucumber-java + cucumber-spring + cucumber-junit-platform-engine (v7.x), testcontainers-postgresql (v1.20), archunit-junit5, jacoco-maven-plugin (haltOnFailure=true, per-class ≥ 80%, global ≥ 80%, exclude pattern `**/api/**,**/model/**` under generated sources), openapi-generator-maven-plugin (generate-sources phase, generator=spring, interfaceOnly=true, apiPackage=com.dropshipping.adapters.in.rest.api, modelPackage=com.dropshipping.adapters.in.rest.model)
- [X] T003 [P] Create Clean Architecture package structure under src/main/java/com/dropshipping/: domain/model/, domain/exception/, application/usecase/, application/port/in/, application/port/out/, adapters/in/rest/mapper/, adapters/out/persistence/, adapters/out/notification/, infrastructure/config/
- [X] T004 [P] Copy OpenAPI contract from specs/001-provider-order-management/contracts/dropshipping-api.yml to src/main/resources/openapi/dropshipping-api.yml; configure openapi-generator-maven-plugin to read from `${project.basedir}/src/main/resources/openapi/dropshipping-api.yml`
- [X] T005 [P] Configure src/main/resources/application.yml: spring.datasource (PostgreSQL, host/port/db from env vars), spring.jpa (hibernate.ddl-auto=validate, show-sql=false), spring.flyway (enabled=true, locations=classpath:db/migration), server.port=8080; add notification recipient config: `notification.analyst.email=${ANALYST_EMAIL:analyst@dropshipping.internal}` and `notification.commercial-team.email=${COMMERCIAL_TEAM_EMAIL:commercial@dropshipping.internal}` — both MUST be set as env vars in production; default values are for local development only
- [X] T006 [P] Configure src/main/resources/application-dev.yml and src/main/resources/application-local.yml: override spring.flyway.locations to `classpath:db/migration,classpath:db/seed` so Flyway Repeatable Migrations in db/seed/ only run in dev and local profiles
- [X] T007 [P] Configure src/test/resources/application-test.yml: spring.flyway.locations=classpath:db/migration (seed NOT loaded in tests — fixtures loaded explicitly via @Sql), Testcontainers datasource auto-config via @DynamicPropertySource, spring.security.filter.enabled=false for unit/integration test contexts

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Schema DDL, seed data, test fixtures, domain model, ports, JPA entities, and
cross-cutting infrastructure that MUST be complete before user story work begins.

**⚠️ CRITICAL**: No user story work can begin until this phase is complete.

- [X] T008 Create src/main/resources/db/migration/V1__create_dropshipping_orders.sql: DDL for `dropshipping_orders` table with all columns from data-model.md (id UUID PK, product_code, product_description, quantity CHECK>0, delivery_street/city/region/postal_code/country, customer_name/phone/email, expected_dispatch_date DATE, special_conditions TEXT, status VARCHAR(20) CHECK IN ('PENDING','ACCEPTED','REJECTED') DEFAULT 'PENDING', assigned_provider_id UUID, estimated_dispatch_date DATE nullable, rejection_reason TEXT nullable, created_at/updated_at TIMESTAMPTZ); create index idx_orders_provider_status ON (assigned_provider_id, status)
- [X] T009 [P] Create src/main/resources/db/migration/V2__create_order_audit_log.sql: DDL for `order_audit_log` table (id UUID PK, order_id UUID FK→dropshipping_orders, previous_status VARCHAR(20), new_status VARCHAR(20), actor_id UUID, actor_type VARCHAR(50) DEFAULT 'PROVIDER', timestamp TIMESTAMPTZ DEFAULT now(), metadata JSONB); create index idx_audit_order_id ON (order_id)
- [X] T010 [P] Create src/main/resources/db/seed/R__01_seed_providers.sql: SQL comment block documenting the fixed UUIDs used as provider identifiers in seed data (e.g., `-- Provider A: '11111111-...'`, `-- Provider B: '22222222-...'`); no INSERT needed since providers are managed externally by the auth system — this file serves as the single reference for seed UUIDs convention
- [X] T011 [P] Create src/main/resources/db/seed/R__02_seed_orders.sql: INSERT 6 sample rows into `dropshipping_orders` using the UUIDs documented in R__01: 2 PENDING orders (assigned to Provider A), 2 ACCEPTED orders (with estimatedDispatchDate set, assigned to Provider A), 2 REJECTED orders (with rejectionReason set, assigned to Provider B); use ON CONFLICT (id) DO UPDATE to make the script idempotent (Flyway repeatable migrations re-run on checksum change)
- [X] T012 [P] Create src/test/resources/db/fixtures/provider-test-fixture.sql: single SQL comment block documenting fixed UUID `PROV-TEST-UUID = 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa'` used across all integration tests; no INSERT since provider identity is JWT-derived — file serves as convention documentation for test consistency
- [X] T013 [P] Create src/test/resources/db/fixtures/order-test-fixture.sql: INSERT 3 rows into `dropshipping_orders` covering the 3 required states for integration tests: one PENDING order (id=`bbb...`), one ACCEPTED order (id=`ccc...`, estimatedDispatchDate set), one REJECTED order (id=`ddd...`, rejectionReason set) — all assigned to `PROV-TEST-UUID`; full field values matching data-model.md required fields
- [X] T014 [P] Create src/test/resources/db/cleanup.sql: DELETE FROM order_audit_log; DELETE FROM dropshipping_orders; — used with @Sql(executionPhase=AFTER_TEST_METHOD) to restore clean state between integration tests
- [X] T015 [P] Create src/main/java/com/dropshipping/domain/model/OrderStatus.java: enum PENDING, ACCEPTED, REJECTED; no external imports
- [X] T016 [P] Create src/main/java/com/dropshipping/domain/model/DeliveryAddress.java (immutable value object: street, city, region, postalCode, country — all-args constructor, no setters, equals/hashCode by value) and src/main/java/com/dropshipping/domain/model/CustomerContact.java (name required, phone required, email nullable — same pattern)
- [X] T017 [P] Create domain exceptions in src/main/java/com/dropshipping/domain/exception/: OrderNotFoundException.java (orderId in message), InvalidOrderStateTransitionException.java (orderId + currentStatus + attemptedAction), InvalidDispatchDateException.java (attempted date in message), InvalidRejectionReasonException.java (carries invalidValue field) — all extend RuntimeException, zero framework imports; creating all exceptions here (Phase 2) ensures GlobalExceptionHandler (T024) and RejectOrderUseCase (T050) can reference them at creation time
- [X] T018 Create output port interfaces in src/main/java/com/dropshipping/application/port/out/: OrderRepositoryPort.java (Optional<DropshippingOrder> findByIdAndProviderId(UUID,UUID); List<DropshippingOrder> findAllByProviderId(UUID,OrderStatus); DropshippingOrder saveOrderAndAudit(DropshippingOrder order, OrderAuditEntry audit)), OrderAuditRepositoryPort.java (void save(OrderAuditEntry) — used internally by OrderPersistenceAdapter, NOT called directly from use cases), NotificationPort.java (void notifyOrderAccepted(UUID orderId, UUID providerId, LocalDate estimatedDate, String analystEmail); void notifyOrderRejected(UUID orderId, UUID providerId, String reason, String commercialTeamEmail)); NOTE: `saveOrderAndAudit` is the ONLY write method on OrderRepositoryPort — use cases call this single atomic method; the adapter implements it with @Transactional to guarantee order+audit atomicity without importing Spring annotations into the application layer
- [X] T019 [P] Create input port interfaces in src/main/java/com/dropshipping/application/port/in/: GetProviderOrdersPort.java (List<DropshippingOrder> getOrders(UUID providerId, OrderStatus filter)), AcceptOrderPort.java (DropshippingOrder accept(UUID orderId, UUID providerId, LocalDate estimatedDispatchDate)), RejectOrderPort.java (DropshippingOrder reject(UUID orderId, UUID providerId, String rejectionReason))
- [X] T020 [P] Create JPA entities in src/main/java/com/dropshipping/adapters/out/persistence/: DeliveryAddressEmbeddable.java (@Embeddable), CustomerContactEmbeddable.java (@Embeddable), OrderJpaEntity.java (@Entity table=dropshipping_orders, embeds address+contact as @Embedded, status @Enumerated(STRING)), OrderAuditJpaEntity.java (@Entity table=order_audit_log, metadata stored as String/JSONB)
- [X] T021 [P] Create Spring Data JPA repositories in src/main/java/com/dropshipping/adapters/out/persistence/: OrderJpaRepository.java (extends JpaRepository<OrderJpaEntity,UUID>, findByIdAndAssignedProviderId, findAllByAssignedProviderIdOrderByExpectedDispatchDateAsc, findAllByAssignedProviderIdAndStatusOrderByExpectedDispatchDateAsc), OrderAuditJpaRepository.java (extends JpaRepository<OrderAuditJpaEntity,UUID>)
- [X] T022 [P] Create NotificationAdapter.java in src/main/java/com/dropshipping/adapters/out/notification/: @Component, implements NotificationPort, inject `@Value("${notification.analyst.email}") String analystEmail` and `@Value("${notification.commercial-team.email}") String commercialTeamEmail`; implement retry logic: try → log success; on exception, sleep 1s and retry once; on second failure, log a STRUCTURED error record (SLF4J MDC or JSON log line) containing orderId, notificationType, recipientEmail, and failedAt timestamp for manual review; methods MUST be non-throwing — permanent failure logs error but does NOT rethrow (prevents audit transaction rollback)
- [X] T023 [P] Create src/main/java/com/dropshipping/infrastructure/config/ApplicationConfig.java: @Configuration with @Bean methods wiring GetProviderOrdersUseCase, AcceptOrderUseCase, RejectOrderUseCase — inject ports via constructor parameters; inject `@Value("${notification.analyst.email}") String analystEmail` and `@Value("${notification.commercial-team.email}") String commercialTeamEmail` and pass them into NotificationAdapter constructor (or @Value directly on NotificationAdapter fields — either is valid); and OpenApiConfig.java for SpringDoc configuration if needed
- [X] T024 [P] Create GlobalExceptionHandler.java in src/main/java/com/dropshipping/adapters/in/rest/: @RestControllerAdvice mapping OrderNotFoundException→404 (code: "ORDER_NOT_FOUND"), InvalidOrderStateTransitionException→409 (code: "INVALID_ORDER_STATE_TRANSITION"), InvalidDispatchDateException→400 (code: "INVALID_DISPATCH_DATE"), InvalidRejectionReasonException→400 (code: "INVALID_REJECTION_REASON"); each returns ErrorResponse JSON per the OpenAPI contract schema (code, message, timestamp fields); InvalidRejectionReasonException is now available from T017 (Phase 2) so ALL four handlers can be written here at creation time
- [X] T025 [P] Create ArchUnit test src/test/java/com/dropshipping/architecture/CleanArchitectureRulesTest.java: JUnit 5 + ArchUnit rules — (1) domain/ must not import from application/, adapters/, or infrastructure/; (2) application/ must not import from adapters/ or infrastructure/; (3) adapters/ must not import from infrastructure/ (except via config); (4) classes in application/ must not import org.springframework.* or jakarta.persistence.* (enforces C1: use cases MUST be framework-free); all using ArchUnit fluent API with descriptive rule names; rule 4 will catch any future @Transactional annotation added to a use case class

- [X] T025b [P] Create SecurityConfig.java in src/main/java/com/dropshipping/infrastructure/config/: @Configuration @EnableWebSecurity; define SecurityFilterChain @Bean that: (1) disables CSRF (stateless REST), (2) requires authentication on /api/v1/** paths, (3) adds a JWT filter (OncePerRequestFilter subclass, e.g. JwtAuthenticationFilter) that extracts Bearer token from Authorization header, validates the signature/expiry (placeholder: log and reject if invalid), extracts the `providerId` claim, and sets a UsernamePasswordAuthenticationToken in SecurityContextHolder with providerId as principal; ProviderOrderController reads this via Authentication.getName(); configure session as STATELESS; without this bean, Spring Security blocks all API requests in production with 401

**Checkpoint**: Foundation ready — all shared infrastructure, domain primitives, ports, JPA layer, seed data, test fixtures, security config, and ArchUnit rules are in place. User story implementation can now begin in parallel.

---

## Phase 3: User Story 1 - Visualización de Órdenes Asignadas (Priority: P1) 🎯 MVP

**Goal**: El proveedor autenticado puede ver la lista de todas sus órdenes Dropshipping asignadas
con todos los detalles requeridos, ordenadas por `expectedDispatchDate` ascendente.

**Independent Test**: `GET /api/v1/providers/me/orders` retorna HTTP 200 con array de órdenes,
cada una con los 10 campos requeridos por FR-001. Verificable sin US2/US3.

### Tests para User Story 1 (MANDATORY — escribir ANTES de implementar)

> **BDD Red→Green→Refactor**: Crear el test → Verificar que FALLA → Implementar → Verificar PASA

- [X] T026 [P] [US1] Create src/test/resources/features/ver_ordenes_asignadas.feature: Gherkin feature with 3 scenarios in Given/When/Then — (1) provider sees all assigned orders with required fields; (2) multiple orders sorted by expectedDispatchDate ascending; (3) provider with no orders sees empty array; reference FR-001 and SC-001 in comments
- [X] T027 [P] [US1] Create src/test/java/com/dropshipping/domain/model/DropshippingOrderUnitTest.java: BDD unit tests for aggregate root — Given a fully populated order When all getter attributes read Then values match constructor inputs; Given a valid order When status checked Then status is PENDING; zero Spring/JPA dependencies (pure JUnit 5)
- [X] T028 [P] [US1] Create src/test/java/com/dropshipping/application/usecase/GetProviderOrdersUseCaseUnitTest.java: BDD unit tests — Given provider with 3 PENDING orders When getOrders(providerId, null) called Then repository findAllByProviderId called once and all 3 returned; Given status filter ACCEPTED When getOrders called Then only ACCEPTED orders returned; Given no orders Then empty list returned; mock OrderRepositoryPort with Mockito
- [X] T029 [P] [US1] Create src/test/java/com/dropshipping/adapters/out/persistence/OrderPersistenceAdapterIntegrationTest.java: @Testcontainers + PostgreSQL — annotate with @Sql(scripts={"/db/fixtures/order-test-fixture.sql"}, executionPhase=BEFORE) and @Sql(scripts="/db/cleanup.sql", executionPhase=AFTER); Given fixture orders loaded When findAllByProviderId(PROV-TEST-UUID) Then returns orders sorted by expectedDispatchDate; Given different providerId Then returns empty list

### Implementación User Story 1

- [X] T030 [P] [US1] Create src/main/java/com/dropshipping/domain/model/DropshippingOrder.java: aggregate root with all 14 fields from data-model.md; all-args factory method or builder; no Spring/JPA imports; equals/hashCode by id; toString for logging
- [X] T031 [P] [US1] Create src/main/java/com/dropshipping/domain/model/OrderAuditEntry.java: immutable value object — id, orderId, previousStatus, newStatus, actorId, actorType, timestamp, metadata (Map<String,String>); all-args constructor; no external imports
- [X] T032 [US1] Implement GetProviderOrdersUseCase.java in src/main/java/com/dropshipping/application/usecase/: implements GetProviderOrdersPort; calls OrderRepositoryPort.findAllByProviderId(providerId, statusFilter); returns List<DropshippingOrder>; @Service annotation
- [X] T033 [US1] Implement OrderPersistenceAdapter.java in src/main/java/com/dropshipping/adapters/out/persistence/: @Repository, implements OrderRepositoryPort + OrderAuditRepositoryPort; implement findAllByProviderId (with and without status filter), findByIdAndProviderId, and saveOrderAndAudit(DropshippingOrder, OrderAuditEntry) — annotate saveOrderAndAudit with @Transactional (Spring import is legal here in the adapters layer); converts OrderJpaEntity ↔ DropshippingOrder domain object (private toJpa / toDomain mappers inside the adapter)
- [X] T034 [P] [US1] Create OrderApiMapper.java in src/main/java/com/dropshipping/adapters/in/rest/mapper/: maps DropshippingOrder → generated ProviderOrderView DTO; maps DeliveryAddress → generated DeliveryAddress DTO; maps CustomerContact → generated CustomerContact DTO; maps OrderStatus enum → generated OrderStatus string; pure static or Spring @Component mapper (no MapStruct dependency per YAGNI)
- [X] T035 [US1] Create ProviderOrderController.java in src/main/java/com/dropshipping/adapters/in/rest/: implements generated ProviderOrdersApi interface; inject GetProviderOrdersPort; extract providerId from SecurityContext (Authentication.getName() or JWT claim); implement getMyOrders(status) — call use case, map results via OrderApiMapper, return ResponseEntity<List<ProviderOrderView>>
- [X] T036 [P] [US1] Create Cucumber runner src/test/java/com/dropshipping/functional/ProviderOrderManagementFunctionalTest.java (@CucumberContextConfiguration, @SpringBootTest(webEnvironment=RANDOM_PORT), @Testcontainers, @Suite with features=classpath:features) and step definitions class for ver_ordenes_asignadas.feature using TestRestTemplate to call GET /api/v1/providers/me/orders with mock JWT header; use @Sql on runner for fixture setup/teardown

**Checkpoint**: User Story 1 fully functional. Run independently:
```bash
./gradlew test --tests "DropshippingOrderUnitTest,GetProviderOrdersUseCaseUnitTest"
./gradlew test --tests "OrderPersistenceAdapterIntegrationTest"
./gradlew test --tests "ProviderOrderManagementFunctionalTest" -Dcucumber.filter.tags="@view-orders"
```

---

## Phase 4: User Story 2 - Aceptación de Orden con Fecha Estimada (Priority: P1)

**Goal**: El proveedor acepta una orden PENDING con fecha estimada ≥ hoy. Estado → ACCEPTED,
audit log creado, analista notificado.

**Independent Test**: `POST /api/v1/providers/me/orders/{orderId}/accept` → HTTP 200 ACCEPTED;
HTTP 400 con fecha pasada; HTTP 409 con orden ya ACCEPTED. Audit entry en DB con actor + timestamp.

### Tests para User Story 2 (MANDATORY — escribir ANTES de implementar)

- [X] T037 [P] [US2] Create src/test/resources/features/aceptar_orden.feature: 4 BDD scenarios — (1) Given PENDING When accept with valid future date Then ACCEPTED + analista notificado; (2) Given accept with past date Then 400 INVALID_DISPATCH_DATE; (3) Given accept with missing date Then 400; (4) Given order already ACCEPTED When accept again Then 409 INVALID_ORDER_STATE_TRANSITION
- [X] T038 [P] [US2] Create src/test/java/com/dropshipping/application/usecase/AcceptOrderUseCaseUnitTest.java: BDD unit tests — Given PENDING order + valid future date When accept() called Then returns ACCEPTED order AND NotificationPort.notifyOrderAccepted called once AND audit entry returned; Given past date Then InvalidDispatchDateException thrown; Given ACCEPTED order Then InvalidOrderStateTransitionException thrown; mock all output ports with Mockito
- [X] T039 [P] [US2] Create src/test/java/com/dropshipping/adapters/in/rest/ProviderOrderControllerIntegrationTest.java with @SpringBootTest + @Testcontainers + @Sql fixture annotations: test POST /accept with valid body → 200 + body shows status ACCEPTED + estimatedDispatchDate; POST with past date → 400; POST on ACCEPTED order → 409; verify audit log entry created in DB via JdbcTemplate

### Implementación User Story 2

- [X] T040 [US2] Add accept() method to src/main/java/com/dropshipping/domain/model/DropshippingOrder.java: (1) validate status==PENDING else throw InvalidOrderStateTransitionException; (2) validate estimatedDispatchDate >= LocalDate.now() else throw InvalidDispatchDateException; (3) set status=ACCEPTED, estimatedDispatchDate, updatedAt=Instant.now(); (4) return new OrderAuditEntry(newUUID, id, PENDING, ACCEPTED, actorId, "PROVIDER", Instant.now(), Map.of("estimatedDispatchDate", date.toString()))
- [X] T041 [US2] Implement AcceptOrderUseCase.java in src/main/java/com/dropshipping/application/usecase/: implements AcceptOrderPort; NO @Transactional annotation (use case MUST NOT import org.springframework.*); steps: (1) load via OrderRepositoryPort.findByIdAndProviderId(orderId, providerId) else throw OrderNotFoundException; (2) call order.accept(estimatedDate, providerId) → returns auditEntry; (3) call OrderRepositoryPort.saveOrderAndAudit(order, auditEntry) — adapter handles atomicity with @Transactional; (4) NotificationPort.notifyOrderAccepted(orderId, providerId, estimatedDate, analystEmail); return updated order; the ArchUnit rule added in T025 will automatically block any future @Transactional import into this class
- [X] T042 [US2] Complete OrderPersistenceAdapter.java persistence for accept flow: confirm saveOrderAndAudit(DropshippingOrder, OrderAuditEntry) created in T033 correctly handles the ACCEPTED state — load JpaEntity by id, update status=ACCEPTED, estimatedDispatchDate, updatedAt, save via OrderJpaRepository; then INSERT audit entry via OrderAuditJpaRepository.save(auditJpaEntity); the @Transactional on saveOrderAndAudit guarantees both writes are atomic — if audit insert fails, the order update rolls back
- [X] T043 [US2] Implement acceptOrder() in ProviderOrderController.java in src/main/java/com/dropshipping/adapters/in/rest/: call AcceptOrderPort.accept(orderId, providerId, requestBody.getEstimatedDispatchDate()); map result via OrderApiMapper; return ResponseEntity<ProviderOrderView> HTTP 200
- [X] T044 [P] [US2] Add Cucumber step definitions for aceptar_orden.feature in src/test/java/com/dropshipping/functional/: reuse @SpringBootTest context from ProviderOrderManagementFunctionalTest.java; POST /api/v1/providers/me/orders/{orderId}/accept with mock JWT; assert HTTP status, response body status field, and audit log entry in DB

**Checkpoint**: US1 AND US2 independently functional. Run:
```bash
./gradlew test --tests "AcceptOrderUseCaseUnitTest"
./gradlew test --tests "ProviderOrderControllerIntegrationTest.*accept*"
./gradlew test --tests "ProviderOrderManagementFunctionalTest" -Dcucumber.filter.tags="@accept-order"
```

---

## Phase 5: User Story 3 - Rechazo de Orden con Motivo (Priority: P1)

**Goal**: El proveedor rechaza una orden PENDING con motivo (10-500 chars). Estado → REJECTED,
audit log creado, equipo comercial alertado en < 1 minuto.

**Independent Test**: `POST /api/v1/providers/me/orders/{orderId}/reject` → HTTP 200 REJECTED;
HTTP 400 con motivo corto/vacío; HTTP 409 con orden ya REJECTED. Audit entry en DB.

### Tests para User Story 3 (MANDATORY — escribir ANTES de implementar)

- [X] T045 [P] [US3] Create src/test/resources/features/rechazar_orden.feature: 4 BDD scenarios — (1) Given PENDING When reject with valid reason (≥10 chars) Then REJECTED + equipo comercial alertado; (2) Given empty reason Then 400 INVALID_REJECTION_REASON; (3) Given reason < 10 chars Then 400; (4) Given REJECTED order When reject again Then 409
- [X] T046 [P] [US3] Create src/test/java/com/dropshipping/application/usecase/RejectOrderUseCaseUnitTest.java: BDD unit tests — Given PENDING + valid reason When reject() called Then returns REJECTED AND NotificationPort.notifyOrderRejected called once; Given empty reason Then InvalidRejectionReasonException; Given reason.length < 10 Then InvalidRejectionReasonException; Given ACCEPTED order Then InvalidOrderStateTransitionException; mock all ports
- [X] T047 [P] [US3] Add reject test methods to src/test/java/com/dropshipping/adapters/in/rest/ProviderOrderControllerIntegrationTest.java: POST /reject with valid body → 200 + body shows REJECTED + rejectionReason; POST with short reason → 400; POST on REJECTED order → 409; verify audit log entry in DB

### Implementación User Story 3

- [X] T048 [P] [US3] Add reject() business logic to src/main/java/com/dropshipping/domain/model/DropshippingOrder.java: no new files needed — InvalidRejectionReasonException was created in T017 and GlobalExceptionHandler was updated in T024; verify both are resolvable from the reject() implementation; confirm unit tests in T046 reference these classes correctly
- [X] T049 [US3] Add reject() method to src/main/java/com/dropshipping/domain/model/DropshippingOrder.java: (1) validate status==PENDING else throw InvalidOrderStateTransitionException; (2) validate rejectionReason non-null and 10≤length≤500 else throw InvalidRejectionReasonException; (3) set status=REJECTED, rejectionReason, updatedAt=now(); (4) return OrderAuditEntry(newUUID, id, PENDING, REJECTED, actorId, "PROVIDER", Instant.now(), Map.of("rejectionReason", reason))
- [X] T050 [US3] Implement RejectOrderUseCase.java in src/main/java/com/dropshipping/application/usecase/: implements RejectOrderPort; NO @Transactional annotation (use case MUST NOT import org.springframework.*); steps: (1) load order via OrderRepositoryPort.findByIdAndProviderId(orderId, providerId) else throw OrderNotFoundException; (2) call order.reject(reason, providerId) → returns auditEntry; (3) call OrderRepositoryPort.saveOrderAndAudit(order, auditEntry) — adapter handles atomicity; (4) NotificationPort.notifyOrderRejected(orderId, providerId, reason, commercialTeamEmail); return updated order; same pattern as AcceptOrderUseCase (T041) — no framework imports anywhere in application/
- [X] T051 [US3] Confirm OrderPersistenceAdapter.java saveOrderAndAudit handles the REJECTED state: the same @Transactional method from T033/T042 is reused — it inspects the order's status and sets rejection_reason + updatedAt accordingly; save audit entry via OrderAuditJpaRepository with JSONB metadata `{"rejectionReason": "..."}` ; no new method needed — saveOrderAndAudit is the single write path for all state transitions
- [X] T052 [US3] Implement rejectOrder() in ProviderOrderController.java in src/main/java/com/dropshipping/adapters/in/rest/: call RejectOrderPort.reject(orderId, providerId, requestBody.getRejectionReason()); map via OrderApiMapper; return ResponseEntity<ProviderOrderView> HTTP 200
- [X] T053 [P] [US3] Add Cucumber step definitions for rechazar_orden.feature in src/test/java/com/dropshipping/functional/: reuse @SpringBootTest context; POST /api/v1/providers/me/orders/{orderId}/reject with mock JWT; assert HTTP status, body rejectionReason field, and audit log entry

**Checkpoint**: All 3 user stories independently functional. Run:
```bash
./gradlew test --tests "RejectOrderUseCaseUnitTest"
./gradlew test --tests "ProviderOrderControllerIntegrationTest"
./gradlew test --tests "ProviderOrderManagementFunctionalTest"
```

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Quality gates, documentation, and end-to-end validation.

- [X] T054 [P] Create src/test/java/com/dropshipping/domain/model/DeliveryAddressUnitTest.java and CustomerContactUnitTest.java: BDD unit tests for value object construction (valid inputs → correct state), equality semantics (two instances with same values → equal), and null/blank validation
- [ ] T055 Run complete BDD suite and confirm ALL Cucumber scenarios green across all 3 feature files: `./gradlew test --tests ProviderOrderManagementFunctionalTest`
- [ ] T056 [P] Verify JaCoCo coverage gate: `./gradlew check`; open build/reports/jacoco/test/html/index.html; confirm global ≥ 80% and no production class below 80%; confirm generated classes under `adapters/in/rest/api/` and `adapters/in/rest/model/` are excluded by the Gradle exclusion pattern configured in build.gradle
- [ ] T057 [P] Verify ArchUnit clean architecture rules: `./gradlew test --tests CleanArchitectureRulesTest`; confirm zero violations; confirm domain/ has no Spring/JPA imports, application/ has no adapter/infra imports
- [X] T058 [P] Create README.md at project root: prerequisites (Java 21, Docker), run instructions (bootRun with local profile for seed data), seed data note (R__*.sql auto-loaded in local profile), test commands (./gradlew test), JaCoCo report path, ArchUnit check command
- [ ] T059 Validate quickstart.md scenarios manually: start service with local profile (seed data pre-loaded), run the 6 curl scenarios from quickstart.md using seed order UUIDs from R__02_seed_orders.sql, confirm expected HTTP responses and audit log entries in DB

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies — start immediately
- **Foundational (Phase 2)**: Requires Phase 1 complete — BLOCKS all user stories
- **US1 (Phase 3)**: Requires Phase 2 complete — no dependency on US2/US3
- **US2 (Phase 4)**: Requires Phase 2 + US1 complete (DropshippingOrder.java created in T030 must exist before adding accept() in T040)
- **US3 (Phase 5)**: Requires Phase 2 + US1 complete (same DropshippingOrder.java); can proceed in parallel with US2 once T030 is done
- **Polish (Phase 6)**: Requires all 3 user stories complete

### User Story Dependencies

- **US1 (P1)**: Independent after Phase 2
- **US2 (P1)**: Depends on T030 (DropshippingOrder.java) from US1 — cannot start before T030 is committed
- **US3 (P1)**: Depends on T030 (same file) — can run in parallel with US2 after T030; coordinate merges for T049 (modifies DropshippingOrder.java like T040)

### Within Each User Story

1. BDD test files MUST exist and MUST fail before any implementation task
2. Domain model (aggregate root) before use cases
3. Use cases before adapters
4. Controller implementation last
5. Cucumber step definitions last (after HTTP layer works)

### Parallel Opportunities

| When | What can run in parallel |
|---|---|
| Phase 1 | T003, T004, T005, T006, T007 (all different files) |
| Phase 2 | T009–T014, T015–T017, T019–T025 (all [P]) |
| Phase 3 tests | T026, T027, T028, T029 (all [P]) |
| Phase 3 models | T030, T031 (different files) |
| Phase 4 tests | T037, T038, T039 (all [P]) |
| Phase 5 tests | T045, T046, T047 (all [P]) |
| US2 vs US3 | Phase 4 and Phase 5 can run on different developer branches after T030 merges |

---

## Parallel Execution Examples

### Phase 2 Foundation (launch all together)

```
Task: T009  — V2__create_order_audit_log.sql
Task: T010  — R__01_seed_providers.sql (seed UUID convention doc)
Task: T011  — R__02_seed_orders.sql (6 sample orders)
Task: T012  — provider-test-fixture.sql
Task: T013  — order-test-fixture.sql (3 states)
Task: T014  — cleanup.sql
Task: T015  — OrderStatus enum
Task: T016  — DeliveryAddress + CustomerContact
Task: T017  — Domain exceptions
Task: T019  — Input ports
Task: T020  — JPA entities
Task: T021  — JPA repositories
Task: T022  — NotificationAdapter stub
Task: T023  — ApplicationConfig + OpenApiConfig
Task: T024  — GlobalExceptionHandler
Task: T025  — CleanArchitectureRulesTest (ArchUnit)
```

### Phase 3 US1 Tests (launch all together)

```
Task: T026 — ver_ordenes_asignadas.feature
Task: T027 — DropshippingOrderUnitTest
Task: T028 — GetProviderOrdersUseCaseUnitTest
Task: T029 — OrderPersistenceAdapterIntegrationTest (findByProviderId)
```

### Team Parallel After T030 Merges

```
Developer A → Phase 4 (US2 — accept order: T037–T044)
Developer B → Phase 5 (US3 — reject order: T045–T053)
```

---

## Implementation Strategy

### MVP First (US1 Only)

1. Phase 1: Setup
2. Phase 2: Foundational (CRITICAL — all stories blocked until complete)
3. Phase 3: User Story 1 (GET orders endpoint)
4. **VALIDATE**: Run T027–T029 tests independently
5. Deploy/demo — provider can view all assigned orders using pre-loaded seed data

### Incremental Delivery

1. Phase 1 + Phase 2 → Foundation + seed data ready
2. US1 (GET orders) → Test → MVP!
3. US2 (accept orders) → Test → Demo acceptance flow
4. US3 (reject orders) → Test → Feature complete
5. Phase 6: Polish → All quality gates green → Production ready

### Quickstart Validation Using Seed Data

After deploying with `--spring.profiles.active=local`:
- `R__02_seed_orders.sql` pre-loads 6 orders (2 PENDING for Provider A, 2 ACCEPTED, 2 REJECTED for Provider B)
- Use Provider A's JWT to test GET + accept scenarios (orders already PENDING)
- Use Provider B's JWT to test view scenarios for ACCEPTED/REJECTED orders
- UUIDs are documented in `R__01_seed_providers.sql` and `R__02_seed_orders.sql`

---

## Notes

- `[P]` = different files, no incomplete-task dependencies — run concurrently
- `[Story]` = maps task to user story for traceability
- T040 and T049 both modify DropshippingOrder.java — coordinate if US2/US3 developed in parallel
- JaCoCo exclusions for generated classes MUST be set in build.gradle (not deferred)
- `db/seed/` files are idempotent (ON CONFLICT DO UPDATE) — safe for Flyway repeatable migrations
- `db/fixtures/` files are loaded/cleaned per test via @Sql — never loaded at application startup
- ArchUnit failure and JaCoCo threshold failure are both hard build blockers — never bypass with `-DskipTests`
- Commit at each checkpoint (end of Phase 2, after each US), not after every individual task
