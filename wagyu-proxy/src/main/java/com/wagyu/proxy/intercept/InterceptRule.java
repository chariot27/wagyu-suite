package com.wagyu.proxy.intercept;

import com.wagyu.core.model.ProxyTransaction;

import java.util.Objects;
import java.util.function.Predicate;

public class InterceptRule {
    private String name;
    private boolean enabled;
    private Predicate<ProxyTransaction> matcher;
    private String description;

    public InterceptRule() {
    }

    public InterceptRule(String name, boolean enabled, Predicate<ProxyTransaction> matcher, String description) {
        this.name = name;
        this.enabled = enabled;
        this.matcher = matcher;
        this.description = description;
    }

    public InterceptRule(String name, boolean enabled, Predicate<ProxyTransaction> matcher) {
        this.name = name;
        this.enabled = enabled;
        this.matcher = matcher;
    }

    public static InterceptRuleBuilder builder() {
        return new InterceptRuleBuilder();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Predicate<ProxyTransaction> getMatcher() {
        return matcher;
    }

    public void setMatcher(Predicate<ProxyTransaction> matcher) {
        this.matcher = matcher;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean matches(ProxyTransaction transaction) {
        return enabled && matcher.test(transaction);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        InterceptRule that = (InterceptRule) o;
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "InterceptRule{name='" + name + "', enabled=" + enabled +
                ", description='" + description + "'}";
    }

    public static class InterceptRuleBuilder {
        private String name;
        private boolean enabled;
        private Predicate<ProxyTransaction> matcher;
        private String description;

        InterceptRuleBuilder() {
        }

        public InterceptRuleBuilder name(String name) {
            this.name = name;
            return this;
        }

        public InterceptRuleBuilder enabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public InterceptRuleBuilder matcher(Predicate<ProxyTransaction> matcher) {
            this.matcher = matcher;
            return this;
        }

        public InterceptRuleBuilder description(String description) {
            this.description = description;
            return this;
        }

        public InterceptRule build() {
            return new InterceptRule(name, enabled, matcher, description);
        }
    }
}
