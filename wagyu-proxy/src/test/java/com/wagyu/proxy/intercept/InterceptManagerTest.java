package com.wagyu.proxy.intercept;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.ProxyTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class InterceptManagerTest {

    private InterceptManager interceptManager;

    @BeforeEach
    void setUp() {
        interceptManager = new InterceptManager();
    }

    @Test
    void shouldReturnForwardWhenInterceptDisabled() {
        interceptManager.setInterceptEnabled(false);
        ProxyTransaction transaction = new ProxyTransaction(HttpRequest.createEmpty());

        InterceptManager.Decision decision = interceptManager.decide(transaction);
        assertThat(decision).isEqualTo(InterceptManager.Decision.FORWARD);
    }

    @Test
    void shouldReturnInterceptWhenEnabled() {
        interceptManager.setInterceptEnabled(true);
        ProxyTransaction transaction = new ProxyTransaction(HttpRequest.createEmpty());

        InterceptManager.Decision decision = interceptManager.decide(transaction);
        assertThat(decision).isEqualTo(InterceptManager.Decision.INTERCEPT);
    }

    @Test
    void shouldAddAndRemoveRules() {
        InterceptRule rule = new InterceptRule("Test Rule", true, t -> true);
        interceptManager.addRule(rule);

        assertThat(interceptManager.getRules()).hasSize(2);

        interceptManager.removeRule("Test Rule");
        assertThat(interceptManager.getRules()).hasSize(1);
    }

    @Test
    void shouldInterceptRequest() {
        interceptManager.setInterceptEnabled(true);
        ProxyTransaction transaction = new ProxyTransaction(HttpRequest.createEmpty());

        interceptManager.interceptRequestAsync(transaction, () -> {}, () -> {});

        assertThat(interceptManager.getInterceptedQueue()).hasSize(1);
    }

    @Test
    void shouldClearQueue() {
        interceptManager.setInterceptEnabled(true);
        ProxyTransaction transaction = new ProxyTransaction(HttpRequest.createEmpty());

        interceptManager.interceptRequestAsync(transaction, () -> {}, () -> {});
        assertThat(interceptManager.getInterceptedQueue()).hasSize(1);

        interceptManager.clearQueue();
        assertThat(interceptManager.getInterceptedQueue()).isEmpty();
    }

    @Test
    void shouldForwardRequest() {
        interceptManager.setInterceptEnabled(true);
        ProxyTransaction transaction = new ProxyTransaction(HttpRequest.createEmpty());
        interceptManager.interceptRequestAsync(transaction, () -> {}, () -> {});

        interceptManager.forwardRequest(transaction);
        assertThat(interceptManager.getInterceptedQueue()).isEmpty();
    }

    @Test
    void shouldModifyAndForward() {
        interceptManager.setInterceptEnabled(true);
        ProxyTransaction transaction = new ProxyTransaction(HttpRequest.createEmpty());

        HttpRequest modifiedRequest = HttpRequest.createEmpty();
        interceptManager.modifyAndForward(transaction, modifiedRequest);

        assertThat(transaction.isModified()).isTrue();
        assertThat(transaction.getRequest()).isEqualTo(modifiedRequest);
    }
}
