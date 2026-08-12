package com.payflow.service;

import com.payflow.dto.WebhookRequest;
import com.payflow.entity.Payment;
import com.payflow.entity.PaymentMethod;
import com.payflow.entity.PaymentStatus;
import com.payflow.exception.ApiException;
import com.payflow.exception.InvalidPaymentStateException;
import com.payflow.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);

    private final PaymentRepository paymentRepository;

    public WebhookService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    /**
     * Processes an incoming gateway webhook idempotently. Returns the updated
     * payment so the controller can report the result.
     */
    @Transactional
    public Payment process(WebhookRequest request) {
        log.info("Webhook received paymentReference={} gatewayTransactionId={} status={}",
                request.paymentReference(), request.gatewayTransactionId(), request.status());

        Payment payment = paymentRepository.findByGatewayTransactionId(request.gatewayTransactionId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "UNKNOWN_GATEWAY_TRANSACTION",
                        "No payment matches gatewayTransactionId: " + request.gatewayTransactionId()));

        // Idempotency: if this payment already reached the same final state,
        // the callback is a duplicate. Return without mutating anything.
        if (PaymentStateMachine.isFinal(payment.getStatus())) {
            if (payment.getStatus() == request.status()) {
                log.info("Duplicate webhook ignored paymentReference={} status={}",
                        request.paymentReference(), request.status());
                return payment;
            }
            throw new InvalidPaymentStateException(
                    "Payment is already in terminal state " + payment.getStatus()
                            + " and cannot accept " + request.status() + "."
            );
        }

        // Validate amount/currency.
        if (!matches(payment.getAmount(), request.amount())) {
            throw new ApiException(HttpStatus.CONFLICT, "AMOUNT_MISMATCH",
                    "Webhook amount does not match the payment amount.");
        }
        if (!payment.getCurrency().equalsIgnoreCase(request.currency())) {
            throw new ApiException(HttpStatus.CONFLICT, "CURRENCY_MISMATCH",
                    "Webhook currency does not match the payment currency.");
        }

        // Validate state transition.
        PaymentStatus next = request.status();
        if (next == PaymentStatus.CREATED || next == PaymentStatus.INITIATED) {
            throw new ApiException(HttpStatus.CONFLICT, "INVALID_WEBHOOK_STATUS",
                    "Gateway may only report PENDING, SUCCESS or FAILED.");
        }
        PaymentStateMachine.validate(payment.getStatus(), next);

        applyOutcome(payment, next, request.paymentMethod());
        Payment updated = paymentRepository.save(payment);

        log.info("Webhook processed paymentReference={} gatewayTransactionId={} {} -> {}",
                payment.getPaymentReference(), payment.getGatewayTransactionId(),
                request.status(), updated.getStatus());
        return updated;
    }

    private void applyOutcome(Payment payment, PaymentStatus outcome, String webhookMethod) {
        payment.setStatus(outcome);
        if (webhookMethod != null && !webhookMethod.isBlank()) {
            payment.setPaymentMethod(resolvePaymentMethod(webhookMethod));
        } else if (outcome == PaymentStatus.SUCCESS) {
            payment.setPaymentMethod(PaymentMethod.CARD);
        }
        payment.setCompletedAt(Instant.now());
    }

    private PaymentMethod resolvePaymentMethod(String value) {
        try {
            return PaymentMethod.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            return PaymentMethod.UNKNOWN;
        }
    }

    private boolean matches(BigDecimal expected, BigDecimal actual) {
        return expected != null && expected.compareTo(actual) == 0;
    }
}
