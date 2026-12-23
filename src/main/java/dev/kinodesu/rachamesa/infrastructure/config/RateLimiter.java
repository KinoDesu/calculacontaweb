package dev.kinodesu.rachamesa.infrastructure.config;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Balde de tokens em memória, um por chave (chave de mesa, IP etc.).
 * Serve para limitar a vazão sem depender de infraestrutura externa.
 */
@Component
public class RateLimiter {

    private static final int MAX_BUCKETS = 10_000;
    private static final long STALE_NANOS = 10 * 60_000_000_000L; // 10 min

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final AtomicLong checks = new AtomicLong();

    public boolean tryAcquire(String id, double ratePerSecond, int capacity) {
        evictStaleIfNeeded();
        return bucket(id, ratePerSecond, capacity).tryAcquire(ratePerSecond, capacity);
    }

    /** Segundos até o próximo token ficar disponível (mínimo 1). */
    public long retryAfterSeconds(String id, double ratePerSecond, int capacity) {
        Bucket bucket = buckets.get(id);
        if (bucket == null) {
            return 1;
        }
        return Math.max(1, bucket.retryAfterSeconds(ratePerSecond, capacity));
    }

    private Bucket bucket(String id, double ratePerSecond, int capacity) {
        return buckets.computeIfAbsent(id, key -> new Bucket(capacity, ratePerSecond));
    }

    private void evictStaleIfNeeded() {
        // Varredura barata: só a cada 1000 checagens e quando o mapa cresce.
        if (buckets.size() <= MAX_BUCKETS || checks.incrementAndGet() % 1000 != 0) {
            return;
        }

        long now = System.nanoTime();
        buckets.entrySet().removeIf(entry -> entry.getValue().isStale(now, STALE_NANOS));
    }

    private static final class Bucket {
        private double tokens;
        private long lastNanos;

        Bucket(int capacity, double ratePerSecond) {
            this.tokens = capacity;
            this.lastNanos = System.nanoTime();
        }

        synchronized boolean tryAcquire(double ratePerSecond, int capacity) {
            refill(ratePerSecond, capacity);
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return true;
            }
            return false;
        }

        synchronized long retryAfterSeconds(double ratePerSecond, int capacity) {
            refill(ratePerSecond, capacity);
            if (tokens >= 1.0) {
                return 0;
            }
            return (long) Math.ceil((1.0 - tokens) / ratePerSecond);
        }

        synchronized boolean isStale(long now, long staleNanos) {
            return tokens >= 0 && now - lastNanos > staleNanos;
        }

        private void refill(double ratePerSecond, int capacity) {
            long now = System.nanoTime();
            double elapsedSeconds = (now - lastNanos) / 1_000_000_000.0;
            tokens = Math.min(capacity, tokens + elapsedSeconds * ratePerSecond);
            lastNanos = now;
        }
    }
}
