package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductsRepository  extends JpaRepository<ProductService,Long> {

    List<ProductService>findByOutletId(Long outletId);

    List<ProductService>findByCategory(String category);

    List<ProductService>findByType(ProductServiceType type);

    List<ProductService>findByStatus(String status);

    List<ProductService> findByOutlet_IdAndStatus(
            Long outletId,
            String status
    );
}
