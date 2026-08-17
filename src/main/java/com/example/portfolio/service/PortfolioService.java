package com.example.portfolio.service;

import com.example.portfolio.dto.HoldingDto;
import com.example.portfolio.dto.PortfolioDto;
import com.example.portfolio.dto.RiskReportDto;
import com.example.portfolio.entity.Holding;
import com.example.portfolio.entity.PriceSnapshot;
import com.example.portfolio.entity.Portfolio;
import com.example.portfolio.entity.RiskMetric;
import com.example.portfolio.exception.ResourceNotFoundException;
import com.example.portfolio.repository.HoldingRepository;
import com.example.portfolio.repository.PortfolioRepository;
import com.example.portfolio.repository.PriceSnapshotRepository;
import com.example.portfolio.repository.RiskMetricRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final HoldingRepository holdingRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final RiskMetricRepository riskMetricRepository;
    private final MarketDataService marketDataService;
    private final RiskCalculationService riskCalculationService;

    public PortfolioService(PortfolioRepository portfolioRepository,
                             HoldingRepository holdingRepository,
                             PriceSnapshotRepository priceSnapshotRepository,
                             RiskMetricRepository riskMetricRepository,
                             MarketDataService marketDataService,
                             RiskCalculationService riskCalculationService) {
        this.portfolioRepository = portfolioRepository;
        this.holdingRepository = holdingRepository;
        this.priceSnapshotRepository = priceSnapshotRepository;
        this.riskMetricRepository = riskMetricRepository;
        this.marketDataService = marketDataService;
        this.riskCalculationService = riskCalculationService;
    }

    @Transactional
    public Portfolio createPortfolio(PortfolioDto dto) {
        return portfolioRepository.save(new Portfolio(dto.name()));
    }

    public Portfolio getPortfolioOrThrow(Long id) {
        return portfolioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Portfolio not found: " + id));
    }

    public List<Portfolio> getAllPortfolios() {
        return portfolioRepository.findAll();
    }

    /**
     * Adds a holding and immediately fetches a live price so the position
     * has at least one data point right away instead of waiting for the
     * next scheduled refresh.
     */
    @Transactional
    public Holding addHolding(Long portfolioId, HoldingDto dto) {
        Portfolio portfolio = getPortfolioOrThrow(portfolioId);

        Holding holding = new Holding(dto.ticker(), dto.quantity(), dto.avgCost());
        portfolio.addHolding(holding);
        holdingRepository.save(holding);

        BigDecimal livePrice = marketDataService.fetchCurrentPrice(holding.getTicker());
        priceSnapshotRepository.save(new PriceSnapshot(holding.getTicker(), livePrice));

        return holding;
    }

    /**
     * Computes a fresh risk report for the portfolio using the latest known
     * prices, persists it, and returns it as a response DTO.
     */
    @Transactional
    public RiskReportDto getRiskReport(Long portfolioId) {
        Portfolio portfolio = getPortfolioOrThrow(portfolioId);
        RiskMetric metric = riskCalculationService.computeAndStore(portfolio);

        return new RiskReportDto(
                portfolio.getId(),
                portfolio.getName(),
                metric.getTotalValue(),
                metric.getVolatility(),
                metric.getSharpeRatio(),
                metric.getDiversificationScore(),
                metric.getComputedAt()
        );
    }

    public List<RiskMetric> getRiskHistory(Long portfolioId) {
        getPortfolioOrThrow(portfolioId); // 404 if the portfolio doesn't exist
        return riskMetricRepository.findByPortfolioIdOrderByComputedAtDesc(portfolioId);
    }
}
