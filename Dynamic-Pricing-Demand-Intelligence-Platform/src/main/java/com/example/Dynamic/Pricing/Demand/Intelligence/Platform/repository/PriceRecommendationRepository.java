package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.PricingRecommendation;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.PricingRecommendationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PriceRecommendationRepository extends JpaRepository<PricingRecommendation,Long> {

    List<PricingRecommendation>findByStatusOrderByCreatedAtDesc(PricingRecommendationStatus status);

    List<PricingRecommendation>findAllByOrderByCreatedAtDesc();

    List<PricingRecommendation>findByProductServiceIdOrderByCreatedAtDesc(Long productServiceId);
}
