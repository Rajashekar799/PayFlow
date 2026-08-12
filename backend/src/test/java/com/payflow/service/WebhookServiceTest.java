package com.payflow.service;

import com.payflow.dto.WebhookRequest;
import com.payflow.entity.Payment;
import com.payflow.entity.PaymentMethod;
import com.payflow.entity.PaymentStatus;
import com.payflow.exception.ApiException;
import com.payflow.exception.InvalidPaymentStateException;
import com.payflow.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    private WebhookService webhookService;

    @BeforeEach
    void setUp() {
        webhookService = new WebhookService(paymentRepository);
    }

    private Payment payment(PaymentStatus status, String gatewayTxnId) {
        return Payment.builder()
                .id(1L)
                .paymentReference("PF12345678")
                .merchantId(1L)
                .amount(new BigDecimal("1500.00"))
                .currency("INR")
                .status(status)
                .gatewayTransactionId(gatewayTxnId)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    private WebhookRequest webhook(String gatewayTxnId, String status, String amount, String currency) {
        return new WebhookRequest(
                gatewayTxnId,
                "PF12345678",
                new BigDecimal(amount),
                currency,
                PaymentStatus.valueOf(status),
                Instant.now(),
                null
        );
    }

    @Test
    void shouldTransitionInitiatedToSuccessOnSuccessWebhook() {
        Payment p = payment(PaymentStatus.INITIATED, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = webhookService.process(webhook("GW123456", "SUCCESS", "1500.00", "INR"));

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(result.getCompletedAt()).isNotNull();
        assertThat(result.getPaymentMethod()).isEqualTo(PaymentMethod.CARD);
        verify(paymentRepository).save(p);
    }

    @Test
    void shouldTransitionInitiatedToFailedOnFailureWebhook() {
        Payment p = payment(PaymentStatus.INITIATED, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = webhookService.process(webhook("GW123456", "FAILED", "1500.00", "INR"));

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(result.getCompletedAt()).isNotNull();
        verify(paymentRepository).save(p);
    }

    @Test
    void shouldTransitionPendingToSuccessOnSuccessWebhook() {
        Payment p = payment(PaymentStatus.PENDING, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        Payment result = webhookService.process(webhook("GW123456", "SUCCESS", "1500.00", "INR"));

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(paymentRepository).save(p);
    }

    @Test
    void duplicateWebhookIsIdempotentAndDoesNotMutate() {
        Payment p = payment(PaymentStatus.SUCCESS, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));

        Payment result = webhookService.process(webhook("GW123456", "SUCCESS", "1500.00", "INR"));

        assertThat(result.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void webhookConflictingWithTerminalStateIsRejected() {
        Payment p = payment(PaymentStatus.SUCCESS, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> webhookService.process(webhook("GW123456", "FAILED", "1500.00", "INR")))
                .isInstanceOf(InvalidPaymentStateException.class);
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void amountMismatchIsRejected() {
        Payment p = payment(PaymentStatus.INITIATED, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> webhookService.process(webhook("GW123456", "SUCCESS", "9999.00", "INR")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getCode()).isEqualTo("AMOUNT_MISMATCH"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void currencyMismatchIsRejected() {
        Payment p = payment(PaymentStatus.INITIATED, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> webhookService.process(webhook("GW123456", "SUCCESS", "1500.00", "USD")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getCode()).isEqualTo("CURRENCY_MISMATCH"));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void unknownGatewayTransactionIsRejected() {
        when(paymentRepository.findByGatewayTransactionId("GW-UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> webhookService.process(webhook("GW-UNKNOWN", "SUCCESS", "1500.00", "INR")))
                .isInstanceOf(ApiException.class)
                .satisfies(e -> assertThat(((ApiException) e).getCode()).isEqualTo("UNKNOWN_GATEWAY_TRANSACTION"));
    }

    @Test
    void paymentCannotSkipStateAndJumpStraightToSuccessFromCreated() {
        Payment p = payment(PaymentStatus.CREATED, "GW123456");
        when(paymentRepository.findByGatewayTransactionId("GW123456")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> webhookService.process(webhook("GW123456", "SUCCESS", "1500.00", "INR")))
                .isInstanceOf(InvalidPaymentStateException.class);
        verify(paymentRepository, never()).save(any());
    }
}
