
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceApprovalResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceHistoryResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceRecommendationResponse;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.PriceHistory;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.PricingRecommendation;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.PricingRecommendationStatus;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.exception.ResourceNotFoundException;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.PriceHistoryRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.PriceRecommendationRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.ProductsRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class PriceApprovalService {

    @Autowired
    private PriceRecommendationRepository priceRecommendationRepository;

    @Autowired
    private PriceHistoryRepository priceHistoryRepository;

    @Autowired
    private ProductsRepository productsRepository;

    @Autowired
    private DynamicPricingService dynamicPricingService;


    // 1. Generate and save recommendations for review.
    @Transactional
    public List<PriceApprovalResponse> generateRecommendations(
            int historyDays,
            int forecastDays) {

        List<PriceRecommendationResponse> generated =
                dynamicPricingService.getRecommendations(
                        historyDays,
                        forecastDays
                );

        List<PricingRecommendation> savedRecommendations =
                new ArrayList<>();

        for (PriceRecommendationResponse result : generated) {

            ProductService productService =
                    productsRepository.findById(
                            result.getProductServiceId()
                    ).orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Product/service not found with ID "
                                            + result.getProductServiceId()
                            )
                    );

            PricingRecommendation recommendation =
                    new PricingRecommendation();

            recommendation.setProductService(productService);
            recommendation.setPreviousPrice(result.getCurrentPrice());
            recommendation.setRecommendedPrice(
                    result.getRecommendedPrice()
            );
            recommendation.setPredictedDemand(
                    result.getPredictedDemand()
            );
            recommendation.setPriceChangePercentage(
                    result.getPriceChangePercentage()
            );
            recommendation.setPricingAction(
                    result.getPricingAction()
            );
            recommendation.setReason(result.getReason());

            if ("READY_FOR_REVIEW".equals(
                    result.getRecommendationStatus())
                    && result.getRecommendedPrice() != null) {

                recommendation.setStatus(
                        PricingRecommendationStatus.PENDING
                );

            } else {

                recommendation.setStatus(
                        PricingRecommendationStatus.INSUFFICIENT_DATA
                );
            }

            savedRecommendations.add(
                    priceRecommendationRepository.save(recommendation)
            );
        }

        return savedRecommendations.stream()
                .map(this::mapRecommendation)
                .toList();
    }


    // 2. Get every saved recommendation.
    @Transactional(readOnly = true)
    public List<PriceApprovalResponse> getAllRecommendations() {

        return priceRecommendationRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapRecommendation)
                .toList();
    }


    // 3. Get pending recommendations.
    @Transactional(readOnly = true)
    public List<PriceApprovalResponse> getPendingRecommendations() {

        return priceRecommendationRepository
                .findByStatusOrderByCreatedAtDesc(
                        PricingRecommendationStatus.PENDING
                )
                .stream()
                .map(this::mapRecommendation)
                .toList();
    }


    // 4. Get one recommendation by ID.
    @Transactional(readOnly = true)
    public PriceApprovalResponse getRecommendation(Long id) {

        return mapRecommendation(findRecommendation(id));
    }


    // 5. Approve a pending recommendation.
    @Transactional
    public PriceApprovalResponse approveRecommendation(Long id) {

        PricingRecommendation recommendation =
                findRecommendation(id);

        requirePending(recommendation);

        recommendation.setStatus(
                PricingRecommendationStatus.APPROVED
        );

        recommendation.setReviewedAt(LocalDateTime.now());

        return mapRecommendation(
                priceRecommendationRepository.save(recommendation)
        );
    }


    // 6. Reject a pending recommendation.
    @Transactional
    public PriceApprovalResponse rejectRecommendation(
            Long id,
            String rejectionReason) {

        PricingRecommendation recommendation =
                findRecommendation(id);

        requirePending(recommendation);

        recommendation.setStatus(
                PricingRecommendationStatus.REJECTED
        );

        recommendation.setReviewedAt(LocalDateTime.now());

        if (rejectionReason != null
                && !rejectionReason.isBlank()) {

            String existingReason = recommendation.getReason();

            String updatedReason =
                    (existingReason == null || existingReason.isBlank())
                            ? "Rejection reason: " + rejectionReason.trim()
                            : existingReason
                            + " | Rejection reason: "
                            + rejectionReason.trim();

            recommendation.setReason(updatedReason);
        }

        return mapRecommendation(
                priceRecommendationRepository.save(recommendation)
        );
    }


    // 7. Apply an approved price and save price history.
    @Transactional
    public PriceApprovalResponse applyApprovedPrice(Long id) {

        PricingRecommendation recommendation =
                findRecommendation(id);

        if (recommendation.getStatus()
                != PricingRecommendationStatus.APPROVED) {

            throw new IllegalStateException(
                    "Only approved recommendations can be applied."
            );
        }

        ProductService productService =
                recommendation.getProductService();

        BigDecimal previousPrice =
                recommendation.getPreviousPrice();

        BigDecimal recommendedPrice =
                recommendation.getRecommendedPrice();

        if (recommendedPrice == null
                || recommendedPrice.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "A valid recommended price is required."
            );
        }

        Double actualCurrentPrice = productService.getCurrentPrice();

        if (actualCurrentPrice == null || previousPrice == null) {

            throw new IllegalStateException(
                    "Current price information is missing. "
                            + "Generate a new recommendation."
            );
        }

        BigDecimal actualPrice =
                BigDecimal.valueOf(actualCurrentPrice);

        // Do not apply a recommendation based on an outdated price.
        if (actualPrice.compareTo(previousPrice) != 0) {

            throw new IllegalStateException(
                    "The current product price has changed since "
                            + "this recommendation was generated. "
                            + "Generate a new recommendation."
            );
        }

        // Update the product/service's current price.
        productService.setCurrentPrice(
                recommendedPrice.doubleValue()
        );

        productsRepository.save(productService);

        // Store the price change in history.
        PriceHistory history = new PriceHistory();

        history.setProductService(productService);
        history.setRecommendation(recommendation);
        history.setOldPrice(actualPrice);
        history.setNewPrice(recommendedPrice);
        history.setChangedBy("MANUAL_APPROVAL");

        priceHistoryRepository.save(history);

        // Mark the recommendation as applied.
        recommendation.setStatus(
                PricingRecommendationStatus.APPLIED
        );

        recommendation.setAppliedAt(LocalDateTime.now());

        PricingRecommendation saved =
                priceRecommendationRepository.save(recommendation);

        return mapRecommendation(saved);
    }


    // 8. Get all price history records.
    @Transactional(readOnly = true)
    public List<PriceHistoryResponse> getAllPriceHistory() {

        return priceHistoryRepository
                .findAllByOrderByChangedAtDesc()
                .stream()
                .map(this::mapHistory)
                .toList();
    }


    // 9. Get price history for one product/service.
    @Transactional(readOnly = true)
    public List<PriceHistoryResponse> getPriceHistoryByProduct(
            Long productServiceId) {

        if (!productsRepository.existsById(productServiceId)) {

            throw new ResourceNotFoundException(
                    "Product/service not found with ID "
                            + productServiceId
            );
        }

        return priceHistoryRepository
                .findByProductServiceIdOrderByChangedAtDesc(
                        productServiceId
                )
                .stream()
                .map(this::mapHistory)
                .toList();
    }


    private PricingRecommendation findRecommendation(Long id) {

        return priceRecommendationRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Pricing recommendation not found with ID "
                                        + id
                        )
                );
    }


    private void requirePending(
            PricingRecommendation recommendation) {

        if (recommendation.getStatus()
                != PricingRecommendationStatus.PENDING) {

            throw new IllegalStateException(
                    "Only pending recommendations can be approved or rejected."
            );
        }
    }


    // Convert the saved entity into the approval response DTO.
    private PriceApprovalResponse mapRecommendation(
            PricingRecommendation recommendation) {

        ProductService product = recommendation.getProductService();

        return new PriceApprovalResponse(
                recommendation.getId(),
                product.getId(),
                product.getName(),
                product.getType().name(),
                product.getOutlet().getId(),
                product.getOutlet().getOutletName(),
                product.getOutlet().getCity(),
                recommendation.getPreviousPrice(),
                recommendation.getRecommendedPrice(),
                recommendation.getPredictedDemand(),
                recommendation.getPriceChangePercentage(),
                recommendation.getPricingAction(),
                recommendation.getReason(),
                recommendation.getStatus().name(),
                recommendation.getCreatedAt(),
                recommendation.getReviewedAt(),
                recommendation.getAppliedAt()
        );
    }


    private PriceHistoryResponse mapHistory(PriceHistory history) {

        ProductService product = history.getProductService();

        return new PriceHistoryResponse(
                history.getId(),
                product.getId(),
                product.getName(),
                product.getOutlet().getId(),
                product.getOutlet().getOutletName(),
                product.getOutlet().getCity(),
                history.getRecommendation().getId(),
                history.getOldPrice(),
                history.getNewPrice(),
                history.getChangedAt(),
                history.getChangedBy()
        );
    }
}
