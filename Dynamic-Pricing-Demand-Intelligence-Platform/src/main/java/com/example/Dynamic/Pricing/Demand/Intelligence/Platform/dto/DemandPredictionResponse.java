package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DemandPredictionResponse {

    private Long productServiceId;
    private String productServiceName;
    private String type;

    private Long outletId;
    private String outletName;
    private String city;

    private int historicalDays;
    private int forecastDays;

    private long historicalUnits;
    private BigDecimal averageDailyDemand;
    private BigDecimal predictedDemand;

    private String demandTrend;
}
