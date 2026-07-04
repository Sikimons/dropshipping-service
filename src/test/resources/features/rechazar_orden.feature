# FR-003, FR-006, SC-003, SC-005, SC-006 — Provider rejects order with reason
@reject-order
Feature: Rechazo de orden Dropshipping

  Background:
    Given el proveedor está autenticado con UUID "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    And las órdenes de prueba están pre-cargadas en la base de datos

  @reject-order-success
  Scenario: El proveedor rechaza una orden PENDING con motivo válido
    When el proveedor rechaza la orden "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb" con motivo "No contamos con stock disponible del producto para la fecha solicitada."
    Then la respuesta tiene código HTTP 200
    And el estado de la orden en la respuesta es "REJECTED"
    And el motivo de rechazo en la respuesta es "No contamos con stock disponible del producto para la fecha solicitada."

  @reject-order-empty-reason
  Scenario: El proveedor rechaza sin proporcionar motivo
    When el proveedor rechaza la orden "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb" con motivo ""
    Then la respuesta tiene código HTTP 400
    And el código de error en la respuesta es "INVALID_REJECTION_REASON"

  @reject-order-short-reason
  Scenario: El proveedor rechaza con un motivo demasiado corto
    When el proveedor rechaza la orden "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb" con motivo "Corto"
    Then la respuesta tiene código HTTP 400
    And el código de error en la respuesta es "INVALID_REJECTION_REASON"

  @reject-order-conflict
  Scenario: El proveedor intenta rechazar una orden ya REJECTED
    When el proveedor rechaza la orden "dddddddd-dddd-dddd-dddd-dddddddddddd" con motivo "Motivo de rechazo válido con más de 10 caracteres."
    Then la respuesta tiene código HTTP 409
    And el código de error en la respuesta es "INVALID_ORDER_STATE_TRANSITION"
