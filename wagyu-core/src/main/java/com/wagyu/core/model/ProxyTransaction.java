package com.wagyu.core.model;

import java.time.Instant;
import java.util.Objects;

public class ProxyTransaction {
    private String id;
    private HttpRequest request;
    private HttpResponse response;
    private Instant timestamp;
    private boolean intercepted;
    private boolean modified;
    private String notes;

    public ProxyTransaction() {
    }

    public ProxyTransaction(String id, HttpRequest request, HttpResponse response,
                            Instant timestamp, boolean intercepted, boolean modified, String notes) {
        this.id = id;
        this.request = request;
        this.response = response;
        this.timestamp = timestamp;
        this.intercepted = intercepted;
        this.modified = modified;
        this.notes = notes;
    }

    public ProxyTransaction(HttpRequest request) {
        this.id = java.util.UUID.randomUUID().toString();
        this.request = request;
        this.timestamp = Instant.now();
        this.intercepted = false;
        this.modified = false;
    }

    public static ProxyTransactionBuilder builder() {
        return new ProxyTransactionBuilder();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isIntercepted() {
        return intercepted;
    }

    public void setIntercepted(boolean intercepted) {
        this.intercepted = intercepted;
    }

    public boolean isModified() {
        return modified;
    }

    public void setModified(boolean modified) {
        this.modified = modified;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean hasResponse() {
        return response != null;
    }

    public long getResponseTimeMs() {
        if (response != null && request != null) {
            return response.getResponseTimeMs();
        }
        return 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProxyTransaction that = (ProxyTransaction) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ProxyTransaction{id='" + id + "', request=" + request + ", intercepted=" + intercepted + "}";
    }

    public static class ProxyTransactionBuilder {
        private String id;
        private HttpRequest request;
        private HttpResponse response;
        private Instant timestamp;
        private boolean intercepted;
        private boolean modified;
        private String notes;

        ProxyTransactionBuilder() {
        }

        public ProxyTransactionBuilder id(String id) {
            this.id = id;
            return this;
        }

        public ProxyTransactionBuilder request(HttpRequest request) {
            this.request = request;
            return this;
        }

        public ProxyTransactionBuilder response(HttpResponse response) {
            this.response = response;
            return this;
        }

        public ProxyTransactionBuilder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public ProxyTransactionBuilder intercepted(boolean intercepted) {
            this.intercepted = intercepted;
            return this;
        }

        public ProxyTransactionBuilder modified(boolean modified) {
            this.modified = modified;
            return this;
        }

        public ProxyTransactionBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public ProxyTransaction build() {
            return new ProxyTransaction(id, request, response, timestamp,
                    intercepted, modified, notes);
        }
    }
}
