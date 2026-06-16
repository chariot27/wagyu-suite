package com.wagyu.core.model;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class HttpResponseTest {

    @Test
    void shouldCreateEmptyResponse() {
        HttpResponse response = HttpResponse.createEmpty();
        assertThat(response).isNotNull();
        assertThat(response.getHeaders()).isNotNull().isEmpty();
        assertThat(response.getTimestamp()).isNotNull();
    }

    @Test
    void shouldGetBodyAsString() {
        HttpResponse response = HttpResponse.builder()
                .body("response body".getBytes(StandardCharsets.UTF_8))
                .build();
        assertThat(response.getBodyAsString()).isEqualTo("response body");
    }

    @Test
    void shouldSetBodyAsString() {
        HttpResponse response = HttpResponse.createEmpty();
        response.setBodyAsString("new response");
        assertThat(response.getBody()).isEqualTo("new response".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void shouldGetHeaderByName() {
        HttpResponse response = HttpResponse.builder()
                .headers(Arrays.asList(
                        HttpHeader.parse("Content-Type: text/html"),
                        HttpHeader.parse("Server: nginx")
                ))
                .build();

        Optional<HttpHeader> contentType = response.getHeader("Content-Type");
        assertThat(contentType).isPresent();
        assertThat(contentType.get().getValue()).isEqualTo("text/html");
    }

    @Test
    void shouldDetectRedirect() {
        HttpResponse response = HttpResponse.builder()
                .statusCode(301)
                .statusText("Moved Permanently")
                .build();
        assertThat(response.isRedirect()).isTrue();
    }

    @Test
    void shouldDetectSuccess() {
        HttpResponse response = HttpResponse.builder()
                .statusCode(200)
                .statusText("OK")
                .build();
        assertThat(response.isSuccess()).isTrue();
    }

    @Test
    void shouldDetectError() {
        HttpResponse response = HttpResponse.builder()
                .statusCode(500)
                .statusText("Internal Server Error")
                .build();
        assertThat(response.isError()).isTrue();
    }

    @Test
    void shouldSerializeToBytes() {
        HttpResponse response = HttpResponse.builder()
                .httpVersion("HTTP/1.1")
                .statusCode(200)
                .statusText("OK")
                .headers(Arrays.asList(
                        HttpHeader.parse("Content-Type: text/plain")
                ))
                .body("Hello".getBytes(StandardCharsets.UTF_8))
                .build();

        byte[] bytes = response.toBytes();
        assertThat(bytes).isNotNull();
        String content = new String(bytes, StandardCharsets.UTF_8);
        assertThat(content).contains("HTTP/1.1 200 OK");
        assertThat(content).contains("Content-Type: text/plain");
    }
}
