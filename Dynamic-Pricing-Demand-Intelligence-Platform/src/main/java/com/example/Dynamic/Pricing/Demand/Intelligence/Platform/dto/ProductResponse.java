package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductResponse {

    private Long id;
    private String name;
    private String description;
    private ProductServiceType type;
    private BigDecimal currentPrice;

    private Long outletId;
    private String outletName;
    private String city;
}
