# Research: Gestión de Órdenes para Proveedor

**Feature**: 001-provider-order-management
**Date**: 2026-06-27

---

## Decision 1: Lenguaje y Framework

**Decision**: Java 21 (LTS) + Spring Boot 3.3.x

**Rationale**: Java 21 es el LTS vigente con soporte extendido hasta 2031. Spring Boot 3.3.x
aprovecha las Virtual Threads (Project Loom) para operaciones de I/O sin bloqueo bajo el modelo
de programación imperativo estándar, sin introducir la complejidad de WebFlux. Esto simplifica la
implementación de los use cases respetando Clean Architecture.

**Alternatives considered**:
- Spring Boot + WebFlux (Project Reactor): mayor complejidad operacional; YAGNI para el volumen
  actual del servicio.
- Quarkus: ecosistema más pequeño; no hay razón técnica que justifique migrar desde Spring.

---

## Decision 2: Gestor de Dependencias / Build Tool

**Decision**: Maven 3.9.x con `spring-boot-starter-parent`

**Rationale**: Maven tiene integración nativa con `openapi-generator-maven-plugin`, que es el
plugin estándar para la generación de código a partir de contratos OpenAPI en el ecosistema Spring.
La ejecución del plugin en la fase `generate-sources` garantiza que los stubs se regeneren en
cada build, manteniendo la sincronía entre contrato e implementación.

**Alternatives considered**:
- Gradle: igualmente válido; se elige Maven por ser más convencional en proyectos Spring Boot
  en entornos corporativos y por la madurez del plugin oficial de OpenAPI Generator.

---

## Decision 3: Persistencia

**Decision**: PostgreSQL 16 + Spring Data JPA (Hibernate 6)

**Rationale**: PostgreSQL es el estándar de facto para microservicios con datos transaccionales.
El modelo de órdenes requiere ACID para garantizar consistencia del estado (PENDING → ACCEPTED /
REJECTED). JPA mapea directamente las entidades JPA del adaptador de salida sin contaminar el
dominio.

**Alternatives considered**:
- H2 en producción: solo adecuado para pruebas; descartado.
- MongoDB: no hay necesidad de esquema flexible; el modelo es relacional y con estado estricto.

---

## Decision 4: Estrategia de Estado de la Orden (State Machine)

**Decision**: Enum `OrderStatus` + validación explícita en el Use Case (no framework de estado)

**Rationale**: El ciclo de vida de la orden tiene exactamente dos transiciones válidas desde
PENDING (→ ACCEPTED, → REJECTED) y ninguna desde los estados finales. Implementar un framework
de máquina de estados (Spring State Machine) sería una violación de YAGNI. La validación en el
Use Case es clara, testeable y suficiente.

**Alternatives considered**:
- Spring State Machine: sobrecarga innecesaria para dos transiciones; aumenta la dependencia de
  framework en la capa de aplicación (violación de Clean Architecture).
- Patrón State con clases polimórficas: excesivo para dos estados finales.

---

## Decision 5: Mecanismo de Notificaciones

**Decision**: Puerto de salida `NotificationPort` (interfaz en la capa `application`) con
implementación inicial via Spring Events + adaptador de correo electrónico en `infrastructure`

**Rationale**: La especificación establece que el sistema de notificaciones ya existe. Se define
un puerto de salida abstracto (`NotificationPort`) para desacoplar completamente el dominio y la
aplicación del canal de notificación. La implementación inicial usa Spring Application Events
para desacoplar síncronamente el disparo de la notificación del flujo principal del Use Case,
con un adaptador concreto que invoca el servicio de notificación externo.

**Alternatives considered**:
- Kafka / RabbitMQ: válido para notificaciones asíncronas a escala; YAGNI para el alcance actual.
  El puerto abstracto permite migrar a mensajería sin cambiar el dominio ni los use cases.
- Llamada directa desde el Use Case al servicio de correo: viola DIP y SRP; acopla el use case
  a la infraestructura.

---

## Decision 6: Autenticación y Contexto del Proveedor

**Decision**: JWT Bearer Token — el `providerId` se extrae del token JWT en la capa de adaptador
REST (no en el use case)

**Rationale**: La especificación indica que la autenticación es un prerrequisito fuera del alcance
de US-01. El adaptador REST extrae el `providerId` del `SecurityContext` de Spring Security y lo
pasa como parámetro al use case. El use case nunca accede al contexto de seguridad directamente
(respeta DIP y la separación de capas).

**Alternatives considered**:
- API Key: menos seguro; no integra con el portal.
- Session-based: stateful; no adecuado para un microservicio REST.

---

## Decision 7: BDD Testing Framework

**Decision**: Cucumber 7.x + JUnit 5 para pruebas funcionales; JUnit 5 + Mockito 5 para
unitarias; Spring Boot Test + Testcontainers 1.20 para integración

**Rationale**: Cucumber es el estándar de facto para BDD en Java con soporte completo de Gherkin
(Given/When/Then). Testcontainers levanta instancias reales de PostgreSQL para las pruebas de
integración del adaptador de persistencia, garantizando que las pruebas no dependan de bases de
datos en memoria con comportamiento diferente al de producción.

**Alternatives considered**:
- JBehave: menos popular, ecosistema más pequeño.
- H2 para integración: comportamiento divergente de PostgreSQL en constraints y tipos específicos.

---

## Decision 8: Registro de Auditoría

**Decision**: Tabla `order_audit_log` separada de `dropshipping_orders`; cada evento de cambio
de estado genera una entrada inmutable

**Rationale**: El registro de auditoría es un requisito de trazabilidad (FR-009). Mantenerlo en
una tabla separada permite consultas de historial sin impactar el rendimiento de las consultas
principales de órdenes. Las entradas son inmutables (INSERT only, sin UPDATE ni DELETE).

**Alternatives considered**:
- Columnas adicionales en `dropshipping_orders` (accepted_by, rejected_by): solo captura el
  último actor; pierde el historial completo si se agrega más transiciones en el futuro.
- Envers (Hibernate Auditing): viable pero introduce dependencia adicional; la tabla manual
  es más explícita y controlable.

---

## Decision 9: Cobertura y Calidad

**Decision**: JaCoCo Maven Plugin con `haltOnFailure=true`, umbral per-class ≥ 80% y global ≥ 80%;
ArchUnit para verificar las reglas de dependencia de Clean Architecture en el test suite

**Rationale**: Mandatorio según el Principio V de la Constitución. ArchUnit permite expresar las
reglas de Clean Architecture como tests JUnit, integrándose en el ciclo de build estándar sin
herramientas externas adicionales.

**Alternatives considered**:
- Checkstyle / SpotBugs: complementarios pero no reemplazan la verificación de dependencias
  estructurales de ArchUnit.
- SonarQube: útil como herramienta de CI adicional pero no reemplaza JaCoCo para umbrales de
  build.

---

## Decision 10: Estrategia de Datos Pre-cargados (Seed Data)

**Decision**: Flyway **Repeatable Migrations** (`R__*.sql`) para seed data de desarrollo/local;
SQL fixtures con `@Sql` de Spring para integration/functional tests.

**Estructura**:
```
src/main/resources/db/
├── migration/             # Flyway versionado (DDL — siempre activo)
│   ├── V1__create_dropshipping_orders.sql
│   └── V2__create_order_audit_log.sql
└── seed/                  # Flyway repeatable (datos — solo perfiles dev y local)
    ├── R__01_seed_providers.sql    # Proveedores de prueba preconfigurados
    └── R__02_seed_orders.sql       # Órdenes Dropshipping en distintos estados

src/test/resources/db/
├── fixtures/
│   ├── provider-test-fixture.sql   # INSERT proveedor con UUID fijo para tests
│   └── order-test-fixture.sql      # INSERT órdenes PENDING/ACCEPTED/REJECTED para tests
└── cleanup.sql                     # DELETE * para limpieza entre integration tests
```

**Activación del seed en dev/local**: Configurar `spring.flyway.locations` en
`application-dev.yml` y `application-local.yml` para incluir `classpath:db/migration,
classpath:db/seed`. En producción y test, solo `classpath:db/migration`.

**Activación en tests**: Usar `@Sql(scripts = {"/db/fixtures/..."}, executionPhase = BEFORE_TEST_METHOD)`
y `@Sql(scripts = "/db/cleanup.sql", executionPhase = AFTER_TEST_METHOD)` en las clases de
integración para garantizar datos deterministas y aislamiento entre tests.

**Rationale**: Las Repeatable Migrations de Flyway se re-ejecutan cuando su checksum cambia,
lo que permite actualizar el seed de desarrollo sin crear una nueva migración versionada. Separar
los fixtures de test del seed de desarrollo garantiza que los tests sean independientes del perfil
activo y reproducibles en cualquier entorno (CI, local, staging).

**Alternatives considered**:
- `data.sql` de Spring Boot: menos control sobre el orden de ejecución; no integra con Flyway;
  se ejecuta siempre (no condicional por perfil).
- `@BeforeEach` con código Java para insertar datos: más verbose y más difícil de mantener;
  SQL explícito en fixture files es más legible y modificable sin recompilar.
- Liquibase: igualmente válido pero el proyecto ya usa Flyway; introducir dos herramientas
  de migración sería una violación de DRY.
