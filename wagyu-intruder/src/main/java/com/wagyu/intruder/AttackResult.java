package com.wagyu.intruder;

import com.wagyu.intruder.attack.AttackType;

import java.util.List;
import java.util.Objects;

public class AttackResult {
    private String attackId;
    private AttackType attackType;
    private int totalRequests;
    private int completedRequests;
    private List<AttackResultItem> results;
    private long totalTimeMs;
    private boolean cancelled;

    public AttackResult() {
    }

    public AttackResult(String attackId, AttackType attackType, int totalRequests,
                        int completedRequests, List<AttackResultItem> results,
                        long totalTimeMs, boolean cancelled) {
        this.attackId = attackId;
        this.attackType = attackType;
        this.totalRequests = totalRequests;
        this.completedRequests = completedRequests;
        this.results = results;
        this.totalTimeMs = totalTimeMs;
        this.cancelled = cancelled;
    }

    public static AttackResultBuilder builder() {
        return new AttackResultBuilder();
    }

    public String getAttackId() {
        return attackId;
    }

    public void setAttackId(String attackId) {
        this.attackId = attackId;
    }

    public AttackType getAttackType() {
        return attackType;
    }

    public void setAttackType(AttackType attackType) {
        this.attackType = attackType;
    }

    public int getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(int totalRequests) {
        this.totalRequests = totalRequests;
    }

    public int getCompletedRequests() {
        return completedRequests;
    }

    public void setCompletedRequests(int completedRequests) {
        this.completedRequests = completedRequests;
    }

    public List<AttackResultItem> getResults() {
        return results;
    }

    public void setResults(List<AttackResultItem> results) {
        this.results = results;
    }

    public long getTotalTimeMs() {
        return totalTimeMs;
    }

    public void setTotalTimeMs(long totalTimeMs) {
        this.totalTimeMs = totalTimeMs;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AttackResult that = (AttackResult) o;
        return Objects.equals(attackId, that.attackId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(attackId);
    }

    @Override
    public String toString() {
        return "AttackResult{attackId='" + attackId + "', attackType=" + attackType +
                ", totalRequests=" + totalRequests + ", completedRequests=" + completedRequests + "}";
    }

    public static class AttackResultBuilder {
        private String attackId;
        private AttackType attackType;
        private int totalRequests;
        private int completedRequests;
        private List<AttackResultItem> results;
        private long totalTimeMs;
        private boolean cancelled;

        AttackResultBuilder() {
        }

        public AttackResultBuilder attackId(String attackId) {
            this.attackId = attackId;
            return this;
        }

        public AttackResultBuilder attackType(AttackType attackType) {
            this.attackType = attackType;
            return this;
        }

        public AttackResultBuilder totalRequests(int totalRequests) {
            this.totalRequests = totalRequests;
            return this;
        }

        public AttackResultBuilder completedRequests(int completedRequests) {
            this.completedRequests = completedRequests;
            return this;
        }

        public AttackResultBuilder results(List<AttackResultItem> results) {
            this.results = results;
            return this;
        }

        public AttackResultBuilder totalTimeMs(long totalTimeMs) {
            this.totalTimeMs = totalTimeMs;
            return this;
        }

        public AttackResultBuilder cancelled(boolean cancelled) {
            this.cancelled = cancelled;
            return this;
        }

        public AttackResult build() {
            return new AttackResult(attackId, attackType, totalRequests,
                    completedRequests, results, totalTimeMs, cancelled);
        }
    }
}
