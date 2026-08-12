package com.payflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.dto.GatewayDtos;
import com.payflow.integration.PaymentGatewayClient;
import com.payflow.security.WebhookSignatureVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentFlowIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WebhookSignatureVerifier signatureVerifier;

    @MockBean
    private PaymentGatewayClient gatewayClient;

    private static final String CREATE_PAYMENT_BODY = """
            {
              "amount": 1500.00,
              "currency": "INR",
              "customerName": "Rajesh",
              "customerEmail": "rajesh@example.com",
              "customerMobile": "9876543210",
              "description": "Laptop Repair"
            }
            """;

    private String registerAndGetToken(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Test Merchant",
                                  "email": "%s",
                                  "mobile": "+919876543210",
                                  "password": "Password@123",
                                  "businessName": "ABC Services"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String createPayment(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PAYMENT_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.paymentReference").isNotEmpty())
                .andExpect(jsonPath("$.paymentUrl").value(org.hamcrest.Matchers.containsString("/pay/")))
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("paymentReference").asText();
    }

    @Test
    void fullPaymentFlow_creationToSuccess() throws Exception {
        when(gatewayClient.initiate(any())).thenReturn(
                new GatewayDtos.GatewayInitiateResponse("GWINTEG123", "INITIATED", "http://localhost:8081/pay/GWINTEG123"));

        String token = registerAndGetToken("flow@test.com");
        String paymentReference = createPayment(token);

        // Public page data
        mockMvc.perform(get("/api/v1/public/payments/{ref}", paymentReference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.businessName").value("ABC Services"))
                .andExpect(jsonPath("$.amount").value(1500.00))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.status").value("CREATED"));

        // Initiate with the (mocked) gateway
        mockMvc.perform(post("/api/v1/public/payments/{ref}/initiate", paymentReference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INITIATED"))
                .andExpect(jsonPath("$.gatewayTransactionId").value("GWINTEG123"));

        // Signed SUCCESS webhook
        String body = """
                {
                  "gatewayTransactionId": "GWINTEG123",
                  "paymentReference": "%s",
                  "amount": 1500.00,
                  "currency": "INR",
                  "status": "SUCCESS",
                  "timestamp": "2026-08-09T18:30:00Z"
                }
                """.formatted(paymentReference);
        mockMvc.perform(post("/api/v1/webhooks/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-PayFlow-Signature", signatureVerifier.computeSignature(body))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        // Transaction list reflects the success
        mockMvc.perform(get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("SUCCESS"))
                .andExpect(jsonPath("$.content[0].gatewayTransactionId").value("GWINTEG123"));

        // Public status now SUCCESS
        mockMvc.perform(get("/api/v1/public/payments/{ref}", paymentReference))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void duplicateWebhookDoesNotCorruptTransaction() throws Exception {
        when(gatewayClient.initiate(any())).thenReturn(
                new GatewayDtos.GatewayInitiateResponse("GWINDUPE", "INITIATED", "http://localhost:8081/pay/GWINDUPE"));

        String token = registerAndGetToken("dupe@test.com");
        String paymentReference = createPayment(token);
        mockMvc.perform(post("/api/v1/public/payments/{ref}/initiate", paymentReference))
                .andExpect(status().isOk());

        String body = """
                {
                  "gatewayTransactionId": "GWINDUPE",
                  "paymentReference": "%s",
                  "amount": 1500.00,
                  "currency": "INR",
                  "status": "SUCCESS",
                  "timestamp": "2026-08-09T18:30:00Z"
                }
                """.formatted(paymentReference);
        String signature = signatureVerifier.computeSignature(body);

        mockMvc.perform(post("/api/v1/webhooks/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-PayFlow-Signature", signature)
                        .content(body))
                .andExpect(status().isOk());

        // Second identical callback must be accepted but not mutate
        mockMvc.perform(post("/api/v1/webhooks/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-PayFlow-Signature", signature)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"));

        mockMvc.perform(get("/api/v1/transactions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("SUCCESS"));
    }

    @Test
    void webhookWithInvalidSignatureIsRejected() throws Exception {
        when(gatewayClient.initiate(any())).thenReturn(
                new GatewayDtos.GatewayInitiateResponse("GWBADSIG", "INITIATED", "http://localhost:8081/pay/GWBADSIG"));

        String token = registerAndGetToken("badsig@test.com");
        String paymentReference = createPayment(token);
        mockMvc.perform(post("/api/v1/public/payments/{ref}/initiate", paymentReference))
                .andExpect(status().isOk());

        String body = """
                {"gatewayTransactionId":"GWBADSIG","paymentReference":"%s","amount":1500.00,"currency":"INR","status":"SUCCESS"}
                """.formatted(paymentReference);
        mockMvc.perform(post("/api/v1/webhooks/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-PayFlow-Signature", "deadbeef")
                        .content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_SIGNATURE"));
    }

    @Test
    void webhookWithWrongAmountIsRejected() throws Exception {
        when(gatewayClient.initiate(any())).thenReturn(
                new GatewayDtos.GatewayInitiateResponse("GWBADAMT", "INITIATED", "http://localhost:8081/pay/GWBADAMT"));

        String token = registerAndGetToken("badamt@test.com");
        String paymentReference = createPayment(token);
        mockMvc.perform(post("/api/v1/public/payments/{ref}/initiate", paymentReference))
                .andExpect(status().isOk());

        String body = """
                {
                  "gatewayTransactionId": "GWBADAMT",
                  "paymentReference": "%s",
                  "amount": 9999.00,
                  "currency": "INR",
                  "status": "SUCCESS",
                  "timestamp": "2026-08-09T18:30:00Z"
                }
                """.formatted(paymentReference);
        mockMvc.perform(post("/api/v1/webhooks/payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-PayFlow-Signature", signatureVerifier.computeSignature(body))
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("AMOUNT_MISMATCH"));
    }

    @Test
    void simulateBeforeInitiateIsRejected() throws Exception {
        String token = registerAndGetToken("sim@test.com");
        String paymentReference = createPayment(token);

        mockMvc.perform(post("/api/v1/public/payments/{ref}/simulate", paymentReference)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"outcome": "SUCCESS"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_PAYMENT_STATE"));
    }

    @Test
    void merchantCannotAccessAnotherMerchantsTransaction() throws Exception {
        when(gatewayClient.initiate(any())).thenReturn(
                new GatewayDtos.GatewayInitiateResponse("GWCROSS", "INITIATED", "http://localhost:8081/pay/GWCROSS"));

        String ownerToken = registerAndGetToken("owner@test.com");
        String intruderToken = registerAndGetToken("intruder@test.com");

        MvcResult created = mockMvc.perform(post("/api/v1/payments")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_PAYMENT_BODY))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode createdJson = objectMapper.readTree(created.getResponse().getContentAsString());
        long ownerTransactionId = createdJson.get("id").asLong();

        // Intruder cannot read the owner's transaction (returns 404, not leak existence)
        mockMvc.perform(get("/api/v1/transactions/{id}", ownerTransactionId)
                        .header("Authorization", "Bearer " + intruderToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/v1/transactions/{id}", ownerTransactionId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
    }
}
