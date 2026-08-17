package com.example.portfolio.controller;

import com.example.portfolio.dto.HoldingDto;
import com.example.portfolio.dto.PortfolioDto;
import com.example.portfolio.dto.RiskReportDto;
import com.example.portfolio.entity.Holding;
import com.example.portfolio.entity.Portfolio;
import com.example.portfolio.entity.RiskMetric;
import com.example.portfolio.service.PortfolioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/portfolios")
public class PortfolioController {

    private final PortfolioService portfolioService;

    public PortfolioController(PortfolioService portfolioService) {
        this.portfolioService = portfolioService;
    }

    @PostMapping
    public ResponseEntity<Portfolio> createPortfolio(@Valid @RequestBody PortfolioDto dto) {
        Portfolio created = portfolioService.createPortfolio(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public List<Portfolio> getAllPortfolios() {
        return portfolioService.getAllPortfolios();
    }

    @GetMapping("/{id}")
    public Portfolio getPortfolio(@PathVariable Long id) {
        return portfolioService.getPortfolioOrThrow(id);
    }

    @PostMapping("/{id}/holdings")
    public ResponseEntity<Holding> addHolding(@PathVariable Long id,
                                               @Valid @RequestBody HoldingDto dto) {
        Holding holding = portfolioService.addHolding(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(holding);
    }

    @GetMapping("/{id}/risk")
    public RiskReportDto getRisk(@PathVariable Long id) {
        return portfolioService.getRiskReport(id);
    }

    @GetMapping("/{id}/history")
    public List<RiskMetric> getRiskHistory(@PathVariable Long id) {
        return portfolioService.getRiskHistory(id);
    }
}
