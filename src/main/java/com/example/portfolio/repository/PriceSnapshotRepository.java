package com.example.portfolio.repository;

import com.example.portfolio.entity.PriceSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PriceSnapshotRepository extends JpaRepository<PriceSnapshot, Long> {

    // Most recent snapshots first - used to grab "current price" and to
    // build the return series volatility is calculated from.
    List<PriceSnapshot> findByTickerOrderByCapturedAtDesc(String ticker);
}
