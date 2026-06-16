package com.wagyu.intruder;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;

import java.util.List;
import java.util.Objects;

public class AttackResultItem {
    private java.util.List<String> payloads;
    private HttpRequest request;
    private HttpResponse response;
    private int responseLength;
    private long responseTimeMs;
    private String responseHash;

    public AttackResultItem() {
    }

    public AttackResultItem(java.util.List<String> payloads, HttpRequest request,
                            HttpResponse response, int responseLength,
                            long responseTimeMs, String responseHash) {
        this.payloads = payloads;
        this.request = request;
        this.response = response;
        this.responseLength = responseLength;
        this.responseTimeMs = responseTimeMs;
        this.responseHash = responseHash;
    }

    public static AttackResultItemBuilder builder() {
        return new AttackResultItemBuilder();
    }

    public java.util.List<String> getPayloads() {
        return payloads;
    }

    public void setPayloads(java.util.List<String> payloads) {
        this.payloads = payloads;
    }

    public HttpRequest getRequest() {
        return request;
    }

    public void setRequest(HttpRequest request) {
        this.request = request;
    }

    public HttpResponse getResponse() {
        return response;
    }

    public void setResponse(HttpResponse response) {
        this.response = response;
    }

    public int getResponseLength() {
        return responseLength;
    }

    public void setResponseLength(int responseLength) {
        this.responseLength = responseLength;
    }

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    public void setResponseTimeMs(long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
    }

    public String getResponseHash() {
        return responseHash;
    }

    public void setResponseHash(String responseHash) {
        this.responseHash = responseHash;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AttackResultItem that = (AttackResultItem) o;
        return Objects.equals(responseHash, that.responseHash);
    }

    @Override
    public int hashCode() {
        return Objects.hash(responseHash);
    }

    @Override
    public String toString() {
        return "AttackResultItem{payloads=" + payloads + ", responseLength=" + responseLength +
                ", responseTimeMs=" + responseTimeMs + ", responseHash='" + responseHash + "'}";
    }

    public static class AttackResultItemBuilder {
        private java.util.List<String> payloads;
        private HttpRequest request;
        private HttpResponse response;
        private int responseLength;
        private long responseTimeMs;
        private String responseHash;

        AttackResultItemBuilder() {
        }

        public AttackResultItemBuilder payloads(java.util.List<String> payloads) {
            this.payloads = payloads;
            return this;
        }

        public AttackResultItemBuilder request(HttpRequest request) {
            this.request = request;
            return this;
        }

        public AttackResultItemBuilder response(HttpResponse response) {
            this.response = response;
            return this;
        }

        public AttackResultItemBuilder responseLength(int responseLength) {
            this.responseLength = responseLength;
            return this;
        }

        public AttackResultItemBuilder responseTimeMs(long responseTimeMs) {
            this.responseTimeMs = responseTimeMs;
            return this;
        }

        public AttackResultItemBuilder responseHash(String responseHash) {
            this.responseHash = responseHash;
            return this;
        }

        public AttackResultItem build() {
            return new AttackResultItem(payloads, request, response,
                    responseLength, responseTimeMs, responseHash);
        }
    }
}
