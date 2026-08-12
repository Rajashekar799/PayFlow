package com.payflow.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.dto.WebhookRequest;
import com.payflow.entity.Payment;
import com.payflow.entity.PaymentStatus;
import com.payflow.security.WebhookSignatureVerifier;
import com.payflow.service.DashboardService;
import com.payflow.service.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/webhooks")
@Tag(name = "Webhooks", description = "Payment callback receiver for the mock gateway")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);

    private final WebhookService webhookService;
    private final WebhookSignatureVerifier signatureVerifier;
    private final DashboardService dashboardService;
    private final ObjectMapper objectMapper;

    public WebhookController(WebhookService webhookService,
                             WebhookSignatureVerifier signatureVerifier,
                             DashboardService dashboardService,
                             ObjectMapper objectMapper) {
        this.webhookService = webhookService;
        this.signatureVerifier = signatureVerifier;
        this.dashboardService = dashboardService;
        this.objectMapper = objectMapper;
    }

    @PostMapping(value = "/payment", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Receive and process a payment callback from the mock gateway")
    public ResponseEntity<Map<String, Object>> payment(
            @RequestHeader(value = "X-PayFlow-Signature", required = false) String signature,
            @RequestBody byte[] rawBody) throws Exception {

        String body = new String(rawBody);
        signatureVerifier.verify(signature, body);

        WebhookRequest request = objectMapper.readValue(body, WebhookRequest.class);
        Payment payment = webhookService.process(request);
        dashboardService.evictAll();

        log.info("Webhook processed paymentReference={} status={}",
                payment.getPaymentReference(), payment.getStatus());

        return ResponseEntity.ok(Map.of(
                "paymentReference", payment.getPaymentReference(),
                "status", payment.getStatus().name(),
                "processedAt", Instant.now()
        ));
    }
}
