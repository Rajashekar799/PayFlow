package com.payflow.dto;

import java.math.BigDecimal;

public record AdminStatsResponse(
        long totalMerchants,
        long totalTransactions,
        long successfulPayments,
        long pendingPayments,
        long failedPayments,
        BigDecimal totalSuccessfulAmount
) {
}
