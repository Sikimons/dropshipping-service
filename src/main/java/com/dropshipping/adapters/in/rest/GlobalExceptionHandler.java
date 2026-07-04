package com.dropshipping.adapters.in.rest;

import com.dropshipping.adapters.in.rest.model.ErrorResponse;
import com.dropshipping.domain.exception.InvalidDispatchDateException;
import com.dropshipping.domain.exception.InvalidOrderStateTransitionException;
import com.dropshipping.domain.exception.InvalidRejectionReasonException;
import com.dropshipping.domain.exception.OrderNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.OffsetDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(OrderNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(error("ORDER_NOT_FOUND", ex.getMessage()));
    }

    @ExceptionHandler(InvalidOrderStateTransitionException.class)
    public ResponseEntity<ErrorResponse> handleConflict(InvalidOrderStateTransitionException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(error("INVALID_ORDER_STATE_TRANSITION", ex.getMessage()));
    }

    @ExceptionHandler(InvalidDispatchDateException.class)
    public ResponseEntity<ErrorResponse> handleBadDispatchDate(InvalidDispatchDateException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(error("INVALID_DISPATCH_DATE", ex.getMessage()));
    }

    @ExceptionHandler(InvalidRejectionReasonException.class)
    public ResponseEntity<ErrorResponse> handleBadRejectionReason(InvalidRejectionReasonException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(error("INVALID_REJECTION_REASON", ex.getMessage()));
    }

    private ErrorResponse error(String code, String message) {
        ErrorResponse resp = new ErrorResponse();
        resp.setCode(code);
        resp.setMessage(message);
        resp.setTimestamp(OffsetDateTime.now());
        return resp;
    }
}
