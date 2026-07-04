-- Test cleanup — executed after each integration test method
DELETE FROM order_audit_log;
DELETE FROM dropshipping_orders;
