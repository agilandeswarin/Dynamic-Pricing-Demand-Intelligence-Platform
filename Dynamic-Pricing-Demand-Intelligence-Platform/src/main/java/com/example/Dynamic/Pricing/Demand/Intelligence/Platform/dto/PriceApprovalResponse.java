
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriceApprovalResponse {

    private Long id;

    private Long productServiceId;
    private String productServiceName;
    private String type;

    private Long outletId;
    private String outletName;
    private String city;

    private BigDecimal previousPrice;
    private BigDecimal recommendedPrice;
    private BigDecimal predictedDemand;
    private BigDecimal priceChangePercentage;

    private String pricingAction;
    private String reason;
    private String status;

    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;
    private LocalDateTime appliedAt;
}
