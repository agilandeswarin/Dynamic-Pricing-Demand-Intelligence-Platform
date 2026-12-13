package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.InventoryRecordStatus;
import lombok.Data;

@Data
public class InventoryCapacityRequest {


    private Integer totalStock;
    private Integer reservedStock;
    private Integer reorderLevel;

    private Integer totalCapacity;
    private Integer reservedCapacity;

    private InventoryRecordStatus status;


}
