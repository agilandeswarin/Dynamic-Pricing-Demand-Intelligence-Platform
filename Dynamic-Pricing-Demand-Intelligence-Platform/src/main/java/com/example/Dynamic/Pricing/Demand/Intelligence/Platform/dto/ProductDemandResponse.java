package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductDemandResponse {

    private Long productServiceId;
    private String productServiceName;
    private String type;
    private Long totalTransactions;
    private Long totalUnits;
    private BigDecimal totalRevenue;
}
