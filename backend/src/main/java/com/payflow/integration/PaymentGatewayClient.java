package com.payflow.integration;

import com.payflow.config.AppProperties;
import com.payflow.dto.GatewayDtos;
import com.payflow.exception.GatewayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

/**
 * HTTP client for the Mock Payment Gateway (external service).
 */
@Component
public class PaymentGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(PaymentGatewayClient.class);

    private final AppProperties appProperties;
    private final RestClient restClient;

    public PaymentGatewayClient(AppProperties appProperties, RestClient restClient) {
        this.appProperties = appProperties;
        this.restClient = restClient.mutate()
                .baseUrl(appProperties.gateway().baseUrl())
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    return execution.execute(request, body);
                })
                .build();
    }

    public GatewayDtos.GatewayInitiateResponse initiate(GatewayDtos.GatewayInitiateRequest request) {
        log.info("Initiating payment with gateway for paymentReference={} amount={} currency={}",
                request.paymentReference(), request.amount(), request.currency());
        try {
            return restClient.post()
                    .uri("/api/v1/gateway/payments")
                    .body(request)
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (req, res) -> {
                        throw new GatewayException("Gateway rejected initiation with status " + res.getStatusCode().value());
                    })
                    .body(GatewayDtos.GatewayInitiateResponse.class);
        } catch (GatewayException e) {
            throw e;
        } catch (ResourceAccessException e) {
            log.error("Cannot reach mock payment gateway at {}", appProperties.gateway().baseUrl(), e);
            throw new GatewayException("Mock payment gateway is unreachable.");
        } catch (RestClientResponseException e) {
            log.error("Gateway initiation failed for paymentReference={} status={}",
                    request.paymentReference(), e.getStatusCode().value(), e);
            throw new GatewayException("Mock payment gateway returned an error.");
        }
    }

    public GatewayDtos.GatewaySimulateResponse simulate(String gatewayTransactionId, String outcome, String paymentMethod) {
        try {
            return restClient.post()
                    .uri("/api/v1/gateway/payments/{gatewayTransactionId}/simulate", gatewayTransactionId)
                    .body(new GatewayDtos.GatewaySimulateRequest(outcome, paymentMethod))
                    .retrieve()
                    .body(GatewayDtos.GatewaySimulateResponse.class);
        } catch (ResourceAccessException e) {
            log.error("Cannot reach mock payment gateway for simulate gatewayTransactionId={}", gatewayTransactionId, e);
            throw new GatewayException("Mock payment gateway is unreachable.");
        }
    }
}
