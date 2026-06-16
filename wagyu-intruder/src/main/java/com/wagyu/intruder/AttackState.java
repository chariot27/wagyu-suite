package com.wagyu.intruder;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

public class AttackState {
    private String attackId;
    private AttackConfig config;
    private AtomicBoolean cancelled = new AtomicBoolean(false);

    public AttackState() {
    }

    public AttackState(String attackId, AttackConfig config, AtomicBoolean cancelled) {
        this.attackId = attackId;
        this.config = config;
        this.cancelled = cancelled;
    }

    public AttackState(String attackId, AttackConfig config) {
        this.attackId = attackId;
        this.config = config;
        this.cancelled = new AtomicBoolean(false);
    }

    public static AttackStateBuilder builder() {
        return new AttackStateBuilder();
    }

    public String getAttackId() {
        return attackId;
    }

    public void setAttackId(String attackId) {
        this.attackId = attackId;
    }

    public AttackConfig getConfig() {
        return config;
    }

    public void setConfig(AttackConfig config) {
        this.config = config;
    }

    public AtomicBoolean getCancelled() {
        return cancelled;
    }

    public void setCancelled(AtomicBoolean cancelled) {
        this.cancelled = cancelled;
    }

    public boolean isCancelled() {
        return cancelled.get();
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled.set(cancelled);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AttackState that = (AttackState) o;
        return Objects.equals(attackId, that.attackId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(attackId);
    }

    @Override
    public String toString() {
        return "AttackState{attackId='" + attackId + "', config=" + config +
                ", cancelled=" + cancelled.get() + "}";
    }

    public static class AttackStateBuilder {
        private String attackId;
        private AttackConfig config;
        private AtomicBoolean cancelled = new AtomicBoolean(false);

        AttackStateBuilder() {
        }

        public AttackStateBuilder attackId(String attackId) {
            this.attackId = attackId;
            return this;
        }

        public AttackStateBuilder config(AttackConfig config) {
            this.config = config;
            return this;
        }

        public AttackStateBuilder cancelled(AtomicBoolean cancelled) {
            this.cancelled = cancelled;
            return this;
        }

        public AttackState build() {
            return new AttackState(attackId, config, cancelled);
        }
    }
}
