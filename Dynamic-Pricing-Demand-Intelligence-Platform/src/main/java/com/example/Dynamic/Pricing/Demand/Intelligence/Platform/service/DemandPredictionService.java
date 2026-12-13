
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.DemandPredictionResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Outlet;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.SalesBooking;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.TransactionStatus;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.DemandPredictionRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DemandPredictionService {

    @Autowired
    private DemandPredictionRepository demandPredictionRepository;

    private final List<TransactionStatus> includedStatuses =
            Arrays.asList(
                    TransactionStatus.CONFIRMED,
                    TransactionStatus.COMPLETED
            );


    public List<DemandPredictionResponse> predictDemand(
            int historyDays,
            int forecastDays) {

        validateDays(historyDays, forecastDays);

        LocalDate today = LocalDate.now();

        // Include historyDays calendar days, ending today.
        LocalDate historyStart = today.minusDays(historyDays - 1L);

        LocalDateTime startDate = historyStart.atStartOfDay();

        // Exclusive end includes all transactions from today.
        LocalDateTime endDate = today.plusDays(1).atStartOfDay();

        List<SalesBooking> bookings =
                demandPredictionRepository
                        .findByTransactionDateGreaterThanEqualAndTransactionDateLessThanAndStatusIn(
                                startDate,
                                endDate,
                                includedStatuses
                        );

        Map<String, List<SalesBooking>> groupedBookings =
                new LinkedHashMap<>();

        for (SalesBooking booking : bookings) {

            ProductService item = booking.getProductService();
            Outlet outlet = booking.getOutlet();

            if (item == null || outlet == null
                    || booking.getQuantity() == null) {
                continue;
            }

            String key = item.getId() + "-" + outlet.getId();

            groupedBookings
                    .computeIfAbsent(key, k -> new ArrayList<>())
                    .add(booking);
        }

        List<DemandPredictionResponse> predictions =
                new ArrayList<>();

        for (List<SalesBooking> items : groupedBookings.values()) {

            SalesBooking firstBooking = items.get(0);

            ProductService productService =
                    firstBooking.getProductService();

            Outlet outlet = firstBooking.getOutlet();

            long historicalUnits = items.stream()
                    .mapToLong(booking -> booking.getQuantity())
                    .sum();

            BigDecimal averageDailyDemand =
                    BigDecimal.valueOf(historicalUnits)
                            .divide(
                                    BigDecimal.valueOf(historyDays),
                                    2,
                                    RoundingMode.HALF_UP
                            );

            BigDecimal predictedDemand =
                    averageDailyDemand.multiply(
                            BigDecimal.valueOf(forecastDays)
                    ).setScale(2, RoundingMode.HALF_UP);

            String trend = historyDays < 14
                    ? "INSUFFICIENT_HISTORY"
                    : calculateTrend(items, today);

            predictions.add(
                    new DemandPredictionResponse(
                            productService.getId(),
                            productService.getName(),
                            productService.getType().name(),

                            outlet.getId(),
                            outlet.getOutletName(),
                            outlet.getCity(),

                            historyDays,
                            forecastDays,

                            historicalUnits,
                            averageDailyDemand,
                            predictedDemand,

                            trend
                    )
            );
        }

        // Show the items with the greatest predicted demand first.
        predictions.sort(
                Comparator.comparing(
                        DemandPredictionResponse::getPredictedDemand
                ).reversed()
        );

        return predictions;
    }


    private String calculateTrend(
            List<SalesBooking> bookings,
            LocalDate today) {

        LocalDate recentStart = today.minusDays(6);
        LocalDate previousStart = today.minusDays(13);

        long recentUnits = 0;
        long previousUnits = 0;

        for (SalesBooking booking : bookings) {

            LocalDate transactionDay =
                    booking.getTransactionDate().toLocalDate();

            if (!transactionDay.isBefore(recentStart)
                    && !transactionDay.isAfter(today)) {

                recentUnits += booking.getQuantity();

            } else if (!transactionDay.isBefore(previousStart)
                    && transactionDay.isBefore(recentStart)) {

                previousUnits += booking.getQuantity();
            }
        }

        // Avoid marking brand-new demand as a downward trend.
        if (previousUnits == 0 && recentUnits == 0) {
            return "STABLE";
        }

        if (previousUnits == 0) {
            return "HIGHER";
        }

        double changePercent =
                ((double) (recentUnits - previousUnits)
                        / previousUnits) * 100.0;

        if (changePercent >= 10.0) {
            return "HIGHER";
        }

        if (changePercent <= -10.0) {
            return "LOWER";
        }

        return "STABLE";
    }


    private void validateDays(
            int historyDays,
            int forecastDays) {

        if (historyDays < 7 || historyDays > 365) {
            throw new IllegalArgumentException(
                    "History days must be between 7 and 365"
            );
        }

        if (forecastDays < 1 || forecastDays > 90) {
            throw new IllegalArgumentException(
                    "Forecast days must be between 1 and 90"
            );
        }
    }
}
