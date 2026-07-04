package com.dropshipping.domain.model;

import com.dropshipping.domain.exception.InvalidDispatchDateException;
import com.dropshipping.domain.exception.InvalidOrderStateTransitionException;
import com.dropshipping.domain.exception.InvalidRejectionReasonException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DropshippingOrderUnitTest {

    private static final UUID ORDER_ID = UUID.randomUUID();
    private static final UUID PROVIDER_ID = UUID.randomUUID();

    private DropshippingOrder pendingOrder;

    @BeforeEach
    void setUp() {
        pendingOrder = new DropshippingOrder(
                ORDER_ID, "PROD-001", "Test product", 2,
                new DeliveryAddress("Street 1", "City", "Region", "00001", "CL"),
                new CustomerContact("John Doe", "+56900000001", "john@test.com"),
                LocalDate.of(2026, 8, 1), null,
                OrderStatus.PENDING, PROVIDER_ID,
                null, null,
                Instant.now(), Instant.now()
        );
    }

    // --- Given a fully populated order ---

    @Test
    void givenFullyPopulatedOrder_whenAttributesRead_thenValuesMatchConstructorInputs() {
        assertEquals(ORDER_ID, pendingOrder.getId());
        assertEquals("PROD-001", pendingOrder.getProductCode());
        assertEquals("Test product", pendingOrder.getProductDescription());
        assertEquals(2, pendingOrder.getQuantity());
        assertEquals("Street 1", pendingOrder.getDeliveryAddress().getStreet());
        assertEquals("John Doe", pendingOrder.getCustomerContact().getName());
        assertEquals(LocalDate.of(2026, 8, 1), pendingOrder.getExpectedDispatchDate());
        assertEquals(PROVIDER_ID, pendingOrder.getAssignedProviderId());
    }

    @Test
    void givenNewOrder_whenStatusChecked_thenStatusIsPending() {
        assertEquals(OrderStatus.PENDING, pendingOrder.getStatus());
    }

    // --- Accept happy path ---

    @Test
    void givenPendingOrder_whenAcceptedWithValidFutureDate_thenStatusIsAccepted() {
        LocalDate futureDate = LocalDate.now().plusDays(7);
        OrderAuditEntry audit = pendingOrder.accept(futureDate, PROVIDER_ID);

        assertEquals(OrderStatus.ACCEPTED, pendingOrder.getStatus());
        assertEquals(futureDate, pendingOrder.getEstimatedDispatchDate());
        assertNotNull(audit);
        assertEquals(OrderStatus.ACCEPTED, audit.getNewStatus());
        assertEquals(OrderStatus.PENDING, audit.getPreviousStatus());
        assertEquals(PROVIDER_ID, audit.getActorId());
    }

    @Test
    void givenPendingOrder_whenAcceptedWithToday_thenStatusIsAccepted() {
        LocalDate today = LocalDate.now();
        assertDoesNotThrow(() -> pendingOrder.accept(today, PROVIDER_ID));
        assertEquals(OrderStatus.ACCEPTED, pendingOrder.getStatus());
    }

    // --- Accept error cases ---

    @Test
    void givenPendingOrder_whenAcceptedWithPastDate_thenThrowsInvalidDispatchDateException() {
        assertThrows(InvalidDispatchDateException.class,
                () -> pendingOrder.accept(LocalDate.of(2020, 1, 1), PROVIDER_ID));
    }

    @Test
    void givenPendingOrder_whenAcceptedWithNullDate_thenThrowsInvalidDispatchDateException() {
        assertThrows(InvalidDispatchDateException.class,
                () -> pendingOrder.accept(null, PROVIDER_ID));
    }

    @Test
    void givenAcceptedOrder_whenAcceptedAgain_thenThrowsInvalidOrderStateTransitionException() {
        pendingOrder.accept(LocalDate.now().plusDays(1), PROVIDER_ID);
        assertThrows(InvalidOrderStateTransitionException.class,
                () -> pendingOrder.accept(LocalDate.now().plusDays(2), PROVIDER_ID));
    }

    // --- Reject happy path ---

    @Test
    void givenPendingOrder_whenRejectedWithValidReason_thenStatusIsRejected() {
        String reason = "No contamos con stock disponible para la fecha solicitada.";
        OrderAuditEntry audit = pendingOrder.reject(reason, PROVIDER_ID);

        assertEquals(OrderStatus.REJECTED, pendingOrder.getStatus());
        assertEquals(reason, pendingOrder.getRejectionReason());
        assertNotNull(audit);
        assertEquals(OrderStatus.REJECTED, audit.getNewStatus());
    }

    // --- Reject error cases ---

    @Test
    void givenPendingOrder_whenRejectedWithShortReason_thenThrowsInvalidRejectionReasonException() {
        assertThrows(InvalidRejectionReasonException.class,
                () -> pendingOrder.reject("Short", PROVIDER_ID));
    }

    @Test
    void givenPendingOrder_whenRejectedWithEmptyReason_thenThrowsInvalidRejectionReasonException() {
        assertThrows(InvalidRejectionReasonException.class,
                () -> pendingOrder.reject("", PROVIDER_ID));
    }

    @Test
    void givenPendingOrder_whenRejectedWithNullReason_thenThrowsInvalidRejectionReasonException() {
        assertThrows(InvalidRejectionReasonException.class,
                () -> pendingOrder.reject(null, PROVIDER_ID));
    }

    @Test
    void givenRejectedOrder_whenRejectedAgain_thenThrowsInvalidOrderStateTransitionException() {
        pendingOrder.reject("Motivo válido de más de diez caracteres.", PROVIDER_ID);
        assertThrows(InvalidOrderStateTransitionException.class,
                () -> pendingOrder.reject("Otro motivo válido de más de diez caracteres.", PROVIDER_ID));
    }

    // --- Equality ---

    @Test
    void givenTwoOrdersWithSameId_whenCompared_thenAreEqual() {
        DropshippingOrder another = new DropshippingOrder(
                ORDER_ID, "OTHER", "Other", 1,
                new DeliveryAddress("X", "Y", "Z", "0", "AR"),
                new CustomerContact("A", "+1", null),
                LocalDate.now(), null, OrderStatus.PENDING, PROVIDER_ID,
                null, null, Instant.now(), Instant.now()
        );
        assertEquals(pendingOrder, another);
    }
}
