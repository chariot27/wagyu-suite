package com.wagyu.intruder.payload;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PayloadGeneratorTest {

    @Test
    void shouldGenerateNumbers() {
        List<String> payloads = PayloadGenerator.generateNumbers(1, 5, 1);
        assertThat(payloads).containsExactly("1", "2", "3", "4", "5");
    }

    @Test
    void shouldGenerateNumbersWithStep() {
        List<String> payloads = PayloadGenerator.generateNumbers(0, 10, 2);
        assertThat(payloads).containsExactly("0", "2", "4", "6", "8", "10");
    }

    @Test
    void shouldGenerateCharacters() {
        List<String> payloads = PayloadGenerator.generateCharacters("ab", 2);
        assertThat(payloads).containsExactly("aa", "ab", "ba", "bb");
    }

    @Test
    void shouldGenerateNullBytes() {
        List<String> payloads = PayloadGenerator.generateNullBytes(3);
        assertThat(payloads).containsExactly("%00", "%00%00", "%00%00%00");
    }

    @Test
    void shouldGenerateUnicodeFuzz() {
        List<String> payloads = PayloadGenerator.generateUnicodeFuzz();
        assertThat(payloads).isNotEmpty();
        assertThat(payloads.get(0)).isEqualTo("\\u0000");
    }
}
