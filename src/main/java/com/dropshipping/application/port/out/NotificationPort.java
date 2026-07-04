package com.dropshipping.application.port.out;

import java.time.LocalDate;
import java.util.UUID;

public interface NotificationPort {

    void notifyOrderAccepted(UUID orderId, UUID providerId, LocalDate estimatedDate);

    void notifyOrderRejected(UUID orderId, UUID providerId, String reason);
}
