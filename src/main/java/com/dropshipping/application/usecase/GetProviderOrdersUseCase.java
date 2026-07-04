package com.dropshipping.application.usecase;

import com.dropshipping.application.port.in.GetProviderOrdersPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.model.DropshippingOrder;
import com.dropshipping.domain.model.OrderStatus;

import java.util.List;
import java.util.UUID;

public class GetProviderOrdersUseCase implements GetProviderOrdersPort {

    private final OrderRepositoryPort orderRepository;

    public GetProviderOrdersUseCase(OrderRepositoryPort orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public List<DropshippingOrder> getOrders(UUID providerId, OrderStatus statusFilter) {
        return orderRepository.findAllByProviderId(providerId, statusFilter);
    }
}
