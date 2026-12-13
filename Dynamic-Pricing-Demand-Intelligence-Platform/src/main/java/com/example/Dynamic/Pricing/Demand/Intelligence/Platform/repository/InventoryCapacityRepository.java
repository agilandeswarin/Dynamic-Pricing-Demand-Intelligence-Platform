package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.InventoryCapacity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryCapacityRepository extends JpaRepository<InventoryCapacity,Long> {


    List<InventoryCapacity>findByOutletId(Long outletId);

    List<InventoryCapacity>findByProductServiceId(Long productServiceId);


    Optional<InventoryCapacity> findByOutletIdAndProductServiceId(
            Long outletId,
            Long productServiceId
    );

}
