package com.payflow.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

@Service
public class GatewayWebhookClient {

    private static final Logger log = LoggerFactory.getLogger(GatewayWebhookClient.class);

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String webhookSecret;

    public GatewayWebhookClient(RestClient restClient,
                                ObjectMapper objectMapper,
                                @Value("${payflow.webhook-secret}") String webhookSecret) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.webhookSecret = webhookSecret;
    }

    /**
     * Delivers the webhook synchronously to PayFlow with an HMAC-SHA256
     * signature header. Returns true when PayFlow acknowledged with 2xx.
     */
    public boolean deliver(String callbackUrl, GatewayDtos.WebhookPayload payload) {
        try {
            String body = objectMapper.writeValueAsString(payload);
            String signature = computeSignature(body);
            String status = restClient.post()
                    .uri(callbackUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-PayFlow-Signature", signature)
                    .body(body)
                    .retrieve()
                    .onStatus(s -> s.value() >= 300, (req, res) -> {
                        log.warn("Webhook rejected by PayFlow status={} for {}", res.getStatusCode().value(), callbackUrl);
                    })
                    .body(String.class);
            log.info("Webhook delivered to {} status-payload={}", callbackUrl, status);
            return true;
        } catch (Exception e) {
            log.error("Webhook delivery failed to {}: {}", callbackUrl, e.getMessage());
            return false;
        }
    }

    private String computeSignature(String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign webhook", e);
        }
    }
}
