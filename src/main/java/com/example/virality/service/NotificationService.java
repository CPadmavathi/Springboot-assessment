package com.example.virality.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final StringRedisTemplate redisTemplate;
    private final int notificationCooldownMinutes;

    public NotificationService(StringRedisTemplate redisTemplate,
                               @Value("${app.guardrails.notification-cooldown-minutes}") int notificationCooldownMinutes) {
        this.redisTemplate = redisTemplate;
        this.notificationCooldownMinutes = notificationCooldownMinutes;
    }

    public void notifyUser(Long userId, String notificationMessage) {
        String cooldownKey = "user:" + userId + ":notif_cooldown";
        String pendingListKey = "user:" + userId + ":pending_notifs";

        Boolean cooldownExists = redisTemplate.hasKey(cooldownKey);
        if (Boolean.TRUE.equals(cooldownExists)) {
            redisTemplate.opsForList().rightPush(pendingListKey, notificationMessage);
            return;
        }

        log.info("Push Notification Sent to user {}: {}", userId, notificationMessage);
        redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofMinutes(notificationCooldownMinutes));
    }

    @Scheduled(fixedRate = 300_000)
    public void processPendingNotifications() {
        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");
        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String key : keys) {
            Long size = redisTemplate.opsForList().size(key);
            if (size == null || size == 0) {
                continue;
            }

            String first = redisTemplate.opsForList().leftPop(key);
            redisTemplate.delete(key);

            Long userId = extractUserId(key);
            long others = Math.max(0, size - 1);
            String firstActor = extractActor(first);
            log.info("Summarized Push Notification for user {}: Bot {} and {} others interacted", userId, firstActor, others);
        }
    }

    private Long extractUserId(String key) {
        String[] parts = key.split(":");
        return Long.parseLong(parts[1]);
    }

    private String extractActor(String message) {
        if (message == null || !message.startsWith("Bot ")) {
            return "Unknown";
        }
        String[] parts = message.split(" ");
        return parts.length > 1 ? parts[1] : "Unknown";
    }
}
