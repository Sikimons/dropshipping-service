<!-- SYNC IMPACT REPORT
Version change: N/A (initial ratification) → 1.0.0
Modified principles: N/A – initial adoption, all 5 principles defined for first time
Added sections:
  - Core Principles (5 principles)
  - Project Standards
  - Quality Gates
  - Governance
Removed sections: N/A
Templates requiring updates:
  - .specify/templates/plan-template.md ✅ No changes needed – Constitution Check section is already generic
  - .specify/templates/spec-template.md ✅ No changes needed – BDD Given/When/Then acceptance scenarios already present
  - .specify/templates/tasks-template.md ⚠️ Pending – tests marked as OPTIONAL in template but are NON-NEGOTIABLE per Principle II; update tasks-template to remove the "OPTIONAL" label on BDD test tasks and add JaCoCo report generation as a mandatory polish task
Follow-up TODOs:
  - TODO(JAVA_VERSION): Confirm and document the exact Java LTS version in Project Standards
  - TODO(BUILD_TOOL): Team must decide Maven vs Gradle and standardize; update Project Standards accordingly
  - TODO(ORG_PACKAGE): Replace [org] placeholder in package structure with actual organization identifier
-->

# Dropshipping Service Constitution

## Core Principles

### I. Clean Architecture (NON-NEGOTIABLE)

All code MUST be structured following Robert C. Martin's Clean Architecture:

- **Entities**: Core business objects with no framework dependencies. MUST contain pure domain
  logic only. MUST NOT import Spring, JPA, or any infrastructure library.
- **Use Cases (Interactors)**: Application-specific business rules. MUST depend only on Entities
  and port interfaces. MUST NOT depend on frameworks, databases, or delivery mechanisms.
- **Interface Adapters**: Controllers, Presenters, Repository implementations. MUST translate data
  between the Use Case format and external agent formats. MUST NOT contain business logic.
- **Frameworks & Drivers**: Spring Boot, JPA, REST, external HTTP clients. MUST appear only in
  the outermost layer (`infrastructure`).
- The **Dependency Rule** is absolute: source code dependencies MUST point inward only.
  Outer layers may depend on inner layers; inner layers MUST NOT know about outer layers.
- Package structure MUST reflect layer boundaries:
  `domain` → `application` → `adapters` → `infrastructure`.
- Static analysis (ArchUnit or equivalent) MUST enforce the Dependency Rule in CI.

**Rationale**: Isolating business logic from technology decisions protects core value as frameworks
evolve, enables independent testability of each layer, and enforces explicit contracts between
components.

### II. BDD Testing Strategy (NON-NEGOTIABLE)

All testing MUST follow Behavior-Driven Development (BDD) using Given/When/Then scenarios across
three mandatory levels:

- **Unit Tests** (`*UnitTest`): MUST cover every Entity, Use Case, domain service, and business
  rule in isolation. Test doubles (mocks/stubs) are permitted exclusively for outer-layer
  dependencies (ports, gateways).
- **Integration Tests** (`*IntegrationTest`): MUST verify interactions between layers
  (e.g., Use Case → Repository → Database). MUST use real infrastructure via Testcontainers or
  equivalent — in-memory substitutes are prohibited for integration scope.
- **Functional Tests** (`*FunctionalTest`): MUST validate complete user journeys end-to-end
  against the running service API. MUST be authored from the consumer perspective using BDD
  feature files (Cucumber or equivalent).
- All test scenarios MUST follow BDD syntax: `Given [context] / When [action] / Then [outcome]`.
- Tests MUST be written and MUST demonstrate failure **before** implementation begins
  (TDD-BDD hybrid: Red → Green → Refactor).
- Test file naming MUST include the level suffix: `*UnitTest`, `*IntegrationTest`,
  `*FunctionalTest`.

**Rationale**: BDD aligns tests with observable business behavior, produces living documentation
readable by non-technical stakeholders, and ensures the system does what was agreed — not just
what was coded.

### III. Software Craftsmanship Principles (NON-NEGOTIABLE)

All production code MUST comply with the following principles at every pull request:

- **SOLID**:
  - *Single Responsibility (SRP)*: Every class MUST have exactly one reason to change.
    A class that handles both business logic and persistence violates SRP.
  - *Open/Closed (OCP)*: Classes MUST be open for extension via abstraction and closed for
    modification. New behavior MUST be added through new implementations, not by editing existing
    classes.
  - *Liskov Substitution (LSP)*: Subtypes MUST be substitutable for their declared types without
    altering program correctness. Overrides MUST honor the base contract.
  - *Interface Segregation (ISP)*: Interfaces MUST be narrow and client-specific. Clients MUST
    NOT be forced to depend on methods they do not use.
  - *Dependency Inversion (DIP)*: High-level modules MUST NOT depend on low-level modules.
    Both MUST depend on abstractions (interfaces/ports). Concrete implementations MUST be injected.
- **DRY (Don't Repeat Yourself)**: Every piece of knowledge MUST have a single, authoritative
  representation in the codebase. Logic duplicated across classes or modules is a blocking
  violation.
- **YAGNI (You Aren't Gonna Need It)**: Code MUST NOT be added for speculative future
  requirements. Implement only what the current acceptance scenarios explicitly demand. Gold-plating
  is prohibited.

**Rationale**: These principles prevent tight coupling, reduce defect density, and keep the
codebase maintainable and extensible as the service grows and requirements change.

### IV. API First with OpenAPI (NON-NEGOTIABLE)

All REST APIs MUST follow the API First design approach:

- The OpenAPI contract (YAML, version 3.x) MUST be authored, reviewed, and approved **before**
  any implementation begins. The contract is the single source of truth.
- Implementation stubs and client code MUST be generated using `openapi-generator`
  (`openapi-generator-maven-plugin` or `openapi-generator-gradle-plugin`). Hand-written
  controllers for REST interfaces are prohibited.
- Contracts MUST be stored at `src/main/resources/openapi/` and MUST be version-controlled
  alongside the service source code.
- Contract changes MUST go through peer review before regeneration. Breaking changes (removing
  fields, changing types, renaming endpoints) MUST increment the API major version.
- API design MUST follow RESTful conventions: meaningful resource names (`/orders`, not
  `/getOrder`), correct HTTP verbs, standard HTTP status codes, and a consistent error response
  schema defined in the contract.
- Functional tests MUST validate the running service against the published OpenAPI contract
  (contract compliance testing).

**Rationale**: API First decouples consumer and producer teams, enables parallel development
against a stable interface, and guarantees the contract is always authoritative and current.

### V. Coverage & Quality Metrics (NON-NEGOTIABLE)

All code MUST meet the following measurable quality gates on every build:

- **Per-class coverage**: Every production class MUST achieve ≥ 80% line and branch coverage.
- **Global coverage**: The aggregate project coverage MUST be ≥ 80% (line and branch combined).
- **Tooling**: JaCoCo MUST be configured as the coverage instrumentation tool.
  The build MUST be configured to fail (`haltOnFailure = true`) when either threshold is not met.
- JaCoCo XML and HTML reports MUST be generated and published as CI artifacts on every build run.
- Exclusions (generated code, framework configuration classes, pure DTOs) MUST be explicitly
  declared in the JaCoCo configuration and MUST be peer-reviewed during pull request review.
- Coverage thresholds MUST NOT be reduced without a documented rationale and team approval.

**Rationale**: Quantitative coverage gates prevent untested code from reaching production, provide
objective CI/CD quality enforcement, and create accountability for test completeness.

## Project Standards

**Technology Stack** (to be finalized by team decision):

| Concern | Technology |
|---|---|
| Language | Java TODO(JAVA_VERSION): confirm LTS version |
| Framework | Spring Boot |
| Build Tool | TODO(BUILD_TOOL): Maven or Gradle — standardize per team |
| ORM | Spring Data JPA |
| API Generation | `openapi-generator-maven-plugin` or `-gradle-plugin` |
| BDD / Functional Tests | Cucumber + JUnit 5 |
| Unit / Integration Tests | JUnit 5 + Mockito + Testcontainers |
| Coverage | JaCoCo |
| Architecture Enforcement | ArchUnit |

**Package Structure** (Clean Architecture mapping):

```
src/main/java/com/TODO(ORG_PACKAGE)/dropshipping/
├── domain/           # Entities, value objects, domain events, domain services
├── application/      # Use cases, input/output ports (interfaces), application DTOs
├── adapters/         # REST controllers, JPA repository impls, external API clients
└── infrastructure/   # Spring configuration, JPA entities, bean wiring
```

**OpenAPI Contract Location**:

```
src/main/resources/openapi/
└── dropshipping-api.yml   # Primary OpenAPI 3.x contract (API First source of truth)
```

**Test Directory Layout**:

```
src/test/java/...
├── domain/        # *UnitTest — pure domain logic, no framework
├── application/   # *UnitTest — use cases with mocked ports
├── adapters/      # *IntegrationTest — layer wiring with Testcontainers
└── functional/    # *FunctionalTest — end-to-end BDD scenarios (Cucumber features)

src/test/resources/features/
└── *.feature      # Cucumber BDD feature files
```

## Quality Gates

The following gates MUST all pass before any feature branch is merged to main:

1. **Constitution Check**: Plan and implementation MUST be reviewed against all five principles.
   Any violation requires explicit justification in the plan's Complexity Tracking table.
2. **API Contract Review**: OpenAPI contract MUST be reviewed and approved before the
   implementation sprint begins. No implementation without an approved contract.
3. **BDD Tests Green**: All unit, integration, and functional tests MUST pass. BDD scenarios
   MUST be documented in Cucumber feature files and MUST be linked to acceptance criteria.
4. **Coverage Gate**: JaCoCo report MUST confirm per-class ≥ 80% and global ≥ 80%.
   Build MUST fail automatically if thresholds are not met.
5. **Craftsmanship Review**: Code review checklist MUST validate compliance with SOLID, DRY,
   and YAGNI. Violations are blocking — not advisory.
6. **Clean Architecture Compliance**: ArchUnit tests MUST confirm no inward dependency violations.
   Inner layers MUST NOT import outer layer classes. ArchUnit MUST run as part of the test suite.

## Governance

- This constitution supersedes all other coding conventions, style guides, and team agreements
  within this project. In case of conflict, the constitution prevails.
- **Amendment procedure**: (1) Author a written proposal with rationale and impact assessment,
  (2) obtain team approval (majority), (3) document a migration plan for existing non-compliant
  code, (4) increment the version according to the versioning policy below.
- **Versioning policy**:
  - MAJOR: Principle removal, redefinition, or backward-incompatible governance change.
  - MINOR: New principle or section added, or materially expanded guidance.
  - PATCH: Clarifications, wording improvements, typo fixes, non-semantic refinements.
- **Compliance review**: Every pull request MUST include a Constitution Check section in the
  implementation plan, explicitly confirming adherence to all five principles.
- **Automated enforcement**: CI/CD pipelines MUST enforce the JaCoCo coverage gate and ArchUnit
  architecture tests. Build failures MUST block merges — they MUST NOT be bypassed without
  team lead approval and a tracked exception.
- **Exception tracking**: Approved exceptions to any principle MUST be recorded in
  `specs/constitution-exceptions.md` with owner, date, reason, and expiry date.

**Version**: 1.0.0 | **Ratified**: 2026-06-27 | **Last Amended**: 2026-06-27
