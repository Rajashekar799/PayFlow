package com.payflow.dto;

import com.payflow.entity.PaymentMethod;
import com.payflow.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Merchant-facing representation of a payment/transaction. Includes the
 * internal id (used for /transactions/{id}) and gateway details.
 */
public record PaymentResponse(
        Long id,
        String paymentReference,
        BigDecimal amount,
        String currency,
        String customerName,
        String customerEmail,
        String customerMobile,
        String description,
        PaymentStatus status,
        String gatewayTransactionId,
        PaymentMethod paymentMethod,
        Instant createdAt,
        Instant updatedAt,
        Instant completedAt,
        String paymentUrl
) {
}
