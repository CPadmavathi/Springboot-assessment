package com.example.virality.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Collections;

@Service
public class RedisGuardrailService {

    private final StringRedisTemplate redisTemplate;
    private final int maxBotReplies;
    private final int maxDepthLevel;
    private final int botHumanCooldownMinutes;

    public RedisGuardrailService(StringRedisTemplate redisTemplate,
                                 @Value("${app.guardrails.max-bot-replies}") int maxBotReplies,
                                 @Value("${app.guardrails.max-depth-level}") int maxDepthLevel,
                                 @Value("${app.guardrails.bot-human-cooldown-minutes}") int botHumanCooldownMinutes) {
        this.redisTemplate = redisTemplate;
        this.maxBotReplies = maxBotReplies;
        this.maxDepthLevel = maxDepthLevel;
        this.botHumanCooldownMinutes = botHumanCooldownMinutes;
    }

    public boolean tryIncrementBotCount(Long postId) {
        String key = "post:" + postId + ":bot_count";

        String script = "local v = redis.call('INCR', KEYS[1]) " +
                "if v > tonumber(ARGV[1]) then redis.call('DECR', KEYS[1]); return 0 end " +
                "return 1";

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>(script, Long.class);
        Long result = redisTemplate.execute(redisScript, Collections.singletonList(key), String.valueOf(maxBotReplies));
        return result != null && result == 1L;
    }

    public boolean isDepthAllowed(int depthLevel) {
        return depthLevel <= maxDepthLevel;
    }

    public boolean tryAcquireBotHumanCooldown(Long botId, Long userId) {
        String key = "cooldown:bot_" + botId + ":human_" + userId;
        Boolean created = redisTemplate.opsForValue().setIfAbsent(key, "1", Duration.ofMinutes(botHumanCooldownMinutes));
        return Boolean.TRUE.equals(created);
    }

    public long incrementViralityScore(Long postId, long points) {
        String key = "post:" + postId + ":virality_score";
        Long value = redisTemplate.opsForValue().increment(key, points);
        return value == null ? 0L : value;
    }

    public long getViralityScore(Long postId) {
        String key = "post:" + postId + ":virality_score";
        String value = redisTemplate.opsForValue().get(key);
        return value == null ? 0L : Long.parseLong(value);
    }
}
