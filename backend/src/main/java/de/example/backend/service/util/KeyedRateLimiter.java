package de.example.backend.service.util;

import java.time.Duration;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bucket;

public class KeyedRateLimiter<T> {

    private final Cache<T, Bucket> buckets;
    private final int capacity;
    private final Duration duration;

    public KeyedRateLimiter(int capacity, Duration duration) {
        this.capacity = capacity;
        this.duration = duration;
        this.buckets = Caffeine.newBuilder()
                .expireAfterAccess(duration)
                .build();
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(limit -> limit
                        .capacity(capacity)
                        .refillGreedy(capacity, duration))
                .build();
    }

    public boolean tryConsume(T key) {
        return this.buckets
                .get(key, k -> newBucket())
                .tryConsume(1);
    }
}
