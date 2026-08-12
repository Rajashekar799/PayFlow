package com.payflow.dto;

import com.payflow.entity.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Webhook payload sent by the Mock Payment Gateway.
 */
public record WebhookRequest(
        @NotBlank(message = "gatewayTransactionId is required")
        String gatewayTransactionId,

        @NotBlank(message = "paymentReference is required")
        String paymentReference,

        @NotNull(message = "amount is required")
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        BigDecimal amount,

        @NotBlank(message = "currency is required")
        @Pattern(regexp = "^[A-Z]{3}$", message = "currency must be a 3-letter ISO code")
        String currency,

        @NotNull(message = "status is required")
        PaymentStatus status,

        Instant timestamp,

        String paymentMethod
) {
}
