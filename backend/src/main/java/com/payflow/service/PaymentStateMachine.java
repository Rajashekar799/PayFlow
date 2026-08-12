package com.payflow.service;

import com.payflow.entity.PaymentStatus;
import com.payflow.exception.InvalidPaymentStateException;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Enforces the allowed payment state transitions defined in the spec:
 *
 * <pre>
 * CREATED → INITIATED → PENDING → SUCCESS
 *                         │
 *                         └───────→ FAILED
 *            INITIATED ───────┬──→ SUCCESS
 *                              └──→ FAILED
 * </pre>
 *
 * Reaching a final state (SUCCESS/FAILED) directly from INITIATED is allowed
 * because real gateways deliver the final result without an intermediate
 * PENDING notification. Any other transition is rejected.
 */
public final class PaymentStateMachine {

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED = new EnumMap<>(PaymentStatus.class);

    static {
        ALLOWED.put(PaymentStatus.CREATED, Set.of(PaymentStatus.INITIATED));
        ALLOWED.put(PaymentStatus.INITIATED, Set.of(PaymentStatus.PENDING, PaymentStatus.SUCCESS, PaymentStatus.FAILED));
        ALLOWED.put(PaymentStatus.PENDING, Set.of(PaymentStatus.SUCCESS, PaymentStatus.FAILED));
        ALLOWED.put(PaymentStatus.SUCCESS, Set.of());
        ALLOWED.put(PaymentStatus.FAILED, Set.of());
    }

    private PaymentStateMachine() {
    }

    /**
     * Validates that {@code from} can transition to {@code to}.
     *
     * @throws InvalidPaymentStateException if the transition is not allowed
     */
    public static void validate(PaymentStatus from, PaymentStatus to) {
        if (from == to) {
            return;
        }
        Set<PaymentStatus> allowed = ALLOWED.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new InvalidPaymentStateException(
                    "Payment cannot transition from " + from + " to " + to + "."
            );
        }
    }

    public static boolean isAllowed(PaymentStatus from, PaymentStatus to) {
        if (from == to) {
            return true;
        }
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }

    public static boolean isFinal(PaymentStatus status) {
        return status == PaymentStatus.SUCCESS || status == PaymentStatus.FAILED;
    }
}
