package com.wagyu.intruder;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.core.model.HttpResponse;
import com.wagyu.core.model.ProxyTransaction;
import com.wagyu.intruder.attack.AttackType;
import com.wagyu.intruder.payload.PayloadProcessor;
import com.wagyu.intruder.position.PayloadPosition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class IntruderEngine {
    private static final Logger logger = LoggerFactory.getLogger(IntruderEngine.class);

    private final Executor intruderExecutor;
    private final ConcurrentMap<String, AttackState> activeAttacks = new ConcurrentHashMap<>();

    public IntruderEngine(@org.springframework.beans.factory.annotation.Qualifier("intruderExecutor") Executor intruderExecutor) {
        this.intruderExecutor = intruderExecutor;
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

    private HttpRequest applyPayloads(HttpRequest baseRequest, List<PayloadPosition> positions, List<String> payloads) {
        // Implementation for applying payloads to request
        return baseRequest;
    }

    private ProxyTransaction sendRequest(HttpRequest request) {
        // Implementation for sending request
        return new ProxyTransaction(request);
    }

    private String calculateHash(HttpResponse response) {
        if (response == null) return "";
        return String.valueOf(response.getBody() != null ? response.getBody().length : 0);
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
