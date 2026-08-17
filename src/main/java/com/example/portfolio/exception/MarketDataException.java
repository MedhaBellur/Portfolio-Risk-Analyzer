package com.example.portfolio.exception;

/**
 * Thrown when the external stock price API call fails (timeout, rate limit,
 * bad response, etc). Kept as its own type so the caller can decide whether
 * to fall back to the last known DB price instead of crashing the request -
 * this is the kind of resilience decision interviewers like to hear about.
 */
public class MarketDataException extends RuntimeException {
    public MarketDataException(String message, Throwable cause) {
        super(message, cause);
    }

    public MarketDataException(String message) {
        super(message);
    }
}
