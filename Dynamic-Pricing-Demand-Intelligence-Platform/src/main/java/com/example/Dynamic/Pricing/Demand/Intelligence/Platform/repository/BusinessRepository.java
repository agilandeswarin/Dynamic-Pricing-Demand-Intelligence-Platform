package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Business;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface BusinessRepository extends JpaRepository<Business,Long> {
    List<Business> findByIndustry(String industry);
}
