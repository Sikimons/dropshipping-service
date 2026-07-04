package com.dropshipping.application.port.in;

import com.dropshipping.domain.model.DropshippingOrder;

import java.time.LocalDate;
import java.util.UUID;

public interface AcceptOrderPort {

    DropshippingOrder accept(UUID orderId, UUID providerId, LocalDate estimatedDispatchDate);
}
