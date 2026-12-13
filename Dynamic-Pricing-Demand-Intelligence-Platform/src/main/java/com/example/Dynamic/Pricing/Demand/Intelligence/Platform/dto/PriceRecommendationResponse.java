package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceRecommendationResponse {

    private Long productServiceId;
    private String productServiceName;
    private String type;

    private Long outletId;
    private String outletName;
    private String city;

    private BigDecimal currentPrice;
    private BigDecimal predictedDemand;

    private Integer availableQuantity;
    private Integer availableCapacity;

    private String pricingAction;
    private BigDecimal recommendedPrice;
    private BigDecimal priceChangePercentage;

    private String reason;
    private String recommendationStatus;
}
