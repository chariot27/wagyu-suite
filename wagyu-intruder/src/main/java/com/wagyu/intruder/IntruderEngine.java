package com.wagyu.intruder;

import com.wagyu.core.model.HttpHeader;
import com.wagyu.core.model.HttpMethod;
import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;
import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.intruder.attack.AttackType;
import com.wagyu.intruder.payload.PayloadProcessor;
import com.wagyu.intruder.position.PayloadPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class IntruderEngine {
    private static final Logger logger = LoggerFactory.getLogger(IntruderEngine.class);

    private final Executor intruderExecutor;
    private final com.wagyu.core.proxy.UpstreamProxyManager upstreamProxyManager;
    private final ConcurrentMap<String, AttackState> activeAttacks = new ConcurrentHashMap<>();

    public IntruderEngine(@org.springframework.beans.factory.annotation.Qualifier("intruderExecutor") Executor intruderExecutor,
                          com.wagyu.core.proxy.UpstreamProxyManager upstreamProxyManager) {
        this.intruderExecutor = intruderExecutor;
        this.upstreamProxyManager = upstreamProxyManager;
    }

    public CompletableFuture<AttackResult> startAttack(AttackConfig config) {
        String attackId = java.util.UUID.randomUUID().toString();
        AttackState state = new AttackState(attackId, config);
        activeAttacks.put(attackId, state);

        logger.info("Starting {} attack with {} positions",
                config.getAttackType().getDisplayName(),
                config.getPositions().size());

        return CompletableFuture.supplyAsync(() -> {
            try {
                return executeAttack(state);
            } finally {
                activeAttacks.remove(attackId);
            }
        }, intruderExecutor);
    }

    private AttackResult executeAttack(AttackState state) {
        AttackConfig config = state.getConfig();
        List<List<String>> payloadCombinations = generatePayloadCombinations(config);

        AtomicInteger completed = new AtomicInteger(0);
        int total = payloadCombinations.size();
        List<AttackResultItem> results = new ArrayList<>();

        for (List<String> payloads : payloadCombinations) {
            if (state.isCancelled()) {
                logger.info("Attack {} cancelled", state.getAttackId());
                break;
            }

            try {
                HttpRequest modifiedRequest = applyPayloads(config.getBaseRequest(), config.getPositions(), payloads);
                ProxyTransaction transaction = sendRequest(modifiedRequest);

                AttackResultItem item = AttackResultItem.builder()
                        .payloads(payloads)
                        .request(modifiedRequest)
                        .response(transaction.getResponse())
                        .responseLength(transaction.getResponse() != null ?
                                transaction.getResponse().getContentLength() : 0)
                        .responseTimeMs(transaction.getResponse() != null ?
                                transaction.getResponse().getResponseTimeMs() : 0)
                        .responseHash(calculateHash(transaction.getResponse()))
                        .build();

                results.add(item);
                completed.incrementAndGet();

                logger.debug("Attack progress: {}/{}", completed.get(), total);

            } catch (Exception e) {
                logger.error("Error during attack", e);
            }
        }

        return AttackResult.builder()
                .attackId(state.getAttackId())
                .attackType(config.getAttackType())
                .totalRequests(total)
                .completedRequests(completed.get())
                .results(results)
                .build();
    }

    private List<List<String>> generatePayloadCombinations(AttackConfig config) {
        List<List<String>> combinations = new ArrayList<>();

        switch (config.getAttackType()) {
            case SNIPER -> {
                for (int i = 0; i < config.getPositions().size(); i++) {
                    for (String payload : config.getPayloadSets().get(0)) {
                        List<String> combination = new ArrayList<>();
                        for (int j = 0; j < config.getPositions().size(); j++) {
                            combination.add(j == i ? payload : "");
                        }
                        combinations.add(combination);
                    }
                }
            }
            case BATTERING_RAM -> {
                for (String payload : config.getPayloadSets().get(0)) {
                    List<String> combination = new ArrayList<>();
                    for (int i = 0; i < config.getPositions().size(); i++) {
                        combination.add(payload);
                    }
                    combinations.add(combination);
                }
            }
            case PITCHFORK -> {
                List<List<String>> payloadSets = config.getPayloadSets();
                int maxSize = payloadSets.stream().mapToInt(List::size).max().orElse(0);
                for (int i = 0; i < maxSize; i++) {
                    List<String> combination = new ArrayList<>();
                    for (List<String> payloadSet : payloadSets) {
                        combination.add(i < payloadSet.size() ? payloadSet.get(i) : "");
                    }
                    combinations.add(combination);
                }
            }
            case CLUSTER_BOMB -> {
                generateClusterBombCombinations(config.getPayloadSets(), 0, new ArrayList<>(), combinations);
            }
        }

        return combinations;
    }

    private void generateClusterBombCombinations(List<List<String>> payloadSets, int index,
                                                  List<String> current, List<List<String>> results) {
        if (index == payloadSets.size()) {
            results.add(new ArrayList<>(current));
            return;
        }

        for (String payload : payloadSets.get(index)) {
            current.add(payload);
            generateClusterBombCombinations(payloadSets, index + 1, current, results);
            current.remove(current.size() - 1);
        }
    }

    /**
     * Applies payloads at the specified positions by splicing into the raw request bytes.
     * Positions are processed in REVERSE order to preserve offsets.
     */
    private HttpRequest applyPayloads(HttpRequest baseRequest, List<PayloadPosition> positions, List<String> payloads) {
        // Serialize the base request to a raw string for manipulation
        byte[] rawBytes = baseRequest.toBytes();
        String raw = new String(rawBytes, java.nio.charset.StandardCharsets.UTF_8);

        // Apply payloads in reverse order to preserve earlier offsets
        for (int i = positions.size() - 1; i >= 0; i--) {
            PayloadPosition pos = positions.get(i);
            String payload = i < payloads.size() ? payloads.get(i) : "";
            if (pos.getStartIndex() >= 0 && pos.getEndIndex() <= raw.length() && pos.getStartIndex() <= pos.getEndIndex()) {
                raw = raw.substring(0, pos.getStartIndex()) + payload + raw.substring(pos.getEndIndex());
            }
        }

        // Parse the modified raw string back into an HttpRequest
        String[] parts = raw.split("\r\n\r\n", 2);
        if (parts.length == 0) return baseRequest;

        String headerSection = parts[0];
        byte[] body = parts.length > 1 ? parts[1].getBytes(java.nio.charset.StandardCharsets.UTF_8) : null;

        String[] lines = headerSection.split("\r\n");
        if (lines.length == 0) return baseRequest;

        HttpMethod method = HttpMethod.parse(lines[0]);
        List<HttpHeader> headers = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].isBlank()) {
                try {
                    headers.add(HttpHeader.parse(lines[i]));
                } catch (Exception ignored) {}
            }
        }

        return HttpRequest.builder()
                .id(java.util.UUID.randomUUID().toString())
                .method(method)
                .headers(headers)
                .body(body)
                .timestamp(Instant.now())
                .build();
    }

    /**
     * Actually sends an HTTP request to the target server using HttpURLConnection.
     */
    private ProxyTransaction sendRequest(HttpRequest request) {
        ProxyTransaction transaction = new ProxyTransaction(request);
        try {
            String uriStr = request.getMethod().getUri();
            URL targetUrl;
            if (uriStr.startsWith("http://") || uriStr.startsWith("https://")) {
                targetUrl = new URI(uriStr).toURL();
            } else {
                // Try to reconstruct from Host header
                String host = request.getHeaderValue("Host");
                if (host != null) {
                    targetUrl = new URI("http://" + host + uriStr).toURL();
                } else {
                    targetUrl = new URI(uriStr).toURL();
                }
            }

            HttpURLConnection conn = (HttpURLConnection) targetUrl.openConnection(upstreamProxyManager.getProxy());
            conn.setRequestMethod(request.getMethod().getName());
            conn.setConnectTimeout(10_000);
            conn.setReadTimeout(30_000);
            conn.setInstanceFollowRedirects(false);

            if (request.getHeaders() != null) {
                for (HttpHeader h : request.getHeaders()) {
                    conn.setRequestProperty(h.getName(), h.getValue());
                }
            }

            if (request.getBody() != null && request.getBody().length > 0) {
                conn.setDoOutput(true);
                conn.getOutputStream().write(request.getBody());
                conn.getOutputStream().flush();
            }

            long startMs = System.currentTimeMillis();
            int statusCode = conn.getResponseCode();
            InputStream is = statusCode >= 400 ? conn.getErrorStream() : conn.getInputStream();
            byte[] responseBody = (is != null) ? is.readAllBytes() : new byte[0];
            long elapsed = System.currentTimeMillis() - startMs;

            List<HttpHeader> respHeaders = new ArrayList<>();
            conn.getHeaderFields().forEach((name, values) -> {
                if (name != null) {
                    respHeaders.add(new HttpHeader(name, String.join(", ", values)));
                }
            });

            HttpResponse response = HttpResponse.builder()
                    .statusCode(statusCode)
                    .headers(respHeaders)
                    .body(responseBody)
                    .responseTimeMs(elapsed)
                    .timestamp(Instant.now())
                    .build();
            transaction.setResponse(response);

        } catch (Exception e) {
            logger.error("Intruder request failed: {}", e.getMessage());
        }
        return transaction;
    }

    private String calculateHash(HttpResponse response) {
        if (response == null || response.getBody() == null) return "";
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(response.getBody());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(response.getBody().length);
        }
    }

    public void cancelAttack(String attackId) {
        AttackState state = activeAttacks.get(attackId);
        if (state != null) {
            state.setCancelled(true);
            logger.info("Attack {} cancellation requested", attackId);
        }
    }

    public AttackState getAttackState(String attackId) {
        return activeAttacks.get(attackId);
    }
}
