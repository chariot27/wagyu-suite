package com.wagyu.core.model;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class HttpRequestTest {

    @Test
    void shouldCreateEmptyRequest() {
        HttpRequest request = HttpRequest.createEmpty();
        assertThat(request).isNotNull();
        assertThat(request.getHeaders()).isNotNull().isEmpty();
        assertThat(request.getTimestamp()).isNotNull();
    }

    @Test
    void shouldGetBodyAsString() {
        HttpRequest request = HttpRequest.builder()
                .body("test body".getBytes(StandardCharsets.UTF_8))
                .build();
        assertThat(request.getBodyAsString()).isEqualTo("test body");
    }

    @Test
    void shouldSetBodyAsString() {
        HttpRequest request = HttpRequest.createEmpty();
        request.setBodyAsString("new body");
        assertThat(request.getBody()).isEqualTo("new body".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void shouldGetHeaderByName() {
        HttpRequest request = HttpRequest.builder()
                .headers(Arrays.asList(
                        HttpHeader.parse("Content-Type: application/json"),
                        HttpHeader.parse("Authorization: Bearer token")
                ))
                .build();

        Optional<HttpHeader> contentType = request.getHeader("Content-Type");
        assertThat(contentType).isPresent();
        assertThat(contentType.get().getValue()).isEqualTo("application/json");
    }

    @Test
    void shouldReturnEmptyForMissingHeader() {
        HttpRequest request = HttpRequest.builder()
                .headers(Arrays.asList(
                        HttpHeader.parse("Content-Type: application/json")
                ))
                .build();

        Optional<HttpHeader> missing = request.getHeader("X-Missing");
        assertThat(missing).isEmpty();
    }

    @Test
    void shouldGetHeaderValue() {
        HttpRequest request = HttpRequest.builder()
                .headers(Arrays.asList(
                        HttpHeader.parse("Content-Length: 100")
                ))
                .build();

        String value = request.getHeaderValue("Content-Length");
        assertThat(value).isEqualTo("100");
    }

    @Test
    void shouldGetContentLength() {
        HttpRequest request = HttpRequest.builder()
                .headers(Arrays.asList(
                        HttpHeader.parse("Content-Length: 42")
                ))
                .body("test".getBytes(StandardCharsets.UTF_8))
                .build();

        assertThat(request.getContentLength()).isEqualTo(42);
    }

    @Test
    void shouldSerializeToBytes() {
        HttpRequest request = HttpRequest.builder()
                .method(HttpMethod.parse("GET / HTTP/1.1"))
                .headers(Arrays.asList(
                        HttpHeader.parse("Host: example.com")
                ))
                .build();

        byte[] bytes = request.toBytes();
        assertThat(bytes).isNotNull();
        assertThat(new String(bytes, StandardCharsets.UTF_8)).contains("GET / HTTP/1.1");
        assertThat(new String(bytes, StandardCharsets.UTF_8)).contains("Host: example.com");
    }
}
