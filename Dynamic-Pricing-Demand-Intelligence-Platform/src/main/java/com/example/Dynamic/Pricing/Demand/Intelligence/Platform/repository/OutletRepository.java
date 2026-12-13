package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Outlet;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.OutletStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OutletRepository extends JpaRepository<Outlet,Long> {
     List<Outlet>findByBusinessId(Long business_id);
     List<Outlet>findByCity(String city);
     List<Outlet>findByState(String state);
     List<Outlet>findByStatus(OutletStatus status);
}
