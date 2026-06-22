package com.wagyu.core.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HttpRequest {
    private String id;
    private HttpMethod method;
    private List<HttpHeader> headers;
    private byte[] body;
    private Instant timestamp;
    private String sourceHost;
    private int sourcePort;
    private String targetHost;
    private int targetPort;
    private boolean https;

    public HttpRequest() {
    }

    public HttpRequest(String id, HttpMethod method, List<HttpHeader> headers, byte[] body,
                       Instant timestamp, String sourceHost, int sourcePort,
                       String targetHost, int targetPort, boolean https) {
        this.id = id;
        this.method = method;
        this.headers = headers;
        this.body = body;
        this.timestamp = timestamp;
        this.sourceHost = sourceHost;
        this.sourcePort = sourcePort;
        this.targetHost = targetHost;
        this.targetPort = targetPort;
        this.https = https;
    }

    public static HttpRequestBuilder builder() {
        return new HttpRequestBuilder();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public HttpMethod getMethod() {
        return method;
    }

    public void setMethod(HttpMethod method) {
        this.method = method;
    }

    public List<HttpHeader> getHeaders() {
        return headers;
    }

    public void setHeaders(List<HttpHeader> headers) {
        this.headers = headers;
    }

    public byte[] getBody() {
        return body;
    }

    public void setBody(byte[] body) {
        this.body = body;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public String getSourceHost() {
        return sourceHost;
    }

    public void setSourceHost(String sourceHost) {
        this.sourceHost = sourceHost;
    }

    public int getSourcePort() {
        return sourcePort;
    }

    public void setSourcePort(int sourcePort) {
        this.sourcePort = sourcePort;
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

    public boolean isHttps() {
        return https;
    }

    public void setHttps(boolean https) {
        this.https = https;
    }

    @JsonIgnore
    public String getBodyAsString() {
        if (body == null) return "";
        String s = new String(body, StandardCharsets.UTF_8);
        int unreadableCount = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\uFFFD' || c == '\0') {
                unreadableCount++;
            }
        }
        if (unreadableCount > 10 || (s.length() > 0 && (double)unreadableCount / s.length() > 0.05)) {
            return "[Unreadable or Binary Data - " + body.length + " bytes]";
        }
        return s;
    }

    @JsonIgnore
    public void setBodyAsString(String body) {
        this.body = body.getBytes(StandardCharsets.UTF_8);
    }

    @JsonIgnore
    public Optional<HttpHeader> getHeader(String name) {
        if (headers == null) return Optional.empty();
        return headers.stream()
                .filter(h -> h.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @JsonIgnore
    public String getHeaderValue(String name) {
        return getHeader(name).map(HttpHeader::getValue).orElse(null);
    }

    @JsonIgnore
    public int getContentLength() {
        return getHeader("Content-Length")
                .map(h -> Integer.parseInt(h.getValue()))
                .orElse(body != null ? body.length : 0);
    }

    @JsonIgnore
    public byte[] toBytes() {
        StringBuilder sb = new StringBuilder();
        sb.append(method).append("\r\n");
        
        if (headers != null) {
            for (HttpHeader header : headers) {
                sb.append(header).append("\r\n");
            }
        }
        
        sb.append("\r\n");
        
        byte[] headerBytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        byte[] result = new byte[headerBytes.length + (body != null ? body.length : 0)];
        System.arraycopy(headerBytes, 0, result, 0, headerBytes.length);
        if (body != null) {
            System.arraycopy(body, 0, result, headerBytes.length, body.length);
        }
        return result;
    }

    public static HttpRequest createEmpty() {
        return HttpRequest.builder()
                .headers(new ArrayList<>())
                .timestamp(Instant.now())
                .build();
    }

    public static class HttpRequestBuilder {
        private String id;
        private HttpMethod method;
        private List<HttpHeader> headers;
        private byte[] body;
        private Instant timestamp;
        private String sourceHost;
        private int sourcePort;
        private String targetHost;
        private int targetPort;
        private boolean https;

        HttpRequestBuilder() {
        }

        public HttpRequestBuilder id(String id) {
            this.id = id;
            return this;
        }

        public HttpRequestBuilder method(HttpMethod method) {
            this.method = method;
            return this;
        }

        public HttpRequestBuilder headers(List<HttpHeader> headers) {
            this.headers = headers;
            return this;
        }

        public HttpRequestBuilder body(byte[] body) {
            this.body = body;
            return this;
        }

        public HttpRequestBuilder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public HttpRequestBuilder sourceHost(String sourceHost) {
            this.sourceHost = sourceHost;
            return this;
        }

        public HttpRequestBuilder sourcePort(int sourcePort) {
            this.sourcePort = sourcePort;
            return this;
        }

        public HttpRequestBuilder targetHost(String targetHost) {
            this.targetHost = targetHost;
            return this;
        }

        public HttpRequestBuilder targetPort(int targetPort) {
            this.targetPort = targetPort;
            return this;
        }

        public HttpRequestBuilder https(boolean https) {
            this.https = https;
            return this;
        }

        public HttpRequest build() {
            return new HttpRequest(id, method, headers, body, timestamp,
                    sourceHost, sourcePort, targetHost, targetPort, https);
        }
    }
}
