package com.payflow.entity;

public enum PaymentMethod {
    CARD,
    UPI,
    NET_BANKING,
    WALLET,
    UNKNOWN;

    public static boolean isValid(String value) {
        if (value == null) {
            return false;
        }
        try {
            PaymentMethod parsed = PaymentMethod.valueOf(value.toUpperCase());
            return parsed != UNKNOWN;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
