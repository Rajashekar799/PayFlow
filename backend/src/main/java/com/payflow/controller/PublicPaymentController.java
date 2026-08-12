package com.payflow.controller;

import com.payflow.dto.PaymentPublicResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public, unauthenticated payment endpoints used by the customer payment page.
 * Only safe, customer-visible data is ever returned.
 */
@RestController
@RequestMapping("/api/v1/public/payments")
@Tag(name = "Public Payments", description = "Customer-facing payment endpoints (no authentication required)")
public class PublicPaymentController {

    private final PaymentService paymentService;

    public PublicPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{paymentReference}")
    @Operation(summary = "Get customer-safe payment details by public reference")
    public PaymentPublicResponse getPayment(@PathVariable String paymentReference) {
        return paymentService.getPublicPayment(paymentReference);
    }

    @PostMapping("/{paymentReference}/initiate")
    @Operation(summary = "Initiate payment with the mock gateway")
    public PaymentResponse initiate(@PathVariable String paymentReference) {
        return paymentService.initiatePayment(paymentReference);
    }

    @PostMapping("/{paymentReference}/simulate")
    @Operation(summary = "Simulate a payment outcome on the mock gateway")
    public PaymentResponse simulate(@PathVariable String paymentReference,
                                    @RequestBody Map<String, String> body) {
        String outcome = body.getOrDefault("outcome", "");
        if (!outcome.equalsIgnoreCase("SUCCESS") && !outcome.equalsIgnoreCase("FAILURE")) {
            throw new com.payflow.exception.ApiException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "INVALID_OUTCOME",
                    "outcome must be either 'SUCCESS' or 'FAILURE'.");
        }
        String paymentMethod = body.get("paymentMethod");
        if (paymentMethod != null && !com.payflow.entity.PaymentMethod.isValid(paymentMethod)) {
            throw new com.payflow.exception.ApiException(
                    org.springframework.http.HttpStatus.BAD_REQUEST,
                    "INVALID_PAYMENT_METHOD",
                    "paymentMethod must be one of CARD, UPI, NET_BANKING, WALLET.");
        }
        return paymentService.simulatePayment(paymentReference, outcome, paymentMethod);
    }
}
