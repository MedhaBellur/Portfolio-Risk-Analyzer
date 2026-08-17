package com.example.portfolio.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A deliberately simple, hand-rolled cache instead of Redis/Caffeine.
 *
 * Why manual instead of a caching library: free-tier market data APIs
 * rate-limit you (Finnhub free tier = 60 calls/min). Without ANY caching,
 * refreshing several holdings every time someone hits GET /risk would burn
 * through that fast. This is intentionally readable so you can explain the
 * mechanics in an interview instead of saying "the annotation handles it" -
 * you can point to exactly how a cache entry expires.
 *
 * In a production system you'd reach for Caffeine (in-process) or Redis
 * (shared across instances) instead of a ConcurrentHashMap, but the concept
 * - key, value, timestamp, TTL check - is identical.
 */
@Component
public class PriceCache {

    private record CachedPrice(BigDecimal price, Instant fetchedAt) {}

    private final ConcurrentHashMap<String, CachedPrice> cache = new ConcurrentHashMap<>();

    /** How long a cached price is considered "fresh" before we re-fetch it. */
    private static final long TTL_SECONDS = 60;

    public BigDecimal get(String ticker) {
        CachedPrice cached = cache.get(ticker.toUpperCase());
        if (cached == null) {
            return null;
        }
        boolean expired = Instant.now().isAfter(cached.fetchedAt().plusSeconds(TTL_SECONDS));
        return expired ? null : cached.price();
    }

    public void put(String ticker, BigDecimal price) {
        cache.put(ticker.toUpperCase(), new CachedPrice(price, Instant.now()));
    }
}
