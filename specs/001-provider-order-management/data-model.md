# Data Model: Gestión de Órdenes para Proveedor

**Feature**: 001-provider-order-management
**Date**: 2026-06-27

---

## Aggregate Root: DropshippingOrder

Representa una orden de despacho Dropshipping asignada a un proveedor. Es el único aggregate
de este bounded context. Toda modificación de estado pasa a través de este aggregate.

### Atributos del Dominio

| Campo | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `id` | UUID | Sí | Identificador único de la orden |
| `productCode` | String | Sí | Código de producto del catálogo |
| `productDescription` | String | Sí | Descripción legible del producto |
| `quantity` | Integer (≥1) | Sí | Unidades solicitadas |
| `deliveryAddress` | DeliveryAddress | Sí | Dirección completa de entrega (value object) |
| `customerContact` | CustomerContact | Sí | Contacto del cliente (value object) |
| `expectedDispatchDate` | LocalDate | Sí | Fecha esperada de despacho definida al crear la orden |
| `specialConditions` | String | No | Condiciones especiales de manejo o entrega (nullable) |
| `status` | OrderStatus | Sí | Estado actual: PENDING / ACCEPTED / REJECTED |
| `assignedProviderId` | UUID | Sí | Identificador del proveedor asignado |
| `estimatedDispatchDate` | LocalDate | No | Fecha estimada informada por el proveedor al aceptar |
| `rejectionReason` | String | No | Motivo de rechazo informado por el proveedor |
| `createdAt` | Instant | Sí | Timestamp de creación de la orden |
| `updatedAt` | Instant | Sí | Timestamp de la última modificación |

### Ciclo de Vida (State Machine)

```
          ┌─────────┐
          │ PENDING │  ← estado inicial al asignar la orden al proveedor
          └────┬────┘
               │
       ┌───────┴────────┐
       ▼                ▼
  ┌──────────┐    ┌──────────┐
  │ ACCEPTED │    │ REJECTED │   ← estados finales; no hay transición desde aquí
  └──────────┘    └──────────┘
```

**Reglas de transición** (validadas en el Use Case):
- PENDING → ACCEPTED: requiere `estimatedDispatchDate` no nulo y ≥ fecha actual.
- PENDING → REJECTED: requiere `rejectionReason` no nulo y no vacío (mínimo 10 caracteres).
- Cualquier transición desde ACCEPTED o REJECTED lanza `InvalidOrderStateTransitionException`.

### Invariantes del Dominio

- `quantity` DEBE ser mayor que cero.
- `estimatedDispatchDate` DEBE ser igual o posterior a la fecha actual al momento de aceptar.
- `rejectionReason` DEBE tener entre 10 y 500 caracteres al rechazar.
- Una orden en estado ACCEPTED o REJECTED NO puede volver a PENDING ni cambiar de estado.

---

## Value Object: DeliveryAddress

Dirección completa de entrega. Inmutable.

| Campo | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `street` | String | Sí | Calle, número, piso/departamento |
| `city` | String | Sí | Ciudad o municipio |
| `region` | String | Sí | Región, provincia o estado |
| `postalCode` | String | Sí | Código postal |
| `country` | String | Sí | País (código ISO 3166-1 alpha-2 o nombre completo) |

---

## Value Object: CustomerContact

Contacto del cliente final. Inmutable.

| Campo | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `name` | String | Sí | Nombre completo del cliente |
| `phone` | String | Sí | Teléfono de contacto |
| `email` | String | No | Correo electrónico del cliente (nullable) |

---

## Value Object: OrderAuditEntry

Entrada del registro de auditoría. Inmutable. No es parte del aggregate; vive en su propia
tabla y se crea únicamente a través de eventos de dominio.

| Campo | Tipo | Obligatorio | Descripción |
|---|---|---|---|
| `id` | UUID | Sí | Identificador único de la entrada |
| `orderId` | UUID | Sí | Referencia a la orden auditada |
| `previousStatus` | OrderStatus | Sí | Estado anterior a la transición |
| `newStatus` | OrderStatus | Sí | Nuevo estado después de la transición |
| `actorId` | UUID | Sí | Identificador del proveedor que realizó la acción |
| `actorType` | String | Sí | Tipo de actor (siempre `PROVIDER` en este contexto) |
| `timestamp` | Instant | Sí | Timestamp exacto de la acción (UTC) |
| `metadata` | Map<String,String> | No | Datos adicionales: `estimatedDispatchDate` o `rejectionReason` |

---

## Enum: OrderStatus

```
PENDING   → Estado inicial. La orden fue asignada al proveedor y espera gestión.
ACCEPTED  → El proveedor confirmó la orden e indicó fecha estimada de despacho.
REJECTED  → El proveedor rechazó la orden e indicó el motivo.
```

---

## Esquema de Base de Datos (PostgreSQL)

### Tabla: `dropshipping_orders`

```sql
CREATE TABLE dropshipping_orders (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_code            VARCHAR(100)    NOT NULL,
    product_description     TEXT            NOT NULL,
    quantity                INTEGER         NOT NULL CHECK (quantity > 0),
    -- DeliveryAddress (embedded)
    delivery_street         VARCHAR(255)    NOT NULL,
    delivery_city           VARCHAR(100)    NOT NULL,
    delivery_region         VARCHAR(100)    NOT NULL,
    delivery_postal_code    VARCHAR(20)     NOT NULL,
    delivery_country        VARCHAR(100)    NOT NULL,
    -- CustomerContact (embedded)
    customer_name           VARCHAR(150)    NOT NULL,
    customer_phone          VARCHAR(50)     NOT NULL,
    customer_email          VARCHAR(150),
    -- Order data
    expected_dispatch_date  DATE            NOT NULL,
    special_conditions      TEXT,
    status                  VARCHAR(20)     NOT NULL DEFAULT 'PENDING'
                                            CHECK (status IN ('PENDING','ACCEPTED','REJECTED')),
    assigned_provider_id    UUID            NOT NULL,
    estimated_dispatch_date DATE,
    rejection_reason        TEXT,
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT now()
);

CREATE INDEX idx_orders_provider_status
    ON dropshipping_orders (assigned_provider_id, status);
```

### Tabla: `order_audit_log`

```sql
CREATE TABLE order_audit_log (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id        UUID            NOT NULL REFERENCES dropshipping_orders(id),
    previous_status VARCHAR(20)     NOT NULL,
    new_status      VARCHAR(20)     NOT NULL,
    actor_id        UUID            NOT NULL,
    actor_type      VARCHAR(50)     NOT NULL DEFAULT 'PROVIDER',
    timestamp       TIMESTAMPTZ     NOT NULL DEFAULT now(),
    metadata        JSONB
);

CREATE INDEX idx_audit_order_id ON order_audit_log (order_id);
```

---

## Relaciones entre Entidades

```
DropshippingOrder (1) ──────────────── (*) OrderAuditEntry
  id                                       orderId (FK)

DropshippingOrder embeds:
  - DeliveryAddress  (columnas inline)
  - CustomerContact  (columnas inline)
```

Los value objects `DeliveryAddress` y `CustomerContact` se persisten como columnas embebidas
en `dropshipping_orders` (patrón `@Embeddable` de JPA), ya que no requieren identidad propia
ni son compartidos entre órdenes.

---

## Mapeo de Capas: Dominio vs. Persistencia

| Capa Dominio | Capa Persistencia (JPA) |
|---|---|
| `DropshippingOrder` (domain model) | `OrderJpaEntity` (`@Entity`) |
| `OrderAuditEntry` (value object) | `OrderAuditJpaEntity` (`@Entity`) |
| `DeliveryAddress` (value object) | `DeliveryAddressEmbeddable` (`@Embeddable`) |
| `CustomerContact` (value object) | `CustomerContactEmbeddable` (`@Embeddable`) |
| `OrderStatus` (enum) | `String` con `@Enumerated(EnumType.STRING)` |

El adaptador de persistencia (`OrderPersistenceAdapter`) es responsable de la conversión
bidireccional entre entidades JPA y modelos de dominio. El dominio NUNCA importa clases JPA.
