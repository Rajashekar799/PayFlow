package com.payflow.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;

@Service
public class GatewayService {

    private static final Logger log = LoggerFactory.getLogger(GatewayService.class);

    private final GatewayTransactionStore store;
    private final GatewayWebhookClient webhookClient;

    public GatewayService(GatewayTransactionStore store, GatewayWebhookClient webhookClient) {
        this.store = store;
        this.webhookClient = webhookClient;
    }

    public GatewayDtos.InitiateResponse initiate(GatewayDtos.InitiateRequest request) {
        if (request.paymentReference() == null || request.paymentReference().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "paymentReference is required");
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be greater than zero");
        }
        if (request.callbackUrl() == null || request.callbackUrl().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "callbackUrl is required");
        }
        String id = store.generateId();
        GatewayTransaction transaction = new GatewayTransaction(
                id,
                request.paymentReference(),
                request.amount(),
                request.currency(),
                request.callbackUrl(),
                "INITIATED",
                Instant.now(),
                null,
                null
        );
        store.put(transaction);
        log.info("Gateway transaction initiated id={} paymentReference={} amount={}",
                id, request.paymentReference(), request.amount());
        return new GatewayDtos.InitiateResponse(id, "INITIATED",
                "http://localhost:8081/pay/" + id);
    }

    public GatewayDtos.SimulateResponse simulate(String gatewayTransactionId, GatewayDtos.SimulateRequest request) {
        GatewayTransaction transaction = store.get(gatewayTransactionId);
        if (transaction == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Unknown gateway transaction: " + gatewayTransactionId);
        }

        String outcome = request.outcome() == null ? "" : request.outcome().toUpperCase();
        if (!outcome.equals("SUCCESS") && !outcome.equals("FAILURE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "outcome must be SUCCESS or FAILURE");
        }

        // Idempotent: if already settled, do not re-deliver.
        if ("SUCCESS".equals(transaction.status()) || "FAILED".equals(transaction.status())) {
            log.info("Gateway transaction {} already settled, ignoring simulate {}", gatewayTransactionId, outcome);
            return new GatewayDtos.SimulateResponse(
                    gatewayTransactionId, transaction.status(), false, transaction.status());
        }

        String webhookStatus = outcome.equals("SUCCESS") ? "SUCCESS" : "FAILED";
        String normalizedMethod = request.paymentMethod() == null
                ? null : request.paymentMethod().toUpperCase();
        GatewayDtos.WebhookPayload payload = new GatewayDtos.WebhookPayload(
                gatewayTransactionId,
                transaction.paymentReference(),
                transaction.amount(),
                transaction.currency(),
                webhookStatus,
                Instant.now().toString(),
                normalizedMethod
        );

        boolean delivered = webhookClient.deliver(transaction.callbackUrl(), payload);

        GatewayTransaction settled = new GatewayTransaction(
                gatewayTransactionId,
                transaction.paymentReference(),
                transaction.amount(),
                transaction.currency(),
                transaction.callbackUrl(),
                webhookStatus,
                transaction.createdAt(),
                Instant.now(),
                normalizedMethod
        );
        store.put(settled);

        log.info("Gateway transaction {} settled as {} (callbackDelivered={})",
                gatewayTransactionId, webhookStatus, delivered);
        return new GatewayDtos.SimulateResponse(
                gatewayTransactionId, webhookStatus, delivered, delivered ? "ACK" : "FAILED");
    }
}
