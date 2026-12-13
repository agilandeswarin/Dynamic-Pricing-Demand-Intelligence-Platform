package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.InventoryRecordStatus;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InventoryCapacityResponse {

    private Long id;

    private Long outletId;
    private String outletName;
    private String city;

    private Long productServiceId;
    private String productServiceName;
    private ProductServiceType recordType;

    private Integer totalStock;
    private Integer reservedStock;
    private Integer availableQuantity;
    private Integer reorderLevel;

    private Integer totalCapacity;
    private Integer reservedCapacity;
    private Integer availableCapacity;

    private InventoryRecordStatus status;
    private LocalDateTime lastUpdated;

}
