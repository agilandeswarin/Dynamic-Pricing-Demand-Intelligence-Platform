package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceRecommendationResponse;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.DynamicPricingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dynamic-pricing")
public class DynamicPricingController {

    @Autowired
    private DynamicPricingService dynamicPricingService;

    @GetMapping("/recommendations")


    public List<PriceRecommendationResponse>getRecommendations(
            @RequestParam(defaultValue = "30")
            int historyDays,
            @RequestParam(defaultValue = "7")
            int forecastDays){

        return dynamicPricingService.getRecommendations(historyDays,forecastDays);

    }

}
