package com.payflow.service;

import com.payflow.dto.CreatePaymentRequest;
import com.payflow.dto.GatewayDtos;
import com.payflow.dto.PaymentPublicResponse;
import com.payflow.dto.PaymentResponse;
import com.payflow.entity.Payment;
import com.payflow.entity.PaymentStatus;
import com.payflow.entity.User;
import com.payflow.exception.GatewayException;
import com.payflow.exception.ResourceNotFoundException;
import com.payflow.integration.PaymentGatewayClient;
import com.payflow.mapper.PaymentMapper;
import com.payflow.repository.PaymentRepository;
import com.payflow.repository.UserRepository;
import com.payflow.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);
    private static final String REFERENCE_PREFIX = "PF";
    private static final int REFERENCE_RANDOM_LENGTH = 8;
    private static final String REFERENCE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final PaymentGatewayClient gatewayClient;
    private final UserRepository userRepository;
    private final AppProperties appProperties;

    public PaymentService(PaymentRepository paymentRepository,
                          PaymentMapper paymentMapper,
                          PaymentGatewayClient gatewayClient,
                          UserRepository userRepository,
                          AppProperties appProperties) {
        this.paymentRepository = paymentRepository;
        this.paymentMapper = paymentMapper;
        this.gatewayClient = gatewayClient;
        this.userRepository = userRepository;
        this.appProperties = appProperties;
    }

    @Transactional
    public PaymentResponse createPayment(Long merchantId, CreatePaymentRequest request) {
        Payment payment = Payment.builder()
                .paymentReference(generateUniqueReference())
                .merchantId(merchantId)
                .amount(request.amount())
                .currency(request.currency())
                .customerName(request.customerName())
                .customerEmail(request.customerEmail())
                .customerMobile(request.customerMobile())
                .description(request.description())
                .status(PaymentStatus.CREATED)
                .build();
        payment = paymentRepository.save(payment);
        log.info("Payment created paymentReference={} merchantId={} amount={} currency={}",
                payment.getPaymentReference(), merchantId, payment.getAmount(), payment.getCurrency());
        return paymentMapper.toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentPublicResponse getPublicPayment(String paymentReference) {
        Payment payment = getByReference(paymentReference);
        return new PaymentPublicResponse(
                payment.getPaymentReference(),
                resolveBusinessName(payment.getMerchantId()),
                payment.getAmount(),
                payment.getCurrency(),
                payment.getDescription(),
                payment.getStatus()
        );
    }

    @Transactional
    public PaymentResponse initiatePayment(String paymentReference) {
        Payment payment = getByReference(paymentReference);
        PaymentStateMachine.validate(payment.getStatus(), PaymentStatus.INITIATED);

        String callbackUrl = gatewayCallbackUrl();
        GatewayDtos.GatewayInitiateResponse gatewayResponse;
        try {
            gatewayResponse = gatewayClient.initiate(new GatewayDtos.GatewayInitiateRequest(
                    payment.getPaymentReference(),
                    payment.getAmount(),
                    payment.getCurrency(),
                    callbackUrl
            ));
        } catch (GatewayException e) {
            throw e;
        }

        payment.setStatus(PaymentStatus.INITIATED);
        payment.setGatewayTransactionId(gatewayResponse.gatewayTransactionId());
        paymentRepository.save(payment);

        log.info("Payment initiated paymentReference={} gatewayTransactionId={}",
                payment.getPaymentReference(), gatewayResponse.gatewayTransactionId());
        return paymentMapper.toResponse(payment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getMerchantPayment(Long merchantId, Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
        if (!payment.getMerchantId().equals(merchantId)) {
            throw new ResourceNotFoundException("Payment not found.");
        }
        return paymentMapper.toResponse(payment);
    }

    /**
     * Simulates an outcome on the mock gateway for a payment that has already
     * been initiated. The gateway delivers the result back via webhook before
     * this call returns, so the refreshed status is accurate. Not transactional
     * on purpose: the webhook is processed by a separate transaction, and we
     * need a fresh read after it commits.
     */
    public PaymentResponse simulatePayment(String paymentReference, String outcome, String paymentMethod) {
        Payment payment = getByReference(paymentReference);
        if (payment.getGatewayTransactionId() == null) {
            throw new com.payflow.exception.InvalidPaymentStateException(
                    "Payment has not been initiated yet.");
        }
        gatewayClient.simulate(payment.getGatewayTransactionId(), outcome, paymentMethod);
        Payment refreshed = paymentRepository.findById(payment.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for reference: " + paymentReference));
        log.info("Payment simulated paymentReference={} outcome={} finalStatus={}",
                paymentReference, outcome, refreshed.getStatus());
        return paymentMapper.toResponse(refreshed);
    }

    Payment getByReference(String paymentReference) {
        return paymentRepository.findByPaymentReference(paymentReference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for reference: " + paymentReference));
    }

    private String generateUniqueReference() {
        SecureRandom random = new SecureRandom();
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder(REFERENCE_PREFIX);
            for (int i = 0; i < REFERENCE_RANDOM_LENGTH; i++) {
                sb.append(REFERENCE_ALPHABET.charAt(random.nextInt(REFERENCE_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (!paymentRepository.existsByPaymentReference(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to allocate a unique payment reference");
    }

    private String gatewayCallbackUrl() {
        return appProperties.backendBaseUrl() + appProperties.gateway().callbackPath();
    }

    private String resolveBusinessName(Long merchantId) {
        return userRepository.findById(merchantId)
                .map(User::getBusinessName)
                .orElse("PayFlow Merchant");
    }
}
