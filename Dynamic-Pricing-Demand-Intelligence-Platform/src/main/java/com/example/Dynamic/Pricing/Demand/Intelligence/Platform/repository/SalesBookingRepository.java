package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.SalesBooking;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.TransactionStatus;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.TransactionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SalesBookingRepository extends JpaRepository<SalesBooking,Long> {

      List<SalesBooking>findByOutletId(Long outletId);

      List<SalesBooking>findByProductServiceId(Long productServiceId);

      List<SalesBooking>findByTransactionType(TransactionType type);

      List<SalesBooking>findByStatus(TransactionStatus status);

      List<SalesBooking>findByTransactionDateBetween(LocalDateTime start,LocalDateTime end);
}
