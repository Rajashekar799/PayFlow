package com.payflow.gateway;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for gateway transactions. Sufficient for a simulated
 * external provider in local development.
 */
@Component
public class GatewayTransactionStore {

    private static final String ID_PREFIX = "GW";
    private static final int ID_LENGTH = 12;
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final Map<String, GatewayTransaction> transactions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public String generateId() {
        StringBuilder sb = new StringBuilder(ID_PREFIX);
        for (int i = 0; i < ID_LENGTH; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }

    public void put(GatewayTransaction transaction) {
        transactions.put(transaction.gatewayTransactionId(), transaction);
    }

    public GatewayTransaction get(String gatewayTransactionId) {
        return transactions.get(gatewayTransactionId);
    }
}
