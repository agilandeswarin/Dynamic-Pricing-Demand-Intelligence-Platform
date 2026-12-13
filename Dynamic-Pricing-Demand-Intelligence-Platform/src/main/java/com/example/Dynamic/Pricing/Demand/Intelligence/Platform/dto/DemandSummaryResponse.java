package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DemandSummaryResponse {

    private Long totalTransactions;
    private Long totalUnits;
    private BigDecimal totalRevenue;
    private String topProduct;
    private String topLocation;

}
