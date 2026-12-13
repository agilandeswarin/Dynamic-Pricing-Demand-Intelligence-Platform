package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.*;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.*;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.DemandAnalyticsRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.InventoryCapacityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DemandAnalyticsService {

    @Autowired
    private DemandAnalyticsRepository demandAnalyticsRepository;

    @Autowired
    private InventoryCapacityRepository inventoryCapacityRepository;


    /*
     * Only confirmed and completed transactions count as demand.
     * Cancelled, pending and refunded records are excluded.
     */

    private boolean isDemandTransaction(SalesBooking booking){
        return booking.getStatus()== TransactionStatus.CONFIRMED||
                booking.getStatus()==TransactionStatus.COMPLETED;
    }

    /*
     * Revenue is recognized only for completed transactions.
     */

    private boolean isRevenueTransaction(SalesBooking booking){
        return booking.getStatus()==TransactionStatus.COMPLETED;
    }


    private boolean isWithinDateRange(
            SalesBooking booking,
            LocalDateTime startDate,
            LocalDateTime endDate) {

        LocalDateTime transactionDate = booking.getTransactionDate();

        if (transactionDate == null) {
            return false;
        }

        if (startDate != null && transactionDate.isBefore(startDate)) {
            return false;
        }

        if (endDate != null && transactionDate.isAfter(endDate)) {
            return false;
        }

        return true;
    }

    private List<SalesBooking> getFilteredBookings(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        return demandAnalyticsRepository.findAll()
                .stream()
                .filter(this::isDemandTransaction)
                .filter(booking ->
                        isWithinDateRange(booking, startDate, endDate))
                .toList();
    }

    private BigDecimal getRevenue(List<SalesBooking> bookings) {

        return bookings.stream()
                .filter(this::isRevenueTransaction)
                .map(SalesBooking::getTotalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }




    public DemandSummaryResponse getSummary(LocalDateTime startDate, LocalDateTime endDate) {

        List<SalesBooking> bookings =
                getFilteredBookings(startDate, endDate);

        long totalTransactions = bookings.size();

        long totalUnits = bookings.stream()
                .mapToLong(booking ->
                        booking.getQuantity() == null
                                ? 0
                                : booking.getQuantity())
                .sum();

        BigDecimal totalRevenue = getRevenue(bookings);

        List<ProductDemandResponse> products =
                calculateProductDemand(bookings);

        List<LocationDemandResponse> locations =
                calculateLocationDemand(bookings);

        String topProduct = products.isEmpty()
                ? "No demand data"
                : products.get(0).getProductServiceName();

        String topLocation = locations.isEmpty()
                ? "No demand data"
                : locations.get(0).getOutletName();

        return new DemandSummaryResponse(
                totalTransactions,
                totalUnits,
                totalRevenue,
                topProduct,
                topLocation
        );

    }


    public List<ProductDemandResponse> getProductDemand(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        return calculateProductDemand(
                getFilteredBookings(startDate, endDate));
    }

    private List<ProductDemandResponse> calculateProductDemand(
            List<SalesBooking> bookings) {

        Map<Long, List<SalesBooking>> grouped =
                bookings.stream()
                        .filter(booking ->
                                booking.getProductService() != null)
                        .collect(Collectors.groupingBy(
                                booking -> booking.getProductService().getId(),
                                LinkedHashMap::new,
                                Collectors.toList()
                        ));

        List<ProductDemandResponse> result = new ArrayList<>();

        for (Map.Entry<Long, List<SalesBooking>> entry
                : grouped.entrySet()) {

            List<SalesBooking> items = entry.getValue();

            ProductService item = items.get(0).getProductService();

            long transactions = items.size();

            long units = items.stream()
                    .mapToLong(booking ->
                            booking.getQuantity() == null
                                    ? 0
                                    : booking.getQuantity())
                    .sum();

            result.add(new ProductDemandResponse(
                    item.getId(),
                    item.getName(),
                    item.getType().name(),
                    transactions,
                    units,
                    getRevenue(items)
            ));
        }

        result.sort(
                Comparator.comparingLong(
                        ProductDemandResponse::getTotalUnits
                ).reversed()
        );

        return result;
    }

    public List<LocationDemandResponse> getLocationDemand(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        return calculateLocationDemand(
                getFilteredBookings(startDate, endDate));
    }

    private List<LocationDemandResponse> calculateLocationDemand(
            List<SalesBooking> bookings) {

        Map<Long, List<SalesBooking>> grouped =
                bookings.stream()
                        .filter(booking -> booking.getOutlet() != null)
                        .collect(Collectors.groupingBy(
                                booking -> booking.getOutlet().getId(),
                                LinkedHashMap::new,
                                Collectors.toList()
                        ));

        List<LocationDemandResponse> result = new ArrayList<>();

        for (Map.Entry<Long, List<SalesBooking>> entry
                : grouped.entrySet()) {

            List<SalesBooking> items = entry.getValue();

            Outlet outlet = items.get(0).getOutlet();

            long transactions = items.size();

            long units = items.stream()
                    .mapToLong(booking ->
                            booking.getQuantity() == null
                                    ? 0
                                    : booking.getQuantity())
                    .sum();

            result.add(new LocationDemandResponse(
                    outlet.getId(),
                    outlet.getOutletName(),
                    outlet.getCity(),
                    outlet.getState(),
                    transactions,
                    units,
                    getRevenue(items)
            ));
        }

        result.sort(
                Comparator.comparingLong(
                        LocationDemandResponse::getTotalUnits
                ).reversed()
        );

        return result;
    }

    /*
     * 4. Daily demand trend
     */
    public List<DailyDemandResponse> getDailyDemand(
            LocalDateTime startDate,
            LocalDateTime endDate) {

        List<SalesBooking> bookings =
                getFilteredBookings(startDate, endDate);

        Map<LocalDate, List<SalesBooking>> grouped =
                bookings.stream()
                        .collect(Collectors.groupingBy(
                                booking ->
                                        booking.getTransactionDate().toLocalDate(),
                                LinkedHashMap::new,
                                Collectors.toList()
                        ));

        List<DailyDemandResponse> result = new ArrayList<>();

        for (Map.Entry<LocalDate, List<SalesBooking>> entry
                : grouped.entrySet()) {

            List<SalesBooking> items = entry.getValue();

            long units = items.stream()
                    .mapToLong(booking ->
                            booking.getQuantity() == null
                                    ? 0
                                    : booking.getQuantity())
                    .sum();

            result.add(new DailyDemandResponse(
                    entry.getKey(),
                    (long) items.size(),
                    units,
                    getRevenue(items)
            ));
        }

        result.sort(
                Comparator.comparing(DailyDemandResponse::getDate)
        );

        return result;
    }

    /*
     * 5. Stock and service-capacity demand
     */
    public List<CapacityDemandResponse> getCapacityDemand() {

        List<InventoryCapacity> records =
                inventoryCapacityRepository.findAll();

        List<CapacityDemandResponse> result = new ArrayList<>();

        for (InventoryCapacity record : records) {

            if (record.getStatus() != InventoryRecordStatus.ACTIVE) {
                continue;
            }

            Outlet outlet = record.getOutlet();
            ProductService item = record.getProductService();

            if (outlet == null || item == null) {
                continue;
            }

            Integer availableQuantity = record.getAvailableQuantity();
            Integer reorderLevel = record.getReorderLevel();
            Integer availableCapacity = record.getAvailableCapacity();

            Double utilizationPercentage = null;
            String demandStatus = "NORMAL";

            if ("PRODUCT".equals(record.getRecordType().name())) {

                if (availableQuantity != null
                        && reorderLevel != null
                        && availableQuantity <= reorderLevel) {
                    demandStatus = "LOW_STOCK";
                }

            } else if ("SERVICE".equals(record.getRecordType().name())) {

                Integer totalCapacity = record.getTotalCapacity();
                Integer reservedCapacity = record.getReservedCapacity();

                if (totalCapacity != null && totalCapacity > 0
                        && reservedCapacity != null) {

                    utilizationPercentage =
                            reservedCapacity * 100.0 / totalCapacity;

                    if (utilizationPercentage >= 90) {
                        demandStatus = "HIGH_UTILIZATION";
                    } else if (utilizationPercentage >= 70) {
                        demandStatus = "MODERATE_UTILIZATION";
                    }
                }
            }

            result.add(new CapacityDemandResponse(
                    outlet.getId(),
                    outlet.getOutletName(),
                    item.getId(),
                    item.getName(),
                    record.getRecordType().name(),
                    availableQuantity,
                    reorderLevel,
                    availableCapacity,
                    utilizationPercentage,
                    demandStatus
            ));
        }

        return result;
    }
}
