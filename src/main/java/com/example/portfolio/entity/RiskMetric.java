package com.example.portfolio.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A stored, point-in-time risk report for a Portfolio. Persisting these lets
 * you show how a portfolio's risk profile trends over time (a nice chart in
 * a future frontend, and a great interview talking point).
 */
@Entity
@Table(name = "risk_metrics")
@Getter
@Setter
@NoArgsConstructor
public class RiskMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "portfolio_id", nullable = false)
    private Portfolio portfolio;

    private BigDecimal totalValue;
    private BigDecimal volatility;      // standard deviation of daily returns
    private BigDecimal sharpeRatio;      // risk-adjusted return
    private BigDecimal diversificationScore; // 0-1, higher = more spread across tickers

    @Column(nullable = false, updatable = false)
    private Instant computedAt = Instant.now();

    public RiskMetric(Portfolio portfolio, BigDecimal totalValue, BigDecimal volatility,
                       BigDecimal sharpeRatio, BigDecimal diversificationScore) {
        this.portfolio = portfolio;
        this.totalValue = totalValue;
        this.volatility = volatility;
        this.sharpeRatio = sharpeRatio;
        this.diversificationScore = diversificationScore;
    }
}
