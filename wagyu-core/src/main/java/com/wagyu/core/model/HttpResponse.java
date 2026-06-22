package com.wagyu.core.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HttpResponse {
    private String id;
    private String httpVersion;
    private int statusCode;
    private String statusText;
    private List<HttpHeader> headers;
    private byte[] body;
    private Instant timestamp;
    private long responseTimeMs;

    public HttpResponse() {
    }

    public HttpResponse(String id, String httpVersion, int statusCode, String statusText,
                        List<HttpHeader> headers, byte[] body, Instant timestamp, long responseTimeMs) {
        this.id = id;
        this.httpVersion = httpVersion;
        this.statusCode = statusCode;
        this.statusText = statusText;
        this.headers = headers;
        this.body = body;
        this.timestamp = timestamp;
        this.responseTimeMs = responseTimeMs;
    }

    public static HttpResponseBuilder builder() {
        return new HttpResponseBuilder();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getHttpVersion() {
        return httpVersion;
    }

    public void setHttpVersion(String httpVersion) {
        this.httpVersion = httpVersion;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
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

    public long getResponseTimeMs() {
        return responseTimeMs;
    }

    public void setResponseTimeMs(long responseTimeMs) {
        this.responseTimeMs = responseTimeMs;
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
    public boolean isRedirect() {
        return statusCode >= 300 && statusCode < 400;
    }

    @JsonIgnore
    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }

    @JsonIgnore
    public boolean isError() {
        return statusCode >= 400;
    }

    @JsonIgnore
    public byte[] toBytes() {
        StringBuilder sb = new StringBuilder();
        sb.append(httpVersion).append(" ").append(statusCode).append(" ").append(statusText).append("\r\n");
        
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

    public static HttpResponse createEmpty() {
        return HttpResponse.builder()
                .headers(new ArrayList<>())
                .timestamp(Instant.now())
                .build();
    }

    public static class HttpResponseBuilder {
        private String id;
        private String httpVersion;
        private int statusCode;
        private String statusText;
        private List<HttpHeader> headers;
        private byte[] body;
        private Instant timestamp;
        private long responseTimeMs;

        HttpResponseBuilder() {
        }

        public HttpResponseBuilder id(String id) {
            this.id = id;
            return this;
        }

        public HttpResponseBuilder httpVersion(String httpVersion) {
            this.httpVersion = httpVersion;
            return this;
        }

        public HttpResponseBuilder statusCode(int statusCode) {
            this.statusCode = statusCode;
            return this;
        }

        public HttpResponseBuilder statusText(String statusText) {
            this.statusText = statusText;
            return this;
        }

        public HttpResponseBuilder headers(List<HttpHeader> headers) {
            this.headers = headers;
            return this;
        }

        public HttpResponseBuilder body(byte[] body) {
            this.body = body;
            return this;
        }

        public HttpResponseBuilder timestamp(Instant timestamp) {
            this.timestamp = timestamp;
            return this;
        }

        public HttpResponseBuilder responseTimeMs(long responseTimeMs) {
            this.responseTimeMs = responseTimeMs;
            return this;
        }

        public HttpResponse build() {
            return new HttpResponse(id, httpVersion, statusCode, statusText,
                    headers, body, timestamp, responseTimeMs);
        }
    }
}
