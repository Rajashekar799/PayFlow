package com.payflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Environment-driven application properties. All sensitive values are
 * injected from environment variables (see application.yml / .env.example).
 */
@ConfigurationProperties(prefix = "payflow")
public record AppProperties(
        Jwt jwt,
        Webhook webhook,
        Gateway gateway,
        Cors cors,
        Seed seed,
        String frontendBaseUrl,
        String backendBaseUrl
) {

    public record Jwt(String secret, long expiryMinutes, String issuer) {
    }

    public record Webhook(String secret) {
    }

    public record Gateway(String baseUrl, String callbackPath, int connectTimeoutMs, int readTimeoutMs) {
    }

    public record Cors(String allowedOrigins) {
    }

    public record Seed(boolean enabled, String demoMerchantPassword, String demoAdminPassword) {
    }
}
