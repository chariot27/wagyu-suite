package com.wagyu.core.model;

import java.util.Objects;

public class HttpHeader {
    private String name;
    private String value;

    public HttpHeader() {
    }

    public HttpHeader(String name, String value) {
        this.name = name;
        this.value = value;
    }

    public static HttpHeaderBuilder builder() {
        return new HttpHeaderBuilder();
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public static HttpHeader parse(String headerLine) {
        int colonIndex = headerLine.indexOf(':');
        if (colonIndex == -1) {
            throw new IllegalArgumentException("Invalid header line: " + headerLine);
        }
        String name = headerLine.substring(0, colonIndex).trim();
        String value = headerLine.substring(colonIndex + 1).trim();
        return HttpHeader.builder()
                .name(name)
                .value(value)
                .build();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HttpHeader httpHeader = (HttpHeader) o;
        return name.equalsIgnoreCase(httpHeader.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase());
    }

    @Override
    public String toString() {
        return String.format("%s: %s", name, value);
    }

    public static class HttpHeaderBuilder {
        private String name;
        private String value;

        HttpHeaderBuilder() {
        }

        public HttpHeaderBuilder name(String name) {
            this.name = name;
            return this;
        }

        public HttpHeaderBuilder value(String value) {
            this.value = value;
            return this;
        }

        public HttpHeader build() {
            return new HttpHeader(name, value);
        }
    }
}
