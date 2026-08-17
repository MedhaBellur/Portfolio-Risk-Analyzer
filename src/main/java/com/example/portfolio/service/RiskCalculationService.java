package com.example.portfolio.service;

import com.example.portfolio.entity.Holding;
import com.example.portfolio.entity.PriceSnapshot;
import com.example.portfolio.entity.Portfolio;
import com.example.portfolio.entity.RiskMetric;
import com.example.portfolio.repository.PriceSnapshotRepository;
import com.example.portfolio.repository.RiskMetricRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;

/**
 * Where the "risk" in Portfolio Risk Analyzer actually happens.
 *
 * All formulas here are the standard, well-known ones used across finance -
 * no machine learning, just statistics:
 *
 *  - Volatility        = standard deviation of daily returns
 *  - Sharpe ratio       = (average return - risk free rate) / volatility
 *  - Diversification    = 1 - Herfindahl-Hirschman Index (HHI) of position
 *                          weights; higher = more evenly spread across tickers
 */
@Service
public class RiskCalculationService {

    // Approximate annual risk-free rate (e.g. short-term T-bill yield).
    // In a real system this would come from a config value or its own API.
    private static final BigDecimal RISK_FREE_RATE_DAILY =
            BigDecimal.valueOf(0.05).divide(BigDecimal.valueOf(252), MathContext.DECIMAL64);

    private final PriceSnapshotRepository priceSnapshotRepository;
    private final RiskMetricRepository riskMetricRepository;

    public RiskCalculationService(PriceSnapshotRepository priceSnapshotRepository,
                                   RiskMetricRepository riskMetricRepository) {
        this.priceSnapshotRepository = priceSnapshotRepository;
        this.riskMetricRepository = riskMetricRepository;
    }

    /**
     * Computes and persists a fresh risk snapshot for the given portfolio,
     * using the most recent price stored for each holding's ticker.
     */
    public RiskMetric computeAndStore(Portfolio portfolio) {
        List<Holding> holdings = portfolio.getHoldings();

        BigDecimal totalValue = BigDecimal.ZERO;
        // Collect a simple daily-return series per position, then average
        // it into one portfolio-level volatility figure. This is a
        // simplification of true covariance-based portfolio risk (which
        // would require a full covariance matrix) but is transparent,
        // explainable, and correct for a single-position sanity check -
        // a good trade-off to be upfront about in an interview.
        BigDecimal weightedVolatility = BigDecimal.ZERO;
        BigDecimal weightedReturn = BigDecimal.ZERO;

        for (Holding h : holdings) {
            List<PriceSnapshot> history = priceSnapshotRepository
                    .findByTickerOrderByCapturedAtDesc(h.getTicker());

            if (history.isEmpty()) continue;

            BigDecimal currentPrice = history.get(0).getPrice();
            BigDecimal positionValue = currentPrice.multiply(h.getQuantity());
            totalValue = totalValue.add(positionValue);

            BigDecimal[] stats = dailyReturnStats(history);
            BigDecimal avgReturn = stats[0];
            BigDecimal stdDev = stats[1];

            weightedReturn = weightedReturn.add(avgReturn.multiply(positionValue));
            weightedVolatility = weightedVolatility.add(stdDev.multiply(positionValue));
        }

        BigDecimal volatility = BigDecimal.ZERO;
        BigDecimal sharpe = BigDecimal.ZERO;

        if (totalValue.compareTo(BigDecimal.ZERO) > 0) {
            volatility = weightedVolatility.divide(totalValue, MathContext.DECIMAL64);
            BigDecimal avgReturn = weightedReturn.divide(totalValue, MathContext.DECIMAL64);

            if (volatility.compareTo(BigDecimal.ZERO) > 0) {
                sharpe = avgReturn.subtract(RISK_FREE_RATE_DAILY)
                        .divide(volatility, MathContext.DECIMAL64);
            }
        }

        BigDecimal diversification = diversificationScore(holdings, totalValue);

        RiskMetric metric = new RiskMetric(
                portfolio,
                totalValue.setScale(2, RoundingMode.HALF_UP),
                volatility.setScale(6, RoundingMode.HALF_UP),
                sharpe.setScale(4, RoundingMode.HALF_UP),
                diversification.setScale(4, RoundingMode.HALF_UP)
        );

        return riskMetricRepository.save(metric);
    }

    /**
     * Returns [averageDailyReturn, standardDeviationOfReturns] computed from
     * a price history ordered newest-first.
     */
    private BigDecimal[] dailyReturnStats(List<PriceSnapshot> historyNewestFirst) {
        if (historyNewestFirst.size() < 2) {
            // Not enough data points yet to compute a meaningful return series.
            return new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO};
        }

        // Walk oldest -> newest to compute period-over-period returns.
        List<PriceSnapshot> oldestFirst = new java.util.ArrayList<>(historyNewestFirst);
        java.util.Collections.reverse(oldestFirst);

        List<BigDecimal> returns = new java.util.ArrayList<>();
        for (int i = 1; i < oldestFirst.size(); i++) {
            BigDecimal prev = oldestFirst.get(i - 1).getPrice();
            BigDecimal curr = oldestFirst.get(i).getPrice();
            if (prev.compareTo(BigDecimal.ZERO) == 0) continue;
            BigDecimal dailyReturn = curr.subtract(prev).divide(prev, MathContext.DECIMAL64);
            returns.add(dailyReturn);
        }

        if (returns.isEmpty()) {
            return new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO};
        }

        BigDecimal sum = returns.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal mean = sum.divide(BigDecimal.valueOf(returns.size()), MathContext.DECIMAL64);

        BigDecimal sumSquaredDiffs = BigDecimal.ZERO;
        for (BigDecimal r : returns) {
            BigDecimal diff = r.subtract(mean);
            sumSquaredDiffs = sumSquaredDiffs.add(diff.multiply(diff));
        }
        BigDecimal variance = sumSquaredDiffs.divide(BigDecimal.valueOf(returns.size()), MathContext.DECIMAL64);
        BigDecimal stdDev = sqrt(variance);

        return new BigDecimal[]{mean, stdDev};
    }

    /**
     * 1 - HHI (Herfindahl-Hirschman Index) of position weights.
     * HHI = sum(weight_i^2). A single-stock portfolio has HHI = 1 -> score 0
     * (no diversification). An evenly split N-stock portfolio approaches
     * score (1 - 1/N) as N grows - the standard way to quantify concentration risk.
     */
    private BigDecimal diversificationScore(List<Holding> holdings, BigDecimal totalValue) {
        if (holdings.isEmpty() || totalValue.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal hhi = BigDecimal.ZERO;
        for (Holding h : holdings) {
            List<PriceSnapshot> history = priceSnapshotRepository
                    .findByTickerOrderByCapturedAtDesc(h.getTicker());
            if (history.isEmpty()) continue;

            BigDecimal positionValue = history.get(0).getPrice().multiply(h.getQuantity());
            BigDecimal weight = positionValue.divide(totalValue, MathContext.DECIMAL64);
            hhi = hhi.add(weight.multiply(weight));
        }

        return BigDecimal.ONE.subtract(hhi);
    }

    /** BigDecimal has no built-in sqrt before Java 9's MathContext trick; Newton's method is simple and precise. */
    private BigDecimal sqrt(BigDecimal value) {
        if (value.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        BigDecimal x = value;
        BigDecimal guess = value.divide(BigDecimal.valueOf(2), MathContext.DECIMAL64);
        for (int i = 0; i < 30; i++) {
            guess = guess.add(x.divide(guess, MathContext.DECIMAL64))
                    .divide(BigDecimal.valueOf(2), MathContext.DECIMAL64);
        }
        return guess;
    }
}
