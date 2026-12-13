package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;


import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "sales_bookings")
public class SalesBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    @Column(nullable = false,unique = true)
    private String transactionCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false,precision = 12,scale = 2)
    private BigDecimal unitPrice;


    @Column(nullable = false,precision = 14,scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private LocalDateTime transactionDate;


    private String customerReference;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outlet_id",nullable = false)
    private Outlet outlet;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_service_id",nullable = false)
    private ProductService productService;

    public SalesBooking(){

    }

    @PrePersist

    public void perPersist(){
        if(transactionDate==null){
            transactionDate=LocalDateTime.now();
        }

        if (status==null){
            status=TransactionStatus.PENDING;
        }

        if (transactionType==null){
            throw new IllegalStateException("Transaction type is requird");
        }

        if (quantity==null || quantity<=0){
            throw new IllegalStateException("Quantity must be greater than zero");
        }

        if (unitPrice==null || unitPrice.signum()<0){
            throw new IllegalStateException("Unit price cannot be negative");
        }

        totalAmount=unitPrice.multiply(BigDecimal.valueOf(quantity));
    }


    // Recalculate total when quantity changes
    public void recalculateTotalAmount() {

        if (quantity == null || quantity <= 0
            || unitPrice == null
            || unitPrice.signum() < 0)
    {
        throw new IllegalStateException
            ( "Quantity and unit price must be valid" );
    }
    totalAmount = unitPrice.multiply( BigDecimal.valueOf(quantity) );

    }
}


