package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceHistoryResponse {

    private Long id;

    private Long productServiceId;
    private String productServiceName;

    private Long outletId;
    private String outletName;
    private String city;

    private Long recommendationId;

    private BigDecimal oldPrice;
    private BigDecimal newPrice;

    private LocalDateTime changedAt;
    private String changedBy;
}
