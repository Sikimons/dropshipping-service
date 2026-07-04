# FR-001, SC-001 — Provider views assigned orders with all required fields
@view-orders
Feature: Visualización de órdenes asignadas al proveedor

  Background:
    Given el proveedor está autenticado con UUID "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"
    And las órdenes de prueba están pre-cargadas en la base de datos

  @view-orders-all-fields
  Scenario: El proveedor ve sus órdenes con todos los campos requeridos
    When el proveedor consulta sus órdenes asignadas
    Then la respuesta tiene código HTTP 200
    And la respuesta contiene al menos una orden
    And cada orden tiene los campos: orderId, productCode, productDescription, quantity, deliveryAddress, customerContact, expectedDispatchDate, status, createdAt, updatedAt

  @view-orders-sorted
  Scenario: Las órdenes están ordenadas por expectedDispatchDate ascendente
    When el proveedor consulta sus órdenes asignadas
    Then la respuesta tiene código HTTP 200
    And las órdenes están ordenadas por expectedDispatchDate ascendente

  @view-orders-empty
  Scenario: Un proveedor sin órdenes asignadas ve una lista vacía
    Given un proveedor sin órdenes asignadas con UUID "ffffffff-ffff-ffff-ffff-ffffffffffff"
    When el proveedor sin órdenes consulta sus órdenes
    Then la respuesta tiene código HTTP 200
    And la respuesta contiene una lista vacía
