-- =============================================================================
-- Test Fixture: Dropshipping Orders (3 rows — one per OrderStatus state)
-- Provider UUID: 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa' (PROV-TEST-UUID)
-- Loaded via @Sql(executionPhase = BEFORE_TEST_METHOD)
-- =============================================================================

INSERT INTO dropshipping_orders (
    id, product_code, product_description, quantity,
    delivery_street, delivery_city, delivery_region, delivery_postal_code, delivery_country,
    customer_name, customer_phone, customer_email,
    expected_dispatch_date, special_conditions,
    status, assigned_provider_id,
    estimated_dispatch_date, rejection_reason,
    created_at, updated_at
) VALUES
-- PENDING order
(
    'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
    'TEST-001', 'Producto de prueba PENDING', 1,
    'Calle Test 100', 'Test City', 'Test Region', '0000001', 'CL',
    'Test Customer', '+56900000001', 'test1@test.com',
    '2026-08-01', NULL,
    'PENDING',
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    NULL, NULL,
    '2026-06-01T00:00:00Z', '2026-06-01T00:00:00Z'
),
-- ACCEPTED order
(
    'cccccccc-cccc-cccc-cccc-cccccccccccc',
    'TEST-002', 'Producto de prueba ACCEPTED', 2,
    'Calle Test 200', 'Test City', 'Test Region', '0000002', 'CL',
    'Test Customer 2', '+56900000002', 'test2@test.com',
    '2026-08-05', 'Entregar de mañana',
    'ACCEPTED',
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    '2026-08-04', NULL,
    '2026-06-01T00:00:00Z', '2026-06-02T00:00:00Z'
),
-- REJECTED order
(
    'dddddddd-dddd-dddd-dddd-dddddddddddd',
    'TEST-003', 'Producto de prueba REJECTED', 3,
    'Calle Test 300', 'Test City', 'Test Region', '0000003', 'CL',
    'Test Customer 3', '+56900000003', NULL,
    '2026-08-10', NULL,
    'REJECTED',
    'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
    NULL, 'No contamos con stock disponible para la fecha solicitada.',
    '2026-06-01T00:00:00Z', '2026-06-03T00:00:00Z'
);
