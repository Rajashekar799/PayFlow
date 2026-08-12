package com.payflow.gateway;

import java.math.BigDecimal;
import java.time.Instant;

public record GatewayTransaction(
        String gatewayTransactionId,
        String paymentReference,
        BigDecimal amount,
        String currency,
        String callbackUrl,
        String status,
        Instant createdAt,
        Instant completedAt,
        String paymentMethod
) {
}
