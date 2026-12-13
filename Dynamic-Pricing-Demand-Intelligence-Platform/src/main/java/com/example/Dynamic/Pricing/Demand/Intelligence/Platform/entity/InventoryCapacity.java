
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(
        name = "inventory_capacity",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_inventory_outlet_item",
                        columnNames = {"outlet_id", "product_service_id"}
                )
        }
)
public class InventoryCapacity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Product or Service, derived from ProductService
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductServiceType recordType;

    // Physical product inventory
    private Integer totalStock;
    private Integer reservedStock;
    private Integer reorderLevel;

    // Service capacity
    private Integer totalCapacity;
    private Integer reservedCapacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InventoryRecordStatus status;

    private LocalDateTime lastUpdated;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "outlet_id", nullable = false)
    private Outlet outlet;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_service_id", nullable = false)
    private ProductService productService;

    public InventoryCapacity() {
    }

    @PrePersist
    @PreUpdate
    public void beforeSave() {
        lastUpdated = LocalDateTime.now();

        if (status == null) {
            status = InventoryRecordStatus.ACTIVE;
        }
    }

    public Integer getAvailableQuantity() {
        if (recordType != ProductServiceType.PRODUCT
                || totalStock == null
                || reservedStock == null) {
            return null;
        }

        return totalStock - reservedStock;
    }

    public Integer getAvailableCapacity() {
        if (recordType != ProductServiceType.SERVICE
                || totalCapacity == null
                || reservedCapacity == null) {
            return null;
        }

        return totalCapacity - reservedCapacity;
    }
}