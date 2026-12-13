package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.SalesBooking;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface DemandPredictionRepository extends JpaRepository<SalesBooking,Long> {

   List<SalesBooking>findByTransactionDateGreaterThanEqualAndTransactionDateLessThanAndStatusIn
           (LocalDateTime startDate,
            LocalDateTime endDate,
            Collection<TransactionStatus> statuses);

}
