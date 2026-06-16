package com.wagyu.core.model;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class HttpHeaderTest {

    @Test
    void shouldParseValidHeader() {
        HttpHeader header = HttpHeader.parse("Content-Type: application/json");
        assertThat(header.getName()).isEqualTo("Content-Type");
        assertThat(header.getValue()).isEqualTo("application/json");
    }

    @Test
    void shouldParseHeaderWithColonInValue() {
        HttpHeader header = HttpHeader.parse("Authorization: Bearer token:123");
        assertThat(header.getName()).isEqualTo("Authorization");
        assertThat(header.getValue()).isEqualTo("Bearer token:123");
    }

    @Test
    void shouldThrowOnInvalidHeader() {
        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> HttpHeader.parse("InvalidHeader")
        );
    }

    @Test
    void shouldBeEqualIgnoreCaseName() {
        HttpHeader header1 = HttpHeader.parse("Content-Type: text/html");
        HttpHeader header2 = HttpHeader.parse("content-type: application/json");
        assertThat(header1).isEqualTo(header2);
    }

    @Test
    void shouldToStringCorrectly() {
        HttpHeader header = HttpHeader.parse("X-Custom: value");
        assertThat(header.toString()).isEqualTo("X-Custom: value");
    }
}
