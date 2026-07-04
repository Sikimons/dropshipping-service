# FR-002, FR-005, SC-002 — Provider accepts order with estimated dispatch date
@accept-order
Feature: Aceptación de orden Dropshipping

  Background:
    Given el proveedor está autenticado con UUID "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    And las órdenes de prueba están pre-cargadas en la base de datos

  @accept-order-success
  Scenario: El proveedor acepta una orden PENDING con fecha estimada válida
    When el proveedor acepta la orden "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb" con fecha estimada "2026-09-01"
    Then la respuesta tiene código HTTP 200
    And el estado de la orden en la respuesta es "ACCEPTED"
    And la fecha estimada en la respuesta es "2026-09-01"

  @accept-order-past-date
  Scenario: El proveedor intenta aceptar con una fecha pasada
    When el proveedor acepta la orden "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb" con fecha estimada "2020-01-01"
    Then la respuesta tiene código HTTP 400
    And el código de error en la respuesta es "INVALID_DISPATCH_DATE"

  @accept-order-null-date
  Scenario: El proveedor intenta aceptar sin proporcionar fecha estimada
    When el proveedor acepta la orden "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb" sin fecha estimada
    Then la respuesta tiene código HTTP 400

  @accept-order-conflict
  Scenario: El proveedor intenta aceptar una orden que ya está ACCEPTED
    When el proveedor acepta la orden "cccccccc-cccc-cccc-cccc-cccccccccccc" con fecha estimada "2026-09-01"
    Then la respuesta tiene código HTTP 409
    And el código de error en la respuesta es "INVALID_ORDER_STATE_TRANSITION"
