package com.payflow.security;

import com.payflow.config.AppProperties;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookSignatureVerifierTest {

    private WebhookSignatureVerifier verifier() {
        AppProperties props = new AppProperties(
                null,
                new AppProperties.Webhook("super-secret-webhook-key"),
                null, null, null, null, null
        );
        return new WebhookSignatureVerifier(props);
    }

    @Test
    void shouldAcceptValidSignature() {
        WebhookSignatureVerifier v = verifier();
        String body = "{\"status\":\"SUCCESS\"}";
        String signature = v.computeSignature(body);
        assertThatCode(() -> v.verify(signature, body)).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectTamperedBody() {
        WebhookSignatureVerifier v = verifier();
        String signature = v.computeSignature("{\"status\":\"SUCCESS\"}");
        assertThatThrownBy(() -> v.verify(signature, "{\"status\":\"FAILED\"}"))
                .isInstanceOf(com.payflow.exception.ApiException.class)
                .hasMessageContaining("verification failed");
    }

    @Test
    void shouldRejectMissingHeader() {
        WebhookSignatureVerifier v = verifier();
        assertThatThrownBy(() -> v.verify(null, "{}"))
                .isInstanceOf(com.payflow.exception.ApiException.class)
                .hasMessageContaining("Missing webhook signature");
    }

    @Test
    void shouldRejectWrongSecret() {
        AppProperties otherProps = new AppProperties(
                null,
                new AppProperties.Webhook("different-secret"),
                null, null, null, null, null
        );
        WebhookSignatureVerifier sender = verifier();
        WebhookSignatureVerifier receiver = new WebhookSignatureVerifier(otherProps);
        String body = "{\"status\":\"SUCCESS\"}";
        String signature = sender.computeSignature(body);
        assertThatThrownBy(() -> receiver.verify(signature, body))
                .isInstanceOf(com.payflow.exception.ApiException.class);
    }

    @Test
    void signatureIsStableAndHexEncoded() {
        WebhookSignatureVerifier v = verifier();
        String body = "hello";
        assertThat(v.computeSignature(body)).isEqualTo(v.computeSignature(body));
        assertThat(v.computeSignature(body)).matches("^[0-9a-f]{64}$");
    }
}
