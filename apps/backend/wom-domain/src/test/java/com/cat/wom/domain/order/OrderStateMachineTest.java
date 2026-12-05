package com.cat.wom.domain.order;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderStateMachineTest {

    @Test
    void followsTheAutomaticHappyPath() {
        assertThat(OrderStateMachine.canTransition(OrderStatus.RECEIVED, OrderStatus.VALIDATING,
                TransitionTrigger.SYSTEM)).isTrue();
        assertThat(OrderStateMachine.canTransition(OrderStatus.VALIDATING, OrderStatus.ACCEPTED,
                TransitionTrigger.SYSTEM)).isTrue();
        assertThat(OrderStateMachine.canTransition(OrderStatus.ACCEPTED, OrderStatus.IN_PROGRESS,
                TransitionTrigger.SYSTEM)).isTrue();
        assertThat(OrderStateMachine.canTransition(OrderStatus.IN_PROGRESS, OrderStatus.WAITING_EXTERNAL,
                TransitionTrigger.SYSTEM)).isTrue();
        assertThat(OrderStateMachine.canTransition(OrderStatus.WAITING_EXTERNAL, OrderStatus.COMPLETED,
                TransitionTrigger.SYSTEM)).isTrue();
    }

    @Test
    void neverCompletesAPartialResultAutomatically() {
        assertThat(OrderStateMachine.canTransition(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.COMPLETED,
                TransitionTrigger.SYSTEM)).isFalse();
        assertThat(OrderStateMachine.canTransition(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.FAILED,
                TransitionTrigger.SYSTEM)).isFalse();
        assertThat(OrderStateMachine.canTransition(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.CANCELLED,
                TransitionTrigger.SYSTEM)).isFalse();
    }

    @Test
    void onlyAnOperatorMayResumeAPartialOrder() {
        assertThat(OrderStateMachine.canTransition(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.IN_PROGRESS,
                TransitionTrigger.OPERATOR)).isTrue();
        assertThat(OrderStateMachine.canTransition(OrderStatus.MANUAL_REVIEW, OrderStatus.IN_PROGRESS,
                TransitionTrigger.OPERATOR)).isTrue();
    }

    @Test
    void terminalStatesStayTerminal() {
        for (OrderStatus terminal : new OrderStatus[] {OrderStatus.COMPLETED, OrderStatus.FAILED,
                OrderStatus.CANCELLED}) {
            assertThat(terminal.isTerminal()).isTrue();
            for (OrderStatus target : OrderStatus.values()) {
                assertThat(OrderStateMachine.canTransition(terminal, target, TransitionTrigger.SYSTEM)).isFalse();
                assertThat(OrderStateMachine.canTransition(terminal, target, TransitionTrigger.OPERATOR)).isFalse();
            }
        }
    }

    @Test
    void aRejectedOrderIsNotRetriedAutomatically() {
        // Retrying a rejected order needs the legacy retry rule (CLR-10/CLR-15).
        assertThat(OrderStateMachine.canTransition(OrderStatus.FAILED, OrderStatus.IN_PROGRESS,
                TransitionTrigger.SYSTEM)).isFalse();
        assertThat(OrderStateMachine.isRetryEligible(OrderStatus.FAILED)).isFalse();
        assertThat(OrderStateMachine.isRetryEligible(OrderStatus.WAITING_EXTERNAL)).isTrue();
    }

    @Test
    void rejectsAnIllegalTransition() {
        assertThatThrownBy(() ->
                OrderStateMachine.requireTransition(OrderStatus.RECEIVED, OrderStatus.COMPLETED,
                        TransitionTrigger.SYSTEM))
                .isInstanceOf(IllegalOrderTransitionException.class)
                .hasMessageContaining("RECEIVED -> COMPLETED");
    }

    @Test
    void orderOnlyChangesThroughTheStateMachine() {
        Order order = Order.received("corr-1", "idem-1", "OM", "SUB", Order.CALL_TYPE_SYNCHRONOUS,
                java.time.Instant.parse("2026-12-05T00:00:00Z"));

        assertThatThrownBy(() -> order.withStatus(OrderStatus.COMPLETED, TransitionTrigger.SYSTEM,
                java.time.Instant.parse("2026-12-05T00:01:00Z")))
                .isInstanceOf(IllegalOrderTransitionException.class);

        Order validating = order.withStatus(OrderStatus.VALIDATING, TransitionTrigger.SYSTEM,
                java.time.Instant.parse("2026-12-05T00:01:00Z"));
        assertThat(validating.status()).isEqualTo(OrderStatus.VALIDATING);
    }
}
