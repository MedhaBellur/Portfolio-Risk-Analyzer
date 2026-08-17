package com.example.portfolio.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A single recorded price for a ticker at a point in time, pulled from the
 * external market data API. Over time this builds a price history that the
 * risk engine uses to compute volatility.
 */
@Entity
@Table(name = "price_snapshots", indexes = {
        @Index(name = "idx_ticker_time", columnList = "ticker, capturedAt")
})
@Getter
@Setter
@NoArgsConstructor
public class PriceSnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ticker;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private Instant capturedAt = Instant.now();

    public PriceSnapshot(String ticker, BigDecimal price) {
        this.ticker = ticker.toUpperCase();
        this.price = price;
    }
}
