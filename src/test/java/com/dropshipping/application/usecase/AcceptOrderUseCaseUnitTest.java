package com.dropshipping.application.usecase;

import com.dropshipping.application.port.out.NotificationPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.exception.InvalidDispatchDateException;
import com.dropshipping.domain.exception.InvalidOrderStateTransitionException;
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
class AcceptOrderUseCaseUnitTest {

    @Mock private OrderRepositoryPort orderRepository;
    @Mock private NotificationPort notificationPort;

    private AcceptOrderUseCase useCase;
    private static final UUID ORDER_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
    private static final UUID PROVIDER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @BeforeEach
    void setUp() {
        useCase = new AcceptOrderUseCase(orderRepository, notificationPort);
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
    void givenPendingOrderAndValidFutureDate_whenAccept_thenOrderIsAcceptedAndNotificationSent() {
        LocalDate futureDate = LocalDate.now().plusDays(5);
        DropshippingOrder order = pendingOrder();
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));
        when(orderRepository.saveOrderAndAudit(any(), any())).thenAnswer(inv -> inv.getArgument(0));

        DropshippingOrder result = useCase.accept(ORDER_ID, PROVIDER_ID, futureDate);

        assertEquals(OrderStatus.ACCEPTED, result.getStatus());
        verify(notificationPort, times(1)).notifyOrderAccepted(ORDER_ID, PROVIDER_ID, futureDate);
        verify(orderRepository, times(1)).saveOrderAndAudit(any(), any());
    }

    @Test
    void givenOrderWithPastDate_whenAccept_thenThrowsInvalidDispatchDateException() {
        DropshippingOrder order = pendingOrder();
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidDispatchDateException.class,
                () -> useCase.accept(ORDER_ID, PROVIDER_ID, LocalDate.of(2020, 1, 1)));
        verify(notificationPort, never()).notifyOrderAccepted(any(), any(), any());
    }

    @Test
    void givenAlreadyAcceptedOrder_whenAccept_thenThrowsInvalidOrderStateTransitionException() {
        DropshippingOrder order = pendingOrder();
        order.accept(LocalDate.now().plusDays(1), PROVIDER_ID);
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.of(order));

        assertThrows(InvalidOrderStateTransitionException.class,
                () -> useCase.accept(ORDER_ID, PROVIDER_ID, LocalDate.now().plusDays(2)));
    }

    @Test
    void givenNonExistentOrder_whenAccept_thenThrowsOrderNotFoundException() {
        when(orderRepository.findByIdAndProviderId(ORDER_ID, PROVIDER_ID)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class,
                () -> useCase.accept(ORDER_ID, PROVIDER_ID, LocalDate.now().plusDays(1)));
    }
}
