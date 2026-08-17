package com.example.portfolio.service;

import com.example.portfolio.config.PriceCache;
import com.example.portfolio.exception.MarketDataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Talks to the Finnhub external API to fetch live stock quotes.
 *
 * Free docs: https://finnhub.io/docs/api/quote
 * Sign up for a free API key at https://finnhub.io/register and set it via
 * the FINNHUB_API_KEY environment variable (see application.properties).
 *
 * A PriceCache sits in front of the real HTTP call. Free-tier APIs rate-limit
 * you (Finnhub free tier = 60 calls/min), so if five people all hit
 * GET /risk for the same portfolio within a minute, we don't want five
 * outbound calls for the same ticker - we want one, with the rest served
 * from cache. See PriceCache for the TTL mechanics.
 */
@Service
public class MarketDataService {

    private static final Logger log = LoggerFactory.getLogger(MarketDataService.class);

    private final RestTemplate restTemplate;
    private final PriceCache priceCache;
    private final String baseUrl;
    private final String apiKey;

    public MarketDataService(RestTemplate restTemplate,
                              PriceCache priceCache,
                              @Value("${market.api.base-url}") String baseUrl,
                              @Value("${market.api.key}") String apiKey) {
        this.restTemplate = restTemplate;
        this.priceCache = priceCache;
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
    }

    /**
     * Fetches the latest quote for a ticker, going through the cache first.
     * Finnhub's /quote endpoint returns JSON like:
     * { "c": 191.23, "h": 192.0, "l": 189.1, "o": 190.0, "pc": 189.5, "t": 169... }
     * "c" is the current price - that's the field we care about here.
     */
    public BigDecimal fetchCurrentPrice(String ticker) {
        String symbol = ticker.toUpperCase();

        BigDecimal cached = priceCache.get(symbol);
        if (cached != null) {
            log.debug("Cache hit for {}", symbol);
            return cached;
        }

        BigDecimal livePrice = callExternalApi(symbol);
        priceCache.put(symbol, livePrice);
        return livePrice;
    }

    private BigDecimal callExternalApi(String symbol) {
        String url = String.format("%s/quote?symbol=%s&token=%s", baseUrl, symbol, apiKey);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            if (response == null || response.get("c") == null) {
                throw new MarketDataException("Empty response from market data API for " + symbol);
            }

            double current = ((Number) response.get("c")).doubleValue();
            if (current <= 0) {
                // Finnhub returns 0 for unknown/invalid symbols instead of an error status.
                throw new MarketDataException("No price data available for ticker: " + symbol);
            }
            return BigDecimal.valueOf(current);

        } catch (RestClientException ex) {
            // Network failure, timeout, non-2xx response, malformed JSON, etc.
            log.error("Failed to fetch price for {}: {}", symbol, ex.getMessage());
            throw new MarketDataException("Market data API call failed for ticker: " + symbol, ex);
        }
    }
}
