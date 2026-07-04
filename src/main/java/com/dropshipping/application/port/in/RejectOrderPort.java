package com.dropshipping.application.port.in;

import com.dropshipping.domain.model.DropshippingOrder;

import java.util.UUID;

public interface RejectOrderPort {

    DropshippingOrder reject(UUID orderId, UUID providerId, String rejectionReason);
}
