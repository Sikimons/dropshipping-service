# Feature Specification: Gestión de Órdenes para Proveedor

**Feature Branch**: `001-provider-order-management`

**Created**: 2026-06-27

**Status**: Draft

**Input**: User Story US-01 — Como Proveedor, quiero ver mis órdenes asignadas y poder aceptarlas
o rechazarlas con una fecha estimada de despacho, para operar desde un solo canal sin depender
del correo.

**Sources**: entrevista_proveedor.md, analista_de_compras_y_logistica.md · R-01, R-02, R-03, R-32

---

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Visualización de Órdenes Asignadas (Priority: P1)

Como Proveedor, quiero ver en el portal todas las órdenes Dropshipping que me han sido asignadas,
con todos sus detalles, para conocer exactamente qué debo despachar sin necesidad de consultar el
correo electrónico.

**Why this priority**: Es el punto de entrada de toda la operativa del proveedor. Sin esta
visibilidad, no es posible aceptar ni rechazar órdenes. Entrega valor inmediato al eliminar la
dependencia del correo.

**Independent Test**: El proveedor puede iniciar sesión en el portal y ver una lista de órdenes
asignadas; cada orden muestra: código de producto, descripción, cantidad, dirección completa de
entrega, contacto del cliente, fecha esperada de despacho y condiciones especiales. Esta historia
es completamente verificable sin necesidad de que exista la funcionalidad de aceptar/rechazar.

**Acceptance Scenarios**:

1. **Given** que el sistema tiene una orden Dropshipping generada y asignada al proveedor,
   **When** el proveedor accede al portal de gestión de órdenes,
   **Then** la orden aparece en la lista del proveedor mostrando: código de producto, descripción
   del producto, cantidad solicitada, dirección completa de entrega, nombre y contacto del cliente,
   fecha esperada de despacho y condiciones especiales (si las hay).

2. **Given** que el proveedor tiene múltiples órdenes asignadas en distintos estados,
   **When** accede al portal,
   **Then** ve todas sus órdenes ordenadas por fecha esperada de despacho ascendente, con
   indicación clara del estado de cada una (Pendiente, Aceptado, Rechazado).

3. **Given** que el proveedor no tiene órdenes asignadas,
   **When** accede al portal,
   **Then** ve un mensaje informativo indicando que no hay órdenes pendientes por gestionar.

---

### User Story 2 - Aceptación de Orden con Fecha Estimada de Despacho (Priority: P1)

Como Proveedor, quiero poder aceptar una orden asignada e indicar una fecha estimada de despacho,
para que el analista de compras y logística sea informado y pueda coordinar la entrega al cliente.

**Why this priority**: La aceptación de la orden es la acción principal que desbloquea la
operación logística. Es co-prioritaria con la visualización, ya que sin ella el portal no
reemplaza al correo.

**Independent Test**: Dado que existe una orden en estado "Pendiente", el proveedor puede
aceptarla indicando una fecha estimada; la orden pasa a estado "Aceptado", se registra quién
realizó la acción y cuándo, y el analista recibe la notificación. Verificable de forma
independiente sin necesitar la funcionalidad de rechazo.

**Acceptance Scenarios**:

1. **Given** que existe una orden en estado "Pendiente" asignada al proveedor,
   **When** el proveedor selecciona "Aceptar" e ingresa una fecha estimada de despacho válida,
   **Then** la orden cambia a estado "Aceptado", se registra el identificador del proveedor
   (actor) y el timestamp exacto de la acción, y el analista de compras y logística recibe una
   notificación con los detalles de la aceptación y la fecha estimada de despacho.

2. **Given** que el proveedor intenta aceptar una orden sin ingresar una fecha estimada,
   **When** confirma la acción,
   **Then** el sistema le informa que la fecha estimada de despacho es obligatoria y no procesa
   la aceptación.

3. **Given** que el proveedor intenta aceptar una orden con una fecha estimada de despacho pasada,
   **When** confirma la acción,
   **Then** el sistema le informa que la fecha estimada debe ser igual o posterior a la fecha
   actual y no procesa la aceptación.

---

### User Story 3 - Rechazo de Orden con Motivo (Priority: P1)

Como Proveedor, quiero poder rechazar una orden asignada e indicar el motivo del rechazo, para
que el equipo comercial sea alertado de inmediato y pueda ofrecer una alternativa al cliente sin
demoras.

**Why this priority**: El rechazo es la contraparte de la aceptación y es igualmente crítico:
un rechazo sin alerta oportuna impacta directamente la experiencia del cliente final.

**Independent Test**: Dado que existe una orden en estado "Pendiente", el proveedor puede
rechazarla indicando un motivo; la orden pasa a estado "Rechazado" y el equipo comercial recibe
una alerta inmediata. Verificable independientemente de las historias de visualización y
aceptación.

**Acceptance Scenarios**:

1. **Given** que existe una orden en estado "Pendiente" asignada al proveedor,
   **When** el proveedor selecciona "Rechazar" e ingresa el motivo del rechazo,
   **Then** la orden cambia a estado "Rechazado", se registra el identificador del proveedor y
   el timestamp de la acción, y el equipo comercial recibe una alerta inmediata con los detalles
   de la orden rechazada y el motivo indicado.

2. **Given** que el proveedor intenta rechazar una orden sin ingresar el motivo,
   **When** confirma la acción,
   **Then** el sistema le informa que el motivo de rechazo es obligatorio y no procesa el rechazo.

3. **Given** que la alerta al equipo comercial falla por un error transitorio del sistema de
   notificaciones,
   **When** el rechazo es procesado,
   **Then** la orden queda registrada en estado "Rechazado" y el sistema reintenta el envío de
   la alerta al menos una vez; si el reintento también falla, el evento queda registrado para
   revisión manual.

---

### Edge Cases

- ¿Qué ocurre si el proveedor intenta aceptar o rechazar una orden que ya fue aceptada o
  rechazada por otro actor? → El sistema debe impedir la acción y mostrar el estado actual de la
  orden.
- ¿Qué sucede si el proveedor pierde la conectividad justo al confirmar la acción? → La
  operación no debe quedar en estado inconsistente; debe requerirse confirmación explícita antes
  de persistir el cambio de estado.
- ¿Qué ocurre si no existe un analista configurado para recibir la notificación de aceptación?
  → El sistema debe procesar el cambio de estado y registrar la falla de notificación para
  revisión administrativa.

---

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema DEBE mostrar al proveedor autenticado la lista de todas sus órdenes
  Dropshipping asignadas, incluyendo: código de producto, descripción, cantidad, dirección
  completa de entrega, nombre y contacto del cliente, fecha esperada de despacho y condiciones
  especiales.
- **FR-002**: El sistema DEBE permitir al proveedor aceptar una orden en estado "Pendiente"
  proporcionando obligatoriamente una fecha estimada de despacho igual o posterior a la fecha
  actual.
- **FR-003**: El sistema DEBE actualizar el estado de la orden a "Aceptado" y registrar el
  identificador del proveedor (actor) y el timestamp exacto de la acción de aceptación.
- **FR-004**: El sistema DEBE notificar al analista de compras y logística cuando una orden es
  aceptada por el proveedor, incluyendo los detalles de la orden y la fecha estimada de despacho.
- **FR-005**: El sistema DEBE permitir al proveedor rechazar una orden en estado "Pendiente"
  proporcionando obligatoriamente el motivo del rechazo.
- **FR-006**: El sistema DEBE actualizar el estado de la orden a "Rechazado" y registrar el
  identificador del proveedor (actor) y el timestamp exacto de la acción de rechazo.
- **FR-007**: El sistema DEBE enviar una alerta inmediata al equipo comercial cuando una orden es
  rechazada, incluyendo los detalles de la orden y el motivo de rechazo.
- **FR-008**: El sistema DEBE impedir que un proveedor acepte o rechace una orden que ya se
  encuentra en estado "Aceptado" o "Rechazado".
- **FR-009**: El sistema DEBE garantizar que cada cambio de estado quede registrado con trazabilidad
  completa (actor, acción, timestamp) para auditoría.

### Key Entities

- **Orden Dropshipping**: Representa el pedido de despacho asignado al proveedor. Atributos clave:
  código de producto, descripción, cantidad, dirección de entrega, contacto del cliente, fecha
  esperada, condiciones especiales, estado (Pendiente / Aceptado / Rechazado), historial de
  cambios de estado (actor + timestamp).
- **Proveedor**: Actor externo que opera a través del portal. Identificado unívocamente en el
  sistema y autenticado antes de cualquier operación.
- **Analista de Compras y Logística**: Receptor de notificaciones de aceptación de órdenes.
  Configurado en el sistema como destinatario asociado a cada orden o categoría de producto.
- **Equipo Comercial**: Receptor de alertas de rechazo. Configurado en el sistema como canal de
  escalamiento ante rechazos.
- **Registro de Auditoría**: Entrada inmutable que captura: identificador de orden, acción
  realizada, actor, timestamp y datos adicionales (fecha estimada para aceptación, motivo para
  rechazo).

---

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 100 % de las órdenes asignadas a un proveedor son visibles en el portal
  inmediatamente después de su generación, sin necesidad de consultar el correo electrónico.
- **SC-002**: Un proveedor puede completar la acción de aceptar o rechazar una orden en menos de
  2 minutos desde que accede al portal.
- **SC-003**: El cambio de estado de una orden (Pendiente → Aceptado o Rechazado) se refleja en
  el sistema en menos de 5 segundos luego de la confirmación del proveedor.
- **SC-004**: El 100 % de los cambios de estado quedan registrados con actor e identidad de
  timestamp para garantizar trazabilidad completa.
- **SC-005**: El analista de compras y logística recibe la notificación de aceptación en menos de
  1 minuto desde que el proveedor confirma la acción.
- **SC-006**: El equipo comercial recibe la alerta de rechazo en menos de 1 minuto desde que el
  proveedor confirma el rechazo.
- **SC-007**: La tasa de errores en el procesamiento de aceptaciones y rechazos es inferior al
  0,1 % en condiciones normales de operación.

---

## Assumptions

- El proveedor ya cuenta con un mecanismo de autenticación en el portal (la autenticación y
  gestión de sesiones está fuera del alcance de esta historia).
- La asignación de órdenes Dropshipping a proveedores es realizada por un proceso independiente
  (fuera del alcance de US-01); esta historia consume órdenes ya asignadas.
- El portal al que se hace referencia es una interfaz web accesible desde navegador de escritorio
  y móvil; el desarrollo de aplicación nativa está fuera del alcance.
- El sistema de notificaciones (correo u otro canal) a analistas y equipo comercial ya existe;
  esta historia solo dispara eventos hacia ese sistema.
- "Condiciones especiales" de una orden son definidas en el momento de creación de la orden por
  el equipo interno; el proveedor las visualiza pero no las modifica.
- Los destinatarios de notificación (analista, equipo comercial) están configurados en el sistema
  previo al despliegue de esta funcionalidad.
- Se asume disponibilidad de conectividad estable en el portal; la sincronización offline queda
  fuera del alcance de esta versión.
