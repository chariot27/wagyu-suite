package com.wagyu.api.controllers;

import com.wagyu.core.model.HttpMethod;
import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.repeater.RepeaterEngine;
import org.springframework.web.bind.annotation.*;

import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/repeater")
public class RepeaterApiController {

    private final RepeaterEngine repeaterEngine;

    public RepeaterApiController(RepeaterEngine repeaterEngine) {
        this.repeaterEngine = repeaterEngine;
    }

    @PostMapping("/send")
    public CompletableFuture<ProxyTransaction> sendRequest(@RequestBody RepeaterRequest request) {
        HttpRequest httpRequest = HttpRequest.builder()
                .method(HttpMethod.parse(request.method() + " " + request.url() + " HTTP/1.1"))
                .build();
        return repeaterEngine.sendRequest(httpRequest);
    }

    public record RepeaterRequest(String method, String url, String body, String headers) {}
}
