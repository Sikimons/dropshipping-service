package com.dropshipping.application.port.in;

import com.dropshipping.domain.model.DropshippingOrder;
import com.dropshipping.domain.model.OrderStatus;

import java.util.List;
import java.util.UUID;

public interface GetProviderOrdersPort {

    List<DropshippingOrder> getOrders(UUID providerId, OrderStatus statusFilter);
}
