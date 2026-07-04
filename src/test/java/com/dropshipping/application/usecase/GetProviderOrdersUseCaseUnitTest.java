package com.dropshipping.application.usecase;

import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GetProviderOrdersUseCaseUnitTest {

    @Mock
    private OrderRepositoryPort orderRepository;

    private GetProviderOrdersUseCase useCase;
    private static final UUID PROVIDER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @BeforeEach
    void setUp() {
        useCase = new GetProviderOrdersUseCase(orderRepository);
    }

    private DropshippingOrder sampleOrder(UUID id, OrderStatus status) {
        return new DropshippingOrder(
                id, "PROD-001", "Description", 1,
                new DeliveryAddress("S", "C", "R", "P", "CL"),
                new CustomerContact("Name", "+1", null),
                LocalDate.now().plusDays(10), null,
                status, PROVIDER_ID, null, null,
                Instant.now(), Instant.now()
        );
    }

    @Test
    void givenProviderWith3PendingOrders_whenGetOrdersNoFilter_thenAllOrdersReturned() {
        List<DropshippingOrder> orders = List.of(
                sampleOrder(UUID.randomUUID(), OrderStatus.PENDING),
                sampleOrder(UUID.randomUUID(), OrderStatus.PENDING),
                sampleOrder(UUID.randomUUID(), OrderStatus.PENDING)
        );
        when(orderRepository.findAllByProviderId(PROVIDER_ID, null)).thenReturn(orders);

        List<DropshippingOrder> result = useCase.getOrders(PROVIDER_ID, null);

        assertEquals(3, result.size());
        verify(orderRepository, times(1)).findAllByProviderId(PROVIDER_ID, null);
    }

    @Test
    void givenStatusFilterAccepted_whenGetOrders_thenOnlyAcceptedOrdersReturned() {
        List<DropshippingOrder> accepted = List.of(
                sampleOrder(UUID.randomUUID(), OrderStatus.ACCEPTED)
        );
        when(orderRepository.findAllByProviderId(PROVIDER_ID, OrderStatus.ACCEPTED)).thenReturn(accepted);

        List<DropshippingOrder> result = useCase.getOrders(PROVIDER_ID, OrderStatus.ACCEPTED);

        assertEquals(1, result.size());
        assertEquals(OrderStatus.ACCEPTED, result.get(0).getStatus());
    }

    @Test
    void givenProviderWithNoOrders_whenGetOrders_thenEmptyListReturned() {
        when(orderRepository.findAllByProviderId(PROVIDER_ID, null)).thenReturn(List.of());

        List<DropshippingOrder> result = useCase.getOrders(PROVIDER_ID, null);

        assertTrue(result.isEmpty());
    }
}
