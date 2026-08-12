package com.payflow.exception;

import org.springframework.http.HttpStatus;

public class InvalidPaymentStateException extends ApiException {

    public InvalidPaymentStateException(String message) {
        super(HttpStatus.CONFLICT, "INVALID_PAYMENT_STATE", message);
    }
}
