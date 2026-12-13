
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.DemandPredictionResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceRecommendationResponse;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.InventoryCapacity;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.InventoryCapacityRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.ProductsRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class DynamicPricingService {

    @Autowired
    private ProductsRepository productsRepository;

    @Autowired
    private InventoryCapacityRepository inventoryCapacityRepository;

    @Autowired
    private DemandPredictionService demandPredictionService;


    private static final BigDecimal MIN_PRICE_MULTIPLIER =
            new BigDecimal("0.85");

    private static final BigDecimal MAX_PRICE_MULTIPLIER =
            new BigDecimal("1.15");


    public List<PriceRecommendationResponse> getRecommendations(
            int historyDays,
            int forecastDays) {

        List<DemandPredictionResponse> predictions =
                demandPredictionService.predictDemand(
                        historyDays,
                        forecastDays
                );

        // Key format: productServiceId-outletId
        Map<String, DemandPredictionResponse> predictionMap =
                new HashMap<>();

        for (DemandPredictionResponse prediction : predictions) {

            String key = createKey(
                    prediction.getProductServiceId(),
                    prediction.getOutletId()
            );

            predictionMap.put(key, prediction);
        }

        List<ProductService> items =
                productsRepository.findAll();

        List<PriceRecommendationResponse> recommendations =
                new ArrayList<>();

        for (ProductService item : items) {

            if (item.getOutlet() == null) {
                continue;
            }

            Long productId = item.getId();
            Long outletId = item.getOutlet().getId();

            String key = createKey(productId, outletId);

            DemandPredictionResponse prediction =
                    predictionMap.get(key);

            Optional<InventoryCapacity> inventoryOptional =
                    inventoryCapacityRepository
                            .findByOutletIdAndProductServiceId(
                                    outletId,
                                    productId
                            );

            InventoryCapacity inventory =
                    inventoryOptional.orElse(null);

            PriceRecommendationResponse recommendation =
                    calculateRecommendation(
                            item,
                            inventory,
                            prediction
                    );

            recommendations.add(recommendation);
        }

        return recommendations;
    }


    private PriceRecommendationResponse calculateRecommendation(
            ProductService item,
            InventoryCapacity inventory,
            DemandPredictionResponse prediction) {

        Double currentPriceValue = item.getCurrentPrice();

        BigDecimal currentPrice = currentPriceValue == null
                ? null
                : BigDecimal.valueOf(currentPriceValue);

        Integer availableQuantity = null;
        Integer availableCapacity = null;

        Long outletId = item.getOutlet().getId();

        String outletName = item.getOutlet().getOutletName();
        String city = item.getOutlet().getCity();

        String type = item.getType().name();

        BigDecimal predictedDemand = prediction == null
                ? BigDecimal.ZERO
                : prediction.getPredictedDemand();

        // No valid price means we cannot calculate a recommendation.
        if (currentPrice == null
                || currentPrice.compareTo(BigDecimal.ZERO) <= 0) {

            return buildResponse(
                    item, outletId, outletName, city,
                    currentPrice, predictedDemand,
                    null, null,
                    "MAINTAIN", currentPrice,
                    BigDecimal.ZERO,
                    "A valid current price is required.",
                    "INSUFFICIENT_DATA"
            );
        }

        // Historical transactions are needed for the forecast.
        if (prediction == null
                || "INSUFFICIENT_HISTORY".equals(
                prediction.getDemandTrend())) {

            return buildResponse(
                    item, outletId, outletName, city,
                    currentPrice, predictedDemand,
                    null, null,
                    "MAINTAIN", currentPrice,
                    BigDecimal.ZERO,
                    "Insufficient historical demand data.",
                    "INSUFFICIENT_DATA"
            );
        }

        if (inventory == null) {

            return buildResponse(
                    item, outletId, outletName, city,
                    currentPrice, predictedDemand,
                    null, null,
                    "MAINTAIN", currentPrice,
                    BigDecimal.ZERO,
                    "Inventory or capacity data is missing.",
                    "INSUFFICIENT_DATA"
            );
        }

        if (inventory.getStatus() == null
                || !"ACTIVE".equals(inventory.getStatus().name())) {

            return buildResponse(
                    item, outletId, outletName, city,
                    currentPrice, predictedDemand,
                    null, null,
                    "MAINTAIN", currentPrice,
                    BigDecimal.ZERO,
                    "Inventory or capacity record is not active.",
                    "INSUFFICIENT_DATA"
            );
        }

        Number availableValue;
        Number totalValue;
        Number reservedValue;

        if ("PRODUCT".equals(type)) {

            availableValue = inventory.getAvailableQuantity();
            totalValue = inventory.getTotalStock();
            reservedValue = inventory.getReservedStock();

            availableQuantity = availableValue == null
                    ? null : availableValue.intValue();

        } else {

            availableValue = inventory.getAvailableCapacity();
            totalValue = inventory.getTotalCapacity();
            reservedValue = inventory.getReservedCapacity();

            availableCapacity = availableValue == null
                    ? null : availableValue.intValue();
        }

        if (availableValue == null
                || totalValue == null
                || reservedValue == null
                || totalValue.doubleValue() <= 0) {

            return buildResponse(
                    item, outletId, outletName, city,
                    currentPrice, predictedDemand,
                    availableQuantity, availableCapacity,
                    "MAINTAIN", currentPrice,
                    BigDecimal.ZERO,
                    "Inventory or capacity values are incomplete.",
                    "INSUFFICIENT_DATA"
            );
        }

        double utilization =
                reservedValue.doubleValue()
                        / totalValue.doubleValue() * 100.0;

        String trend = prediction.getDemandTrend();

        double adjustmentPercent = 0.0;
        String action = "MAINTAIN";
        String reason = "Demand and availability do not require a price change.";

        if ("HIGHER".equals(trend) && utilization >= 70.0) {

            adjustmentPercent = 10.0;
            action = "INCREASE";
            reason = "Demand is rising and stock or capacity utilization is high.";

        } else if ("HIGHER".equals(trend) && utilization >= 40.0) {

            adjustmentPercent = 5.0;
            action = "INCREASE";
            reason = "Demand is rising with moderate stock or capacity utilization.";

        } else if ("LOWER".equals(trend) && utilization <= 40.0) {

            adjustmentPercent = -5.0;
            action = "DECREASE";
            reason = "Demand is falling and stock or capacity is available.";

        } else if ("STABLE".equals(trend) && utilization >= 90.0) {

            adjustmentPercent = 3.0;
            action = "INCREASE";
            reason = "Availability is very limited, although demand is stable.";
        }

        BigDecimal multiplier = BigDecimal.ONE.add(
                BigDecimal.valueOf(adjustmentPercent)
                        .divide(new BigDecimal("100"), 4,
                                RoundingMode.HALF_UP)
        );

        BigDecimal recommendedPrice =
                currentPrice.multiply(multiplier);

        // Keep price changes within 15% of the current price.
        BigDecimal minimumPrice =
                currentPrice.multiply(MIN_PRICE_MULTIPLIER);

        BigDecimal maximumPrice =
                currentPrice.multiply(MAX_PRICE_MULTIPLIER);

        if (recommendedPrice.compareTo(minimumPrice) < 0) {
            recommendedPrice = minimumPrice;
        }

        if (recommendedPrice.compareTo(maximumPrice) > 0) {
            recommendedPrice = maximumPrice;
        }

        recommendedPrice = recommendedPrice.setScale(
                2, RoundingMode.HALF_UP
        );

        BigDecimal actualChange = recommendedPrice
                .subtract(currentPrice)
                .multiply(new BigDecimal("100"))
                .divide(currentPrice, 2, RoundingMode.HALF_UP);

        // Derive the final action from the actual rounded price.
        if (actualChange.compareTo(BigDecimal.ZERO) > 0) {
            action = "INCREASE";
        } else if (actualChange.compareTo(BigDecimal.ZERO) < 0) {
            action = "DECREASE";
        } else {
            action = "MAINTAIN";
        }

        return buildResponse(
                item, outletId, outletName, city,
                currentPrice, predictedDemand,
                availableQuantity, availableCapacity,
                action, recommendedPrice, actualChange,
                reason, "READY_FOR_REVIEW"
        );
    }


    private PriceRecommendationResponse buildResponse(
            ProductService item,
            Long outletId,
            String outletName,
            String city,
            BigDecimal currentPrice,
            BigDecimal predictedDemand,
            Integer availableQuantity,
            Integer availableCapacity,
            String action,
            BigDecimal recommendedPrice,
            BigDecimal changePercent,
            String reason,
            String status) {

        return new PriceRecommendationResponse(
                item.getId(),
                item.getName(),
                item.getType().name(),
                outletId,
                outletName,
                city,
                currentPrice,
                predictedDemand,
                availableQuantity,
                availableCapacity,
                action,
                recommendedPrice,
                changePercent,
                reason,
                status
        );
    }


    private String createKey(Long productId, Long outletId) {

        return productId + "-" + outletId;
    }
}
