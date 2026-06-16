package com.wagyu.intruder;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.intruder.attack.AttackType;
import com.wagyu.intruder.position.PayloadPosition;

import java.util.List;
import java.util.Objects;

public class AttackConfig {
    private AttackType attackType;
    private HttpRequest baseRequest;
    private List<PayloadPosition> positions;
    private List<List<String>> payloadSets;
    private String targetHost;
    private int targetPort;
    private boolean useSsl;
    private int threadCount;
    private int requestDelayMs;

    public AttackConfig() {
    }

    public AttackConfig(AttackType attackType, HttpRequest baseRequest,
                        List<PayloadPosition> positions, List<List<String>> payloadSets,
                        String targetHost, int targetPort, boolean useSsl,
                        int threadCount, int requestDelayMs) {
        this.attackType = attackType;
        this.baseRequest = baseRequest;
        this.positions = positions;
        this.payloadSets = payloadSets;
        this.targetHost = targetHost;
        this.targetPort = targetPort;
        this.useSsl = useSsl;
        this.threadCount = threadCount;
        this.requestDelayMs = requestDelayMs;
    }

    public static AttackConfigBuilder builder() {
        return new AttackConfigBuilder();
    }

    public AttackType getAttackType() {
        return attackType;
    }

    public void setAttackType(AttackType attackType) {
        this.attackType = attackType;
    }

    public HttpRequest getBaseRequest() {
        return baseRequest;
    }

    public void setBaseRequest(HttpRequest baseRequest) {
        this.baseRequest = baseRequest;
    }

    public List<PayloadPosition> getPositions() {
        return positions;
    }

    public void setPositions(List<PayloadPosition> positions) {
        this.positions = positions;
    }

    public List<List<String>> getPayloadSets() {
        return payloadSets;
    }

    public void setPayloadSets(List<List<String>> payloadSets) {
        this.payloadSets = payloadSets;
    }

    public String getTargetHost() {
        return targetHost;
    }

    public void setTargetHost(String targetHost) {
        this.targetHost = targetHost;
    }

    public int getTargetPort() {
        return targetPort;
    }

    public void setTargetPort(int targetPort) {
        this.targetPort = targetPort;
    }

    public boolean isUseSsl() {
        return useSsl;
    }

    public void setUseSsl(boolean useSsl) {
        this.useSsl = useSsl;
    }

    public int getThreadCount() {
        return threadCount;
    }

    public void setThreadCount(int threadCount) {
        this.threadCount = threadCount;
    }

    public int getRequestDelayMs() {
        return requestDelayMs;
    }

    public void setRequestDelayMs(int requestDelayMs) {
        this.requestDelayMs = requestDelayMs;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AttackConfig that = (AttackConfig) o;
        return attackType == that.attackType;
    }

    @Override
    public int hashCode() {
        return Objects.hash(attackType);
    }

    @Override
    public String toString() {
        return "AttackConfig{attackType=" + attackType + ", targetHost='" + targetHost +
                "', targetPort=" + targetPort + ", threadCount=" + threadCount + "}";
    }

    public static class AttackConfigBuilder {
        private AttackType attackType;
        private HttpRequest baseRequest;
        private List<PayloadPosition> positions;
        private List<List<String>> payloadSets;
        private String targetHost;
        private int targetPort;
        private boolean useSsl;
        private int threadCount;
        private int requestDelayMs;

        AttackConfigBuilder() {
        }

        public AttackConfigBuilder attackType(AttackType attackType) {
            this.attackType = attackType;
            return this;
        }

        public AttackConfigBuilder baseRequest(HttpRequest baseRequest) {
            this.baseRequest = baseRequest;
            return this;
        }

        public AttackConfigBuilder positions(List<PayloadPosition> positions) {
            this.positions = positions;
            return this;
        }

        public AttackConfigBuilder payloadSets(List<List<String>> payloadSets) {
            this.payloadSets = payloadSets;
            return this;
        }

        public AttackConfigBuilder targetHost(String targetHost) {
            this.targetHost = targetHost;
            return this;
        }

        public AttackConfigBuilder targetPort(int targetPort) {
            this.targetPort = targetPort;
            return this;
        }

        public AttackConfigBuilder useSsl(boolean useSsl) {
            this.useSsl = useSsl;
            return this;
        }

        public AttackConfigBuilder threadCount(int threadCount) {
            this.threadCount = threadCount;
            return this;
        }

        public AttackConfigBuilder requestDelayMs(int requestDelayMs) {
            this.requestDelayMs = requestDelayMs;
            return this;
        }

        public AttackConfig build() {
            return new AttackConfig(attackType, baseRequest, positions, payloadSets,
                    targetHost, targetPort, useSsl, threadCount, requestDelayMs);
        }
    }
}
