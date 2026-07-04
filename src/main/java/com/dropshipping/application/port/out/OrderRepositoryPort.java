package com.dropshipping.application.port.out;

import com.dropshipping.domain.model.DropshippingOrder;
import com.dropshipping.domain.model.OrderAuditEntry;
import com.dropshipping.domain.model.OrderStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepositoryPort {

    Optional<DropshippingOrder> findByIdAndProviderId(UUID orderId, UUID providerId);

    List<DropshippingOrder> findAllByProviderId(UUID providerId, OrderStatus statusFilter);

    DropshippingOrder saveOrderAndAudit(DropshippingOrder order, OrderAuditEntry audit);
}
