package com.payflow.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * Request/response payloads exchanged with the Mock Payment Gateway.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class GatewayDtos {

    private GatewayDtos() {
    }

    public record GatewayInitiateRequest(
            String paymentReference,
            BigDecimal amount,
            String currency,
            String callbackUrl
    ) {
    }

    public record GatewayInitiateResponse(
            String gatewayTransactionId,
            String status,
            String paymentUrl
    ) {
    }

    public record GatewaySimulateRequest(
            String outcome,
            String paymentMethod
    ) {
    }

    public record GatewaySimulateResponse(
            String gatewayTransactionId,
            String status,
            boolean callbackDelivered,
            String callbackStatus
    ) {
    }

    public record GatewayError(
            String code,
            String message
    ) {
    }
}
