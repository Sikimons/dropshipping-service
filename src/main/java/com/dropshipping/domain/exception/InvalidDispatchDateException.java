package com.dropshipping.domain.exception;

import java.time.LocalDate;

public class InvalidDispatchDateException extends RuntimeException {

    public InvalidDispatchDateException(LocalDate attemptedDate) {
        super("Dispatch date must be today or in the future, got: " + attemptedDate);
    }
}
