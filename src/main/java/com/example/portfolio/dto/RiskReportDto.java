package com.example.portfolio.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Response body returned by GET /api/portfolios/{id}/risk */
public record RiskReportDto(
        Long portfolioId,
        String portfolioName,
        BigDecimal totalValue,
        BigDecimal volatility,
        BigDecimal sharpeRatio,
        BigDecimal diversificationScore,
        Instant computedAt
) {
}
