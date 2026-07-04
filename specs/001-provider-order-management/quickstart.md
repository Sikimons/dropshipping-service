# Quickstart: Validación de Gestión de Órdenes para Proveedor

**Feature**: 001-provider-order-management
**Date**: 2026-06-27

Este documento describe cómo levantar el servicio localmente y ejecutar los escenarios de
validación end-to-end para confirmar que la funcionalidad de US-01 opera correctamente.

---

## Prerrequisitos

- Java 21 (JDK instalado y `JAVA_HOME` configurado)
- Maven 3.9.x (`mvn --version`)
- Docker Desktop corriendo (para Testcontainers y PostgreSQL local)
- Cliente HTTP: `curl`, Postman, o similar

---

## 1. Levantar el servicio localmente

```bash
# Desde la raíz del proyecto
mvn clean package -DskipTests

# Levantar PostgreSQL local (Docker)
docker run --rm -d \
  --name dropshipping-db \
  -e POSTGRES_DB=dropshipping \
  -e POSTGRES_USER=dropshipping \
  -e POSTGRES_PASSWORD=dropshipping \
  -p 5432:5432 \
  postgres:16

# Iniciar la aplicación
mvn spring-boot:run \
  -Dspring-boot.run.profiles=local
```

El servicio queda disponible en `http://localhost:8080`.

> **Seed data**: El perfil `local` activa las Flyway Repeatable Migrations en `db/seed/`,
> que insertan proveedores y órdenes de ejemplo preconfiguradas. Los IDs de estas órdenes
> se documentan en el archivo `R__02_seed_orders.sql` y pueden usarse directamente en los
> escenarios de validación a continuación.

---

## 2. Obtener un token JWT de proveedor

El sistema de autenticación es un prerrequisito externo. Para entornos de desarrollo, se asume
que existe un endpoint de autenticación o un token de prueba configurado en el perfil `local`.

```bash
# Ejemplo — ajustar según el sistema de autenticación del proyecto
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"proveedor-test","password":"test123"}' \
  | jq -r '.accessToken')

echo "Token: $TOKEN"
```

Para pruebas sin autenticación real, configurar `SKIP_AUTH=true` en el perfil `local` si
el proyecto lo permite.

---

## 3. Escenarios de Validación

### Escenario A: Visualizar órdenes asignadas (US1 — P1)

**Precondición**: Existe al menos una orden en estado PENDING asignada al proveedor autenticado
(insertar en BD con el `assigned_provider_id` del token JWT de prueba).

```bash
curl -s -X GET "http://localhost:8080/api/v1/providers/me/orders" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Accept: application/json" | jq .
```

**Resultado esperado**:
- HTTP 200
- Array con al menos una orden
- Cada orden contiene: `orderId`, `productCode`, `productDescription`, `quantity`,
  `deliveryAddress` (con calle, ciudad, región, código postal, país), `customerContact`
  (nombre y teléfono), `expectedDispatchDate`, `status: "PENDING"`

**Validar campo por campo** que la respuesta cumple con el contrato en
`contracts/dropshipping-api.yml` → schema `ProviderOrderView`.

---

### Escenario B: Aceptar una orden con fecha estimada válida (US2 — P1)

**Precondición**: `ORDER_ID` es el UUID de una orden en estado PENDING del proveedor.

```bash
ORDER_ID="550e8400-e29b-41d4-a716-446655440000"  # reemplazar

curl -s -X POST \
  "http://localhost:8080/api/v1/providers/me/orders/${ORDER_ID}/accept" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"estimatedDispatchDate":"2026-07-15"}' | jq .
```

**Resultado esperado**:
- HTTP 200
- `status: "ACCEPTED"`
- `estimatedDispatchDate: "2026-07-15"`
- Verificar en BD: tabla `order_audit_log` tiene una nueva entrada con `new_status = 'ACCEPTED'`,
  `actor_id` = id del proveedor, `timestamp` reciente.
- Verificar que el analista recibió la notificación (revisar log del servicio o sistema de
  notificaciones del entorno).

---

### Escenario C: Aceptar con fecha pasada (validación de invariante)

```bash
curl -s -X POST \
  "http://localhost:8080/api/v1/providers/me/orders/${ORDER_ID}/accept" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"estimatedDispatchDate":"2020-01-01"}' | jq .
```

**Resultado esperado**:
- HTTP 400
- `code: "INVALID_DISPATCH_DATE"`

---

### Escenario D: Rechazar una orden con motivo (US3 — P1)

**Precondición**: `ORDER_ID_2` es el UUID de otra orden PENDING (diferente a la aceptada en B).

```bash
ORDER_ID_2="661e9511-f30c-52e5-b827-557766551111"  # reemplazar

curl -s -X POST \
  "http://localhost:8080/api/v1/providers/me/orders/${ORDER_ID_2}/reject" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"rejectionReason":"No contamos con stock disponible del producto para la fecha esperada."}' \
  | jq .
```

**Resultado esperado**:
- HTTP 200
- `status: "REJECTED"`
- `rejectionReason: "No contamos con stock disponible del producto para la fecha esperada."`
- Verificar en BD: tabla `order_audit_log` tiene una nueva entrada con `new_status = 'REJECTED'`.
- Verificar que el equipo comercial recibió la alerta (revisar log o sistema de notificaciones).

---

### Escenario E: Intentar modificar una orden ya aceptada (idempotencia/conflicto)

```bash
# Intentar rechazar la orden que ya fue ACCEPTED en el escenario B
curl -s -X POST \
  "http://localhost:8080/api/v1/providers/me/orders/${ORDER_ID}/reject" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"rejectionReason":"Intento inválido de rechazo sobre orden ya aceptada."}' | jq .
```

**Resultado esperado**:
- HTTP 409
- `code: "INVALID_ORDER_STATE_TRANSITION"`

---

### Escenario F: Rechazar sin motivo (validación de campo obligatorio)

```bash
curl -s -X POST \
  "http://localhost:8080/api/v1/providers/me/orders/${ORDER_ID_2}/reject" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"rejectionReason":""}' | jq .
```

**Resultado esperado**:
- HTTP 400
- `code: "INVALID_REJECTION_REASON"`

---

## 4. Ejecutar el Suite de Tests BDD

```bash
# Todos los tests (unit + integration + functional)
mvn verify

# Solo tests funcionales (Cucumber)
mvn verify -Dtest=*FunctionalTest

# Solo tests unitarios
mvn test -Dtest=*UnitTest

# Solo tests de integración
mvn verify -Dtest=*IntegrationTest
```

El reporte de JaCoCo queda en `target/site/jacoco/index.html`. Verificar:
- Cobertura global ≥ 80%
- Ninguna clase de producción por debajo del 80%

---

## 5. Verificar Arquitectura Limpia (ArchUnit)

Los tests de ArchUnit se ejecutan como parte del ciclo `mvn test`. Si hay violaciones de la
Regla de Dependencia (una clase de `domain` importando algo de `infrastructure`), el build
fallará con un mensaje explícito indicando qué clase viola qué regla.

```bash
mvn test -Dtest=CleanArchitectureRulesTest
```

---

## Referencias

- Contrato OpenAPI: `contracts/dropshipping-api.yml`
- Modelo de datos: `data-model.md`
- Decisiones de tecnología: `research.md`
- Especificación: `spec.md`
