package com.payflow.security;

import com.payflow.config.AppProperties;
import com.payflow.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * HMAC-SHA256 signature verification for webhooks. The signature header
 * {@code X-PayFlow-Signature} is computed over the raw request body using the
 * shared secret from configuration ({@code PAYFLOW_WEBHOOK_SECRET}).
 */
@Component
public class WebhookSignatureVerifier {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String SIGNATURE_HEADER = "X-PayFlow-Signature";

    private final AppProperties appProperties;

    public WebhookSignatureVerifier(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String signatureHeader() {
        return SIGNATURE_HEADER;
    }

    public String computeSignature(String body) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            SecretKeySpec keySpec = new SecretKeySpec(
                    appProperties.webhook().secret().getBytes(StandardCharsets.UTF_8),
                    HMAC_ALGORITHM
            );
            mac.init(keySpec);
            byte[] raw = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute HMAC signature", e);
        }
    }

    /**
     * Verifies the provided signature against the body. Constant-time
     * comparison is used to avoid timing attacks.
     */
    public void verify(String providedSignature, String body) {
        if (providedSignature == null || providedSignature.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE",
                    "Missing webhook signature header.");
        }
        String expected = computeSignature(body);
        if (!MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                providedSignature.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_SIGNATURE",
                    "Webhook signature verification failed.");
        }
    }
}
