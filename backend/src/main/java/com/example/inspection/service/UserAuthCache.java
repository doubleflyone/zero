package com.example.inspection.service;

import com.example.inspection.mapper.UserMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UserAuthCache {
    private static final long TTL_MILLIS = Duration.ofSeconds(30).toMillis();

    private final UserMapper userMapper;
    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public UserAuthCache(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public Optional<AuthUser> findActiveUser(String username) {
        long now = System.currentTimeMillis();
        CacheEntry cached = cache.get(username);
        if (cached != null && cached.expiresAt() > now) {
            return Optional.of(cached.user());
        }

        Optional<AuthUser> loaded = userMapper.findByUsername(username)
                .filter(user -> "active".equals(user.getStatus()))
                .map(user -> new AuthUser(user.getUsername(), user.getRole()));

        if (loaded.isPresent()) {
            cache.put(username, new CacheEntry(loaded.get(), now + TTL_MILLIS));
        } else {
            cache.remove(username);
        }
        return loaded;
    }

    public void invalidate(String username) {
        if (username != null) cache.remove(username);
    }

    @Scheduled(fixedDelay = 300_000L)
    public void evictExpiredEntries() {
        long now = System.currentTimeMillis();
        cache.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
    }

    public record AuthUser(String username, String role) {}
    private record CacheEntry(AuthUser user, long expiresAt) {}
}
