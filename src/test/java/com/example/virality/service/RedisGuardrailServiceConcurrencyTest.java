package com.example.virality.service;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Disabled("Requires running Redis instance; run manually for concurrency verification")
class RedisGuardrailServiceConcurrencyTest {

    @Autowired
    private RedisGuardrailService redisGuardrailService;

    @Test
    void shouldAllowOnly100BotRepliesUnderConcurrency() throws ExecutionException, InterruptedException {
        int attempts = 250;
        Long postId = 999L;
        ExecutorService pool = Executors.newFixedThreadPool(30);

        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            tasks.add(() -> redisGuardrailService.tryIncrementBotCount(postId));
        }

        List<Future<Boolean>> futures = pool.invokeAll(tasks);
        pool.shutdown();

        long success = 0;
        for (Future<Boolean> future : futures) {
            if (future.get()) {
                success++;
            }
        }

        assertEquals(100, success);
        assertTrue(redisGuardrailService.getViralityScore(postId) >= 0);
    }
}
