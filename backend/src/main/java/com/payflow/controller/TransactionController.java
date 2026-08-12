package com.payflow.controller;

import com.payflow.dto.PageResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.PaymentStatus;
import com.payflow.security.CurrentUser;
import com.payflow.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/transactions")
@Tag(name = "Transactions", description = "Merchant transaction history")
public class TransactionController {

    private final TransactionService transactionService;
    private final CurrentUser currentUser;

    public TransactionController(TransactionService transactionService, CurrentUser currentUser) {
        this.transactionService = transactionService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List the merchant's transactions with filters, sorting and pagination")
    public PageResponse<PaymentResponse> list(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return transactionService.listForMerchant(currentUser.id(), status, from, to, pageable);
    }

    @GetMapping("/{transactionId}")
    @Operation(summary = "Get a single transaction (merchant scoped)")
    public PaymentResponse getById(@PathVariable Long transactionId) {
        return transactionService.getForMerchant(currentUser.id(), transactionId);
    }
}
