package com.wagyu.api.controllers;

import com.wagyu.core.model.HttpMethod;
import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;
import com.wagyu.scanner.ScannerEngine;
import com.wagyu.scanner.checks.VulnerabilityCheck;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/scanner")
public class ScannerApiController {

    private final ScannerEngine scannerEngine;

    public ScannerApiController(ScannerEngine scannerEngine) {
        this.scannerEngine = scannerEngine;
    }

    @PostMapping("/scan")
    public CompletableFuture<ScannerEngine.ScanResult> scan(@RequestBody ScanRequest request) {
        HttpRequest httpRequest = HttpRequest.builder()
                .method(HttpMethod.parse("GET " + request.url() + " HTTP/1.1"))
                .build();

        HttpResponse httpResponse = HttpResponse.builder()
                .statusCode(200)
                .body(request.responseBody() != null ? request.responseBody().getBytes() : new byte[0])
                .build();

        return scannerEngine.scan(httpRequest, httpResponse);
    }

    @GetMapping("/checks")
    public java.util.List<String> getChecks() {
        return scannerEngine.getChecks().stream()
                .map(VulnerabilityCheck::getName)
                .toList();
    }

    public record ScanRequest(String url, String responseBody) {}
}
