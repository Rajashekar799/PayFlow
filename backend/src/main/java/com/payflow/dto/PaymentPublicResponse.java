package com.payflow.dto;

import com.payflow.entity.PaymentStatus;

import java.math.BigDecimal;

/**
 * Safe, customer-facing view of a payment. Never exposes internal ids,
 * merchant contact details or anything sensitive.
 */
public record PaymentPublicResponse(
        String paymentReference,
        String businessName,
        BigDecimal amount,
        String currency,
        String description,
        PaymentStatus status
) {
}
