package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;


import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "pricing_recommendations")
public class PricingRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "product_service_id",nullable = false)
    private ProductService productService;

    @Column(precision = 14,scale = 2)
    private BigDecimal previousPrice;


    @Column(precision = 14,scale = 2)
    private BigDecimal recommendedPrice;

    @Column(precision = 14,scale = 2)
    private BigDecimal predictedDemand;

    @Column(precision = 8,scale = 2)
    private BigDecimal priceChangePercentage;

    @Column(length = 20)
    private String pricingAction;

    @Column(length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length = 30)
    private PricingRecommendationStatus status;

    @Column(nullable = false,updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime reviewedAt;

    private  LocalDateTime appliedAt;

    @PrePersist

    public void beforeInsert(){
        if (createdAt==null){
            createdAt=LocalDateTime.now();
        }
        if (status==null){
            status=PricingRecommendationStatus.PENDING;
        }
    }


}
