package com.wagyu.api.controllers;

import com.wagyu.core.decoder.Decoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/decoder")
public class DecoderApiController {

    @PostMapping("/encode")
    public DecodeResult encode(@RequestBody DecodeRequest request) {
        Decoder.Encoding encoding = Decoder.Encoding.valueOf(request.encoding());
        return new DecodeResult(Decoder.encode(request.input(), encoding));
    }

    @PostMapping("/decode")
    public DecodeResult decode(@RequestBody DecodeRequest request) {
        Decoder.Encoding encoding = Decoder.Encoding.valueOf(request.encoding());
        return new DecodeResult(Decoder.decode(request.input(), encoding));
    }

    @PostMapping("/hash")
    public DecodeResult hash(@RequestBody HashRequest request) {
        String result = switch (request.algorithm().toUpperCase()) {
            case "MD5" -> Decoder.md5Hash(request.input());
            case "SHA1" -> Decoder.sha1Hash(request.input());
            case "SHA256" -> Decoder.sha256Hash(request.input());
            default -> throw new IllegalArgumentException("Unknown algorithm: " + request.algorithm());
        };
        return new DecodeResult(result);
    }

    public record DecodeRequest(String input, String encoding) {}
    public record DecodeResult(String output) {}
    public record HashRequest(String input, String algorithm) {}
}
