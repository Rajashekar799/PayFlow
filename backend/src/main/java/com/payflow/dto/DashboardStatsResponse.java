package com.payflow.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardStatsResponse(
        long totalTransactions,
        long successfulPayments,
        long pendingPayments,
        long failedPayments,
        BigDecimal totalSuccessfulAmount,
        BigDecimal todayCollections,
        long todaySuccessCount,
        List<PaymentResponse> recentTransactions
) {
}
