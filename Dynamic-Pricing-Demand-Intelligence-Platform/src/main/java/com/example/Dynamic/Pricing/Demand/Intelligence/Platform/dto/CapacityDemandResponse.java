package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CapacityDemandResponse {

    private Long outletId;
    private String outletName;

    private Long productServiceId;
    private String productServiceName;
    private String type;

    private Integer availableQuantity;
    private Integer reorderLevel;

    private Integer availableCapacity;
    private Double utilizationPercentage;

    private String demandStatus;
}
