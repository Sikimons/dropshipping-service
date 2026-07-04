package com.dropshipping.domain.exception;

public class InvalidRejectionReasonException extends RuntimeException {

    private final String invalidValue;

    public InvalidRejectionReasonException(String invalidValue) {
        super("Rejection reason must be between 10 and 500 characters, got: "
                + (invalidValue == null ? "null" : invalidValue.length() + " chars"));
        this.invalidValue = invalidValue;
    }

    public String getInvalidValue() {
        return invalidValue;
    }
}
