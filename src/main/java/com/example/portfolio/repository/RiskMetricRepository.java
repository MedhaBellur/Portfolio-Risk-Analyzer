package com.example.portfolio.repository;

import com.example.portfolio.entity.RiskMetric;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RiskMetricRepository extends JpaRepository<RiskMetric, Long> {

    List<RiskMetric> findByPortfolioIdOrderByComputedAtDesc(Long portfolioId);
}
