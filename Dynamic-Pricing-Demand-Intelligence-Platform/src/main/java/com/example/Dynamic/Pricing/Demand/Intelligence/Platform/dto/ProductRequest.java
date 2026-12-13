package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductRequest {

    private String name;
    private String category;
    private String description;

    private ProductServiceType type;

    private Double basePrice;

    private Integer availableQuantity;
    private Integer capacity;

    private String status;
}
