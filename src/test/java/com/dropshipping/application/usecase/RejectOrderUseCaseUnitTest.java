package com.dropshipping.application.usecase;

import com.dropshipping.application.port.out.NotificationPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.exception.InvalidOrderStateTransitionException;
import com.dropshipping.domain.exception.InvalidRejectionReasonException;
import com.dropshipping.domain.exception.OrderNotFoundException;
import com.dropshipping.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RejectOrderUseCaseUnitTest {

    @Mock private OrderRepositoryPort orderRepository;
    @Mock private NotificationPort notificationPort;

    private RejectOrderUseCase useCase;
    private static final UUID ORDER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID PROVIDER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final String VALID_REASON = "No contamos con stock disponible para la fecha solicitada.";

    @BeforeEach
    void setUp() {
        useCase = new RejectOrderUseCase(orderRepository, notificationPort);
    }

    private DropshippingOrder pendingOrder() {
        return new DropshippingOrder(
                ORDER_ID, "PROD-001", "Test", 1,
                new DeliveryAddress("S", "C", "R", "P", "CL"),
                new CustomerContact("N", "+1", null),
                LocalDate.now().plusDays(10), null,
                OrderStatus.PENDING, PROVIDER_ID, null, null,
                Instant.now(), Instant.now()
        );
    }

    @Test
    void givenPendingOrderAndValidReason_whenReject_thenOrderIsRejectedAndNotificationSent() {
        DropshippingOrder order = pendingOrder();
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));
        when(orderRepository.saveOrderAndAudit(any(), any())).thenAnswer(inv -> inv.getArgument(0));

        DropshippingOrder result = useCase.reject(ORDER_ID, PROVIDER_ID, VALID_REASON);

        assertEquals(OrderStatus.REJECTED, result.getStatus());
        verify(notificationPort, times(1)).notifyOrderRejected(ORDER_ID, PROVIDER_ID, VALID_REASON);
        verify(orderRepository, times(1)).saveOrderAndAudit(any(), any());
    }

    @Test
    void givenEmptyReason_whenReject_thenThrowsInvalidRejectionReasonException() {
        DropshippingOrder order = pendingOrder();
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidRejectionReasonException.class,
                () -> useCase.reject(ORDER_ID, PROVIDER_ID, ""));
        verify(notificationPort, never()).notifyOrderRejected(any(), any(), any());
    }

    @Test
    void givenShortReason_whenReject_thenThrowsInvalidRejectionReasonException() {
        DropshippingOrder order = pendingOrder();
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidRejectionReasonException.class,
                () -> useCase.reject(ORDER_ID, PROVIDER_ID, "Short"));
    }

    @Test
    void givenAcceptedOrder_whenReject_thenThrowsInvalidOrderStateTransitionException() {
        DropshippingOrder order = pendingOrder();
        order.accept(LocalDate.now().plusDays(1), PROVIDER_ID);
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderStateTransitionException.class,
                () -> useCase.reject(ORDER_ID, PROVIDER_ID, VALID_REASON));
    }

    @Test
    void givenNonExistentOrder_whenReject_thenThrowsOrderNotFoundException() {
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class,
                () -> useCase.reject(ORDER_ID, PROVIDER_ID, VALID_REASON));
    }
}
