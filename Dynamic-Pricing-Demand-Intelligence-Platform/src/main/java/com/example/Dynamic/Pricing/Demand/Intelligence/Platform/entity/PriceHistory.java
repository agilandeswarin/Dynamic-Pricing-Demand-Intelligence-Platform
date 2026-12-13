package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;


import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "price_history")
public class PriceHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "product_service_id",nullable = false)

    private ProductService productService;

    @OneToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "recommendation_id",nullable = false,unique = true)
    private PricingRecommendation recommendation;

    @Column(nullable = false,precision = 14,scale = 2)
    private BigDecimal oldPrice;

    @Column(nullable = false,precision = 14,scale = 2)
    private BigDecimal newPrice;

    @Column(nullable = false,updatable = false)
    private LocalDateTime changedAt;

    @Column(length = 100)
    private String changedBy;

    @PrePersist
    public void beforeInsert(){
        if (changedAt==null){
            changedAt=LocalDateTime.now();
        }

        if (changedBy==null || changedBy.isBlank()){
            changedBy="SYSTEM";
        }
    }
}
