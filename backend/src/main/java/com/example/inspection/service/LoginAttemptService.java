package com.example.inspection.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks failed login attempts per username and per client IP.
 * After repeated failures the account or IP is temporarily locked
 * to mitigate brute-force password guessing.
 */
@Service
public class LoginAttemptService {
    private static final Logger log = LoggerFactory.getLogger(LoginAttemptService.class);

    // Per-username: 5 consecutive failures lock the account for 15 minutes.
    private static final int MAX_USERNAME_ATTEMPTS = 5;
    private static final long USERNAME_LOCK_MS = Duration.ofMinutes(15).toMillis();

    // Per-IP: 20 consecutive failures block the IP for 15 minutes.
    private static final int MAX_IP_ATTEMPTS = 20;
    private static final long IP_BLOCK_MS = Duration.ofMinutes(15).toMillis();

    private static final int MAX_TRACKED_KEYS = 10_000;

    private final ConcurrentHashMap<String, AttemptTracker> usernameTrackers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AttemptTracker> ipTrackers = new ConcurrentHashMap<>();

    public void recordFailure(String username, String ip) {
        if (username != null && !username.isBlank()) {
            if (usernameTrackers.size() >= MAX_TRACKED_KEYS) {
                evictExpired(usernameTrackers, USERNAME_LOCK_MS);
            }
            usernameTrackers.compute(username,
                    (k, t) -> bump(t, MAX_USERNAME_ATTEMPTS, USERNAME_LOCK_MS));
        }
        if (ip != null && !ip.isBlank()) {
            if (ipTrackers.size() >= MAX_TRACKED_KEYS) {
                evictExpired(ipTrackers, IP_BLOCK_MS);
            }
            ipTrackers.compute(ip,
                    (k, t) -> bump(t, MAX_IP_ATTEMPTS, IP_BLOCK_MS));
        }
    }

    @Scheduled(fixedDelay = 600_000L)
    public void evictExpiredEntries() {
        int removedUsers = evictExpired(usernameTrackers, USERNAME_LOCK_MS);
        int removedIps = evictExpired(ipTrackers, IP_BLOCK_MS);
        if (removedUsers > 0 || removedIps > 0) {
            log.debug("清理过期登录限流记录：用户名 {} 条，IP {} 条", removedUsers, removedIps);
        }
    }

    int trackedUsernameCount() {
        return usernameTrackers.size();
    }

    int trackedIpCount() {
        return ipTrackers.size();
    }

    private int evictExpired(ConcurrentHashMap<String, AttemptTracker> map, long lockMs) {
        long now = System.currentTimeMillis();
        int before = map.size();
        map.entrySet().removeIf(entry -> now - entry.getValue().lastFailureAt > lockMs);
        return Math.max(0, before - map.size());
    }

    public void recordSuccess(String username) {
        if (username != null) usernameTrackers.remove(username);
    }

    public boolean isLocked(String username) {
        if (username == null || username.isBlank()) return false;
        return isBlocked(usernameTrackers.get(username), MAX_USERNAME_ATTEMPTS, USERNAME_LOCK_MS);
    }

    public boolean isIpBlocked(String ip) {
        if (ip == null || ip.isBlank()) return false;
        return isBlocked(ipTrackers.get(ip), MAX_IP_ATTEMPTS, IP_BLOCK_MS);
    }

    public long getRemainingLockMinutes(String username) {
        if (username == null || username.isBlank()) return 0;
        AttemptTracker t = usernameTrackers.get(username);
        if (t == null || t.count < MAX_USERNAME_ATTEMPTS) return 0;
        long remaining = USERNAME_LOCK_MS - (System.currentTimeMillis() - t.lastFailureAt);
        return remaining <= 0 ? 0 : (remaining + 60_000 - 1) / 60_000;
    }

    private static AttemptTracker bump(AttemptTracker existing, int maxAttempts, long lockMs) {
        long now = System.currentTimeMillis();
        if (existing == null) return new AttemptTracker(1, now);
        // If the lock window has passed since the last failure, reset.
        if (now - existing.lastFailureAt > lockMs) return new AttemptTracker(1, now);
        return new AttemptTracker(existing.count + 1, now);
    }

    private static boolean isBlocked(AttemptTracker tracker, int maxAttempts, long lockMs) {
        if (tracker == null || tracker.count < maxAttempts) return false;
        return System.currentTimeMillis() - tracker.lastFailureAt < lockMs;
    }

    private static final class AttemptTracker {
        final int count;
        final long lastFailureAt;

        AttemptTracker(int count, long lastFailureAt) {
            this.count = count;
            this.lastFailureAt = lastFailureAt;
        }
    }
}
