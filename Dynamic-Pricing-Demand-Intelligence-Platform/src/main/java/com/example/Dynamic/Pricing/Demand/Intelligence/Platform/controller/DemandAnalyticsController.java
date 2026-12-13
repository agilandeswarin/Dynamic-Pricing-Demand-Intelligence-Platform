package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.*;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.DemandAnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/demand-analytics")
public class DemandAnalyticsController {

    @Autowired
    DemandAnalyticsService demandAnalyticsService;

    @GetMapping("/summary")

    public DemandSummaryResponse getSummary(@RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                            LocalDateTime startDate,
                                            @RequestParam(required = false)
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                            LocalDateTime endDate) {
        return demandAnalyticsService.getSummary(startDate, endDate);
    }

//2. High-demand products and services

    @GetMapping("/products")
    public List<ProductDemandResponse> getProductDemand(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return demandAnalyticsService.getProductDemand(
                startDate, endDate);
    }

    /*
     * 3. Demand by outlet and location
     */
    @GetMapping("/locations")
    public List<LocationDemandResponse> getLocationDemand(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return demandAnalyticsService.getLocationDemand(
                startDate, endDate);
    }

    /*
     * 4. Daily demand and revenue trend
     */
    @GetMapping("/daily")
    public List<DailyDemandResponse> getDailyDemand(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime startDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime endDate) {

        return demandAnalyticsService.getDailyDemand(
                startDate, endDate);
    }

    /*
     * 5. Stock and capacity demand alerts
     */
    @GetMapping("/capacity")
    public List<CapacityDemandResponse> getCapacityDemand() {

        return demandAnalyticsService.getCapacityDemand();
    }
}