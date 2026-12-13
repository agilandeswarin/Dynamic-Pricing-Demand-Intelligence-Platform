package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceHistoryRepository extends JpaRepository<PriceHistory,Long> {

    List<PriceHistory>findAllByOrderByChangedAtDesc();

    List<PriceHistory>findByProductServiceIdOrderByChangedAtDesc(Long productServiceId);
}
