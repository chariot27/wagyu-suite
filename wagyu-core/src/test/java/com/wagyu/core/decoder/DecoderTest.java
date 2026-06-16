package com.wagyu.core.decoder;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class DecoderTest {

    @Test
    void shouldBase64EncodeDecode() {
        String original = "Hello Wagyu Suite!";
        String encoded = Decoder.base64Encode(original);
        String decoded = Decoder.base64Decode(encoded);
        assertThat(decoded).isEqualTo(original);
        assertThat(encoded).isEqualTo("SGVsbG8gV2FneXUgU3VpdGUh");
    }

    @Test
    void shouldUrlEncodeDecode() {
        String original = "param=value with spaces&foo=bar";
        String encoded = Decoder.urlEncode(original);
        String decoded = Decoder.urlDecode(encoded);
        assertThat(decoded).isEqualTo(original);
    }

    @Test
    void shouldHexEncodeDecode() {
        String original = "Wagyu";
        String encoded = Decoder.hexEncode(original);
        assertThat(encoded).isEqualTo("5761677975");
        String decoded = Decoder.hexDecode(encoded);
        assertThat(decoded).isEqualTo(original);
    }

    @Test
    void shouldHtmlEntityEncodeDecode() {
        String original = "test <script> alert(1) </script>";
        String encoded = Decoder.htmlEntityEncode(original);
        assertThat(encoded).contains("&lt;");
        assertThat(encoded).contains("&gt;");
        String decoded = Decoder.htmlEntityDecode(encoded);
        assertThat(decoded).isEqualTo(original);
    }

    @Test
    void shouldGenerateMd5Hash() {
        String hash = Decoder.md5Hash("password");
        assertThat(hash).isEqualTo("5f4dcc3b5aa765d61d8327deb882cf99");
        assertThat(hash).hasSize(32);
    }

    @Test
    void shouldGenerateSha256Hash() {
        String hash = Decoder.sha256Hash("wagyu");
        assertThat(hash).hasSize(64);
    }

    @Test
    void shouldEncodeWithEnum() {
        String result = Decoder.encode("test", Decoder.Encoding.HEX);
        assertThat(result).isEqualTo("74657374");
    }

    @Test
    void shouldBase64UrlEncodeDecode() {
        String original = "test+value/with=special";
        String encoded = Decoder.base64UrlEncode(original);
        String decoded = Decoder.base64UrlDecode(encoded);
        assertThat(decoded).isEqualTo(original);
    }
}
