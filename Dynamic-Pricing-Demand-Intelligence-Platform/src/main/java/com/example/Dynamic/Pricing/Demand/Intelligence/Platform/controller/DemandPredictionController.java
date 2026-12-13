package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.DemandPredictionResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.DemandPredictionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/demand-prediction")
public class DemandPredictionController {

    @Autowired
   private DemandPredictionService demandPredictionService;

    @GetMapping

    public List<DemandPredictionResponse>predictDemand(@RequestParam(defaultValue = "30")
                                                       int historyDays,
                                                       @RequestParam(defaultValue = "7")
                                                       int forecastDays){

        return demandPredictionService.predictDemand(historyDays,forecastDays);
    }



}
