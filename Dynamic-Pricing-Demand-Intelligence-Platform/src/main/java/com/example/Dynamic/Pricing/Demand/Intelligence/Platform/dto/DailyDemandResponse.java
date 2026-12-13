package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.BiConsumer;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyDemandResponse {

    private LocalDate date;
    private Long totalTransactions;
    private Long totalUnits;
    private BigDecimal totalRevenue;
}
