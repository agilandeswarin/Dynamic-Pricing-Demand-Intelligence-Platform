package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LocationDemandResponse {

    private Long outletId;
    private String outletName;
    private String city;
    private String state;
    private Long totalTransactions;
    private Long totalUnits;
    private BigDecimal totalRevenue;
}
