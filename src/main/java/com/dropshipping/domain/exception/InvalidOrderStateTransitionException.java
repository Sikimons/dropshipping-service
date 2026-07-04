package com.dropshipping.domain.exception;

import com.dropshipping.domain.model.OrderStatus;

import java.util.UUID;

public class InvalidOrderStateTransitionException extends RuntimeException {

    public InvalidOrderStateTransitionException(UUID orderId, OrderStatus currentStatus, String attemptedAction) {
        super("Cannot " + attemptedAction + " order " + orderId
                + ": current status is " + currentStatus + " (final state)");
    }
}
