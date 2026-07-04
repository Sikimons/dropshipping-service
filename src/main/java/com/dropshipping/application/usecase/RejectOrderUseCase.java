package com.dropshipping.application.usecase;

import com.dropshipping.application.port.in.RejectOrderPort;
import com.dropshipping.application.port.out.NotificationPort;
import com.dropshipping.application.port.out.OrderRepositoryPort;
import com.dropshipping.domain.exception.OrderNotFoundException;
import com.dropshipping.domain.model.DropshippingOrder;
import com.dropshipping.domain.model.OrderAuditEntry;

import java.util.UUID;

public class RejectOrderUseCase implements RejectOrderPort {

    private final OrderRepositoryPort orderRepository;
    private final NotificationPort notificationPort;

    public RejectOrderUseCase(OrderRepositoryPort orderRepository, NotificationPort notificationPort) {
        this.orderRepository = orderRepository;
        this.notificationPort = notificationPort;
    }

    @Override
    public DropshippingOrder reject(UUID orderId, UUID providerId, String rejectionReason) {
        DropshippingOrder order = orderRepository.findByIdAndProviderId(orderId, providerId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        OrderAuditEntry auditEntry = order.reject(rejectionReason, providerId);
        DropshippingOrder saved = orderRepository.saveOrderAndAudit(order, auditEntry);

        notificationPort.notifyOrderRejected(orderId, providerId, rejectionReason);

        return saved;
    }
}
