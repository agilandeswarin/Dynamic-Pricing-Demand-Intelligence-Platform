package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;


import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
@Table(name = "products_services")

public class ProductService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductServiceType type;

    @Column(length = 500)
    private String description;

    @Column(nullable = false)
    private Double basePrice;

    private Double currentPrice;

    private Integer availableQuantity;

    private Integer capacity;

    @Column(nullable = false)
    private String status;

    // Many Products/Services → One Outlet
    @JsonBackReference
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "outlet_id",
            nullable = false
    )
    private Outlet outlet;


    public ProductService() {
    }

    @PrePersist
    public void prePersist() {
        if (currentPrice == null) {
            currentPrice = basePrice;
        }

        if (status == null || status.isBlank()) {
            status = "ACTIVE";
        }
    }
}