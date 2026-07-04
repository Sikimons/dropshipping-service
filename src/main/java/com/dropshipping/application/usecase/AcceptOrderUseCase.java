package com.dropshipping.application.usecase;

import com.dropshipping.application.port.in.AcceptOrderPort;
import com.dropshipping.application.port.out.NotificationPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.exception.OrderNotFoundException;
import com.dropshipping.domain.model.DropshippingOrder;
import com.dropshipping.domain.model.OrderAuditEntry;

import java.time.LocalDate;
import java.util.UUID;

public class AcceptOrderUseCase implements AcceptOrderPort {

    private final OrderRepositoryPort orderRepository;
    private final NotificationPort notificationPort;

    public AcceptOrderUseCase(OrderRepositoryPort orderRepository, NotificationPort notificationPort) {
        this.orderRepository = orderRepository;
        this.notificationPort = notificationPort;
    }

    @Override
    public DropshippingOrder accept(UUID orderId, UUID providerId, LocalDate estimatedDispatchDate) {
        DropshippingOrder order = orderRepository.findByIdAndProviderId(orderId, providerId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        OrderAuditEntry auditEntry = order.accept(estimatedDispatchDate, providerId);
        DropshippingOrder saved = orderRepository.saveOrderAndAudit(order, auditEntry);

        notificationPort.notifyOrderAccepted(orderId, providerId, estimatedDispatchDate);

        return saved;
    }
}
