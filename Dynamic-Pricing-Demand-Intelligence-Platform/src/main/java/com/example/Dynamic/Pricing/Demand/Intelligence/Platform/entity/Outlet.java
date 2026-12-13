package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;


import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(name="outlets")
public class Outlet {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    @Column(nullable = false)
    private String outletName;


    @Column(nullable = false)
    private String city;


    @Column(nullable = false)
    private String state;


    @Column(nullable = false)
    private String country;


    @Column(nullable = false)
    private String address;


    private Double latitude;

    private Double longitude;

    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutletStatus status;



    // Many Outlets → One Business
    @JsonBackReference
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;




   @JsonManagedReference
    @OneToMany(
            mappedBy = "outlet",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ProductService> productServices = new ArrayList<>();


    public void addProductService(ProductService productService) {

        productServices.add(productService);

        productService.setOutlet(this);
    }


    public void removeProductService(ProductService productService) {

        productServices.remove(productService);

        productService.setOutlet(null);
    }

    @PrePersist
    public void prePersist() {
        if (status == null) {
            status = OutletStatus.OPEN;
        }
    }
}