package com.wagyu.intruder;

import com.wagyu.core.model.HttpRequest;
import com.wagyu.intruder.attack.AttackType;
import com.wagyu.intruder.position.PayloadPosition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class IntruderEngineTest {

    private IntruderEngine engine;
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(5);
        engine = new IntruderEngine(executor, new com.wagyu.core.proxy.UpstreamProxyManager());
    }

    @Test
    @Timeout(30)
    void shouldStartSniperAttack() throws Exception {
        AttackConfig config = AttackConfig.builder()
                .attackType(AttackType.SNIPER)
                .baseRequest(HttpRequest.createEmpty())
                .positions(Arrays.asList(
                        new PayloadPosition(0, 5),
                        new PayloadPosition(10, 15)
                ))
                .payloadSets(Arrays.asList(
                        Arrays.asList("payload1", "payload2")
                ))
                .build();

        CompletableFuture<AttackResult> future = engine.startAttack(config);
        AttackResult result = future.get(10, TimeUnit.SECONDS);

        assertThat(result).isNotNull();
        assertThat(result.getAttackType()).isEqualTo(AttackType.SNIPER);
        assertThat(result.getCompletedRequests()).isGreaterThan(0);
    }

    @Test
    @Timeout(30)
    void shouldStartBatteringRamAttack() throws Exception {
        AttackConfig config = AttackConfig.builder()
                .attackType(AttackType.BATTERING_RAM)
                .baseRequest(HttpRequest.createEmpty())
                .positions(Arrays.asList(
                        new PayloadPosition(0, 5),
                        new PayloadPosition(10, 15)
                ))
                .payloadSets(Arrays.asList(
                        Arrays.asList("word1", "word2", "word3")
                ))
                .build();

        CompletableFuture<AttackResult> future = engine.startAttack(config);
        AttackResult result = future.get(10, TimeUnit.SECONDS);

        assertThat(result).isNotNull();
        assertThat(result.getAttackType()).isEqualTo(AttackType.BATTERING_RAM);
    }

    @Test
    @Timeout(30)
    void shouldCancelAttack() throws Exception {
        AttackConfig config = AttackConfig.builder()
                .attackType(AttackType.SNIPER)
                .baseRequest(HttpRequest.createEmpty())
                .positions(Arrays.asList(new PayloadPosition(0, 5)))
                .payloadSets(Arrays.asList(
                        Arrays.asList("p1", "p2", "p3", "p4", "p5")
                ))
                .build();

        CompletableFuture<AttackResult> future = engine.startAttack(config);
        String attackId = future.toString().substring(future.toString().indexOf("@") + 1);

        // Cancel after a short delay
        Thread.sleep(100);
        engine.cancelAttack(attackId);

        AttackResult result = future.get(10, TimeUnit.SECONDS);
        assertThat(result).isNotNull();
    }

    @Test
    void shouldGetAttackState() {
        assertThat(engine.getAttackState("nonexistent")).isNull();
    }
}
