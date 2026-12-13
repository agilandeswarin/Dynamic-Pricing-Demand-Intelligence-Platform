package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.SalesBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DemandAnalyticsRepository extends JpaRepository<SalesBooking,Long> {
}
