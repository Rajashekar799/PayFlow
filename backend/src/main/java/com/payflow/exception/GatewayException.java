package com.payflow.exception;

import org.springframework.http.HttpStatus;

public class GatewayException extends ApiException {

    public GatewayException(String message) {
        super(HttpStatus.BAD_GATEWAY, "GATEWAY_ERROR", message);
    }
}
