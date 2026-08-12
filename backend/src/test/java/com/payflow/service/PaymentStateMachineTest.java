package com.payflow.service;

import com.payflow.entity.PaymentStatus;
import com.payflow.exception.InvalidPaymentStateException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentStateMachineTest {

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void shouldAllowValidTransitions(PaymentStatus from, PaymentStatus to) {
        PaymentStateMachine.validate(from, to);
        assertThat(PaymentStateMachine.isAllowed(from, to)).isTrue();
    }

    @ParameterizedTest
    @MethodSource("disallowedTransitions")
    void shouldRejectInvalidTransitions(PaymentStatus from, PaymentStatus to) {
        assertThat(PaymentStateMachine.isAllowed(from, to)).isFalse();
        assertThatThrownBy(() -> PaymentStateMachine.validate(from, to))
                .isInstanceOf(InvalidPaymentStateException.class);
    }

    @Test
    void sameStateTransitionIsTreatedAsNoOpAndAllowed() {
        PaymentStateMachine.validate(PaymentStatus.SUCCESS, PaymentStatus.SUCCESS);
        assertThat(PaymentStateMachine.isAllowed(PaymentStatus.SUCCESS, PaymentStatus.SUCCESS)).isTrue();
    }

    @Test
    void shouldIdentifyFinalStates() {
        assertThat(PaymentStateMachine.isFinal(PaymentStatus.SUCCESS)).isTrue();
        assertThat(PaymentStateMachine.isFinal(PaymentStatus.FAILED)).isTrue();
        assertThat(PaymentStateMachine.isFinal(PaymentStatus.CREATED)).isFalse();
        assertThat(PaymentStateMachine.isFinal(PaymentStatus.INITIATED)).isFalse();
        assertThat(PaymentStateMachine.isFinal(PaymentStatus.PENDING)).isFalse();
    }

    static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(PaymentStatus.CREATED, PaymentStatus.INITIATED),
                Arguments.of(PaymentStatus.INITIATED, PaymentStatus.PENDING),
                Arguments.of(PaymentStatus.INITIATED, PaymentStatus.SUCCESS),
                Arguments.of(PaymentStatus.INITIATED, PaymentStatus.FAILED),
                Arguments.of(PaymentStatus.PENDING, PaymentStatus.SUCCESS),
                Arguments.of(PaymentStatus.PENDING, PaymentStatus.FAILED)
        );
    }

    static Stream<Arguments> disallowedTransitions() {
        return Stream.of(
                Arguments.of(PaymentStatus.SUCCESS, PaymentStatus.CREATED),
                Arguments.of(PaymentStatus.SUCCESS, PaymentStatus.PENDING),
                Arguments.of(PaymentStatus.SUCCESS, PaymentStatus.FAILED),
                Arguments.of(PaymentStatus.FAILED, PaymentStatus.SUCCESS),
                Arguments.of(PaymentStatus.FAILED, PaymentStatus.PENDING),
                Arguments.of(PaymentStatus.FAILED, PaymentStatus.CREATED),
                Arguments.of(PaymentStatus.CREATED, PaymentStatus.SUCCESS),
                Arguments.of(PaymentStatus.CREATED, PaymentStatus.FAILED),
                Arguments.of(PaymentStatus.CREATED, PaymentStatus.PENDING),
                Arguments.of(PaymentStatus.PENDING, PaymentStatus.INITIATED),
                Arguments.of(PaymentStatus.PENDING, PaymentStatus.CREATED)
        );
    }
}
