package com.example.portfolio.repository;

import com.example.portfolio.entity.Holding;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HoldingRepository extends JpaRepository<Holding, Long> {

    List<Holding> findByPortfolioId(Long portfolioId);

    // Used by the scheduler to know which tickers need fresh prices.
    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT h.ticker FROM Holding h")
    List<String> findDistinctTickers();
}
