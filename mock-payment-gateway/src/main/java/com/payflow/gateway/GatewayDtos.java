package com.payflow.gateway;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * Data exchanged by the mock gateway with PayFlow.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class GatewayDtos {

    private GatewayDtos() {
    }

    public record InitiateRequest(
            String paymentReference,
            BigDecimal amount,
            String currency,
            String callbackUrl
    ) {
    }

    public record InitiateResponse(
            String gatewayTransactionId,
            String status,
            String paymentUrl
    ) {
    }

    public record SimulateRequest(
            String outcome,
            String paymentMethod
    ) {
    }

    public record SimulateResponse(
            String gatewayTransactionId,
            String status,
            boolean callbackDelivered,
            String callbackStatus
    ) {
    }

    public record WebhookPayload(
            String gatewayTransactionId,
            String paymentReference,
            BigDecimal amount,
            String currency,
            String status,
            String timestamp,
            String paymentMethod
    ) {
    }
}
