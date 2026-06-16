package com.wagyu.proxy.intercept;

import com.wagyu.core.model.ProxyTransaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

@Component
public class InterceptManager {
    private static final Logger logger = LoggerFactory.getLogger(InterceptManager.class);

    private final List<InterceptRule>      rules             = new CopyOnWriteArrayList<>();
    private final List<ProxyTransaction>   interceptedQueue  = new CopyOnWriteArrayList<>();
    private volatile boolean               interceptEnabled  = false;
    private BiConsumer<ProxyTransaction, Decision> interceptCallback;

    // Callbacks for asynchronous forwarding/dropping
    private final Map<ProxyTransaction, Runnable> forwardActions = new ConcurrentHashMap<>();
    private final Map<ProxyTransaction, Runnable> dropActions = new ConcurrentHashMap<>();

    public enum Decision { FORWARD, INTERCEPT, DROP }

    public InterceptManager() {
        rules.add(InterceptRule.builder()
                .name("bancocn.com target")
                .enabled(true)
                .description("Intercept all requests to bancocn.com")
                .matcher(t -> {
                    if (t.getRequest() == null || t.getRequest().getMethod() == null) return false;
                    String uri = t.getRequest().getMethod().getUri();
                    return uri != null && uri.toLowerCase().contains("bancocn.com");
                })
                .build());

        rules.add(InterceptRule.builder()
                .name("Default — all requests")
                .enabled(true)
                .description("Intercept all requests when intercept mode is active")
                .matcher(t -> true)
                .build());
    }

    public void setInterceptEnabled(boolean enabled) {
        this.interceptEnabled = enabled;
        logger.info("Intercept {}", enabled ? "ENABLED" : "DISABLED");
    }

    public boolean isInterceptEnabled() { return interceptEnabled; }

    public void setInterceptCallback(BiConsumer<ProxyTransaction, Decision> callback) {
        this.interceptCallback = callback;
    }

    public Decision decide(ProxyTransaction transaction) {
        if (!interceptEnabled) return Decision.FORWARD;

        if (isBancoCnRequest(transaction)) {
            logger.info("bancocn.com request intercepted: {}", safeUri(transaction));
            return Decision.INTERCEPT;
        }

        for (InterceptRule rule : rules) {
            if (rule.isEnabled() && rule.matches(transaction)) {
                return Decision.INTERCEPT;
            }
        }
        return Decision.FORWARD;
    }

    public void interceptRequestAsync(ProxyTransaction transaction, Runnable onForward, Runnable onDrop) {
        interceptedQueue.add(transaction);
        forwardActions.put(transaction, onForward);
        dropActions.put(transaction, onDrop);
        logger.info("Request queued for intercept: {} {}", safeMethod(transaction), safeUri(transaction));
    }

    public void forwardRequest(ProxyTransaction transaction) {
        interceptedQueue.remove(transaction);
        logger.info("Request forwarded: {}", safeUri(transaction));
        if (interceptCallback != null) interceptCallback.accept(transaction, Decision.FORWARD);
        
        Runnable action = forwardActions.remove(transaction);
        dropActions.remove(transaction);
        if (action != null) {
            action.run();
        }
    }

    public void dropRequest(ProxyTransaction transaction) {
        interceptedQueue.remove(transaction);
        logger.info("Request DROPPED: {}", safeUri(transaction));
        if (interceptCallback != null) interceptCallback.accept(transaction, Decision.DROP);
        
        Runnable action = dropActions.remove(transaction);
        forwardActions.remove(transaction);
        if (action != null) {
            action.run();
        }
    }

    public void modifyAndForward(ProxyTransaction transaction,
                                  com.wagyu.core.model.HttpRequest modifiedRequest) {
        transaction.setRequest(modifiedRequest);
        transaction.setModified(true);
        forwardRequest(transaction);
    }

    public void addRule(InterceptRule rule)    { rules.add(rule); }
    public void removeRule(String name)        { rules.removeIf(r -> r.getName().equals(name)); }
    public List<InterceptRule> getRules()      { return new ArrayList<>(rules); }
    public List<ProxyTransaction> getInterceptedQueue() { return new ArrayList<>(interceptedQueue); }
    public void clearQueue()                   { 
        interceptedQueue.clear(); 
        forwardActions.clear();
        dropActions.values().forEach(Runnable::run);
        dropActions.clear();
    }

    private boolean isBancoCnRequest(ProxyTransaction t) {
        if (t.getRequest() == null || t.getRequest().getMethod() == null) return false;
        String uri = t.getRequest().getMethod().getUri();
        return uri != null && uri.toLowerCase().contains("bancocn.com");
    }

    private String safeUri(ProxyTransaction t) {
        if (t.getRequest() == null || t.getRequest().getMethod() == null) return "?";
        return t.getRequest().getMethod().getUri() != null
                ? t.getRequest().getMethod().getUri() : "?";
    }

    private String safeMethod(ProxyTransaction t) {
        if (t.getRequest() == null || t.getRequest().getMethod() == null) return "?";
        return t.getRequest().getMethod().getName() != null
                ? t.getRequest().getMethod().getName() : "?";
    }
}
