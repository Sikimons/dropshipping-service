-- =============================================================================
-- Seed: Sample Dropshipping Orders (6 rows)
-- Flyway Repeatable Migration — dev/local profiles only
-- ON CONFLICT DO UPDATE makes this idempotent (safe for Flyway re-runs)
-- =============================================================================

-- Provider A: 2 PENDING orders
INSERT INTO dropshipping_orders (
    id, product_code, product_description, quantity,
    delivery_street, delivery_city, delivery_region, delivery_postal_code, delivery_country,
    customer_name, customer_phone, customer_email,
    expected_dispatch_date, special_conditions,
    status, assigned_provider_id, created_at, updated_at
) VALUES
(
    '10000000-0000-0000-0000-000000000001',
    'PROD-001', 'Silla ergonómica de oficina', 2,
    'Av. Providencia 1234, Piso 3', 'Santiago', 'Metropolitana', '7500000', 'CL',
    'Juan Pérez', '+56912345678', 'juan.perez@email.com',
    '2026-07-10', 'Entregar en horario de oficina (9:00-18:00)',
    'PENDING', '11111111-1111-1111-1111-111111111111',
    now(), now()
),
(
    '10000000-0000-0000-0000-000000000002',
    'PROD-002', 'Escritorio de pie ajustable', 1,
    'Calle Las Condes 567', 'Santiago', 'Metropolitana', '7550000', 'CL',
    'María González', '+56987654321', 'maria.g@email.com',
    '2026-07-15', NULL,
    'PENDING', '11111111-1111-1111-1111-111111111111',
    now(), now()
),
-- Provider A: 2 ACCEPTED orders
(
    '10000000-0000-0000-0000-000000000003',
    'PROD-003', 'Monitor 4K UltraWide', 3,
    'Av. Vitacura 2200', 'Santiago', 'Metropolitana', '7630000', 'CL',
    'Carlos Ruiz', '+56911112222', NULL,
    '2026-07-08', NULL,
    'ACCEPTED', '11111111-1111-1111-1111-111111111111',
    now() - interval '2 days', now()
),
(
    '10000000-0000-0000-0000-000000000004',
    'PROD-004', 'Teclado mecánico inalámbrico', 5,
    'Paseo Bulnes 350', 'Santiago', 'Metropolitana', '8320000', 'CL',
    'Ana Torres', '+56933334444', 'ana.t@company.cl',
    '2026-07-12', 'Requiere factura',
    'ACCEPTED', '11111111-1111-1111-1111-111111111111',
    now() - interval '1 day', now()
),
-- Provider B: 2 REJECTED orders
(
    '10000000-0000-0000-0000-000000000005',
    'PROD-005', 'Webcam 1080p con micrófono', 10,
    'Av. Grecia 781', 'Santiago', 'Metropolitana', '7750000', 'CL',
    'Pedro Soto', '+56955556666', 'pedro.s@email.com',
    '2026-07-05', NULL,
    'REJECTED', '22222222-2222-2222-2222-222222222222',
    now() - interval '3 days', now()
),
(
    '10000000-0000-0000-0000-000000000006',
    'PROD-006', 'Auriculares con cancelación de ruido', 4,
    'Av. Kennedy 5413', 'Las Condes', 'Metropolitana', '7560000', 'CL',
    'Laura Vega', '+56977778888', NULL,
    '2026-07-20', NULL,
    'REJECTED', '22222222-2222-2222-2222-222222222222',
    now() - interval '1 day', now()
)
ON CONFLICT (id) DO UPDATE SET
    status             = EXCLUDED.status,
    estimated_dispatch_date = EXCLUDED.estimated_dispatch_date,
    rejection_reason   = EXCLUDED.rejection_reason,
    updated_at         = now();

-- Update ACCEPTED orders with estimated_dispatch_date
UPDATE dropshipping_orders SET estimated_dispatch_date = '2026-07-07'  WHERE id = '10000000-0000-0000-0000-000000000003';
UPDATE dropshipping_orders SET estimated_dispatch_date = '2026-07-11'  WHERE id = '10000000-0000-0000-0000-000000000004';

-- Update REJECTED orders with rejection_reason
UPDATE dropshipping_orders SET rejection_reason = 'No contamos con stock disponible del producto para la fecha esperada.'
    WHERE id = '10000000-0000-0000-0000-000000000005';
UPDATE dropshipping_orders SET rejection_reason = 'El proveedor no maneja este tipo de producto en la región solicitada.'
    WHERE id = '10000000-0000-0000-0000-000000000006';
