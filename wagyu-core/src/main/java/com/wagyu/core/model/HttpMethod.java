package com.wagyu.core.model;

public class HttpMethod {
    private String name;
    private String uri;
    private String httpVersion;

    public HttpMethod() {
    }

    public HttpMethod(String name, String uri, String httpVersion) {
        this.name = name;
        this.uri = uri;
        this.httpVersion = httpVersion;
    }

    public static HttpMethodBuilder builder() {
        return new HttpMethodBuilder();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getHttpVersion() {
        return httpVersion;
    }

    public void setHttpVersion(String httpVersion) {
        this.httpVersion = httpVersion;
    }

    public static HttpMethod parse(String requestLine) {
        String[] parts = requestLine.split(" ", 3);
        if (parts.length < 3) {
            throw new IllegalArgumentException("Invalid HTTP request line: " + requestLine);
        }
        return HttpMethod.builder()
                .name(parts[0])
                .uri(parts[1])
                .httpVersion(parts[2])
                .build();
    }

    @Override
    public String toString() {
        return String.format("%s %s %s", name, uri, httpVersion);
    }

    public static class HttpMethodBuilder {
        private String name;
        private String uri;
        private String httpVersion;

        HttpMethodBuilder() {
        }

        public HttpMethodBuilder name(String name) {
            this.name = name;
            return this;
        }

        public HttpMethodBuilder uri(String uri) {
            this.uri = uri;
            return this;
        }

        public HttpMethodBuilder httpVersion(String httpVersion) {
            this.httpVersion = httpVersion;
            return this;
        }

        public HttpMethod build() {
            return new HttpMethod(name, uri, httpVersion);
        }
    }
}
