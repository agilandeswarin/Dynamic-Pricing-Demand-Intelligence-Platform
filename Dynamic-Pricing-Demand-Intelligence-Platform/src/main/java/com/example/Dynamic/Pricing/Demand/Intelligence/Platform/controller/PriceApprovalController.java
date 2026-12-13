
package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceApprovalResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.PriceHistoryResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.PriceApprovalService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/price-approvals")
public class PriceApprovalController {

    @Autowired
    private PriceApprovalService priceApprovalService;


    // 1. Generate and save recommendations.
    @PostMapping("/generate")
    public List<PriceApprovalResponse> generateRecommendations(
            @RequestParam(defaultValue = "30") int historyDays,
            @RequestParam(defaultValue = "7") int forecastDays) {

        return priceApprovalService.generateRecommendations(
                historyDays,
                forecastDays
        );
    }


    // 2. Get all saved recommendations.
    @GetMapping
    public List<PriceApprovalResponse> getAllRecommendations() {

        return priceApprovalService.getAllRecommendations();
    }


    // 3. Get pending recommendations.
    @GetMapping("/pending")
    public List<PriceApprovalResponse> getPendingRecommendations() {

        return priceApprovalService.getPendingRecommendations();
    }


    // 4. Get one recommendation.
    @GetMapping("/{id}")
    public PriceApprovalResponse getRecommendation(
            @PathVariable Long id) {

        return priceApprovalService.getRecommendation(id);
    }


    // 5. Approve a pending recommendation.
    @PutMapping("/{id}/approve")
    public PriceApprovalResponse approveRecommendation(
            @PathVariable Long id) {

        return priceApprovalService.approveRecommendation(id);
    }


    // 6. Reject a pending recommendation.
    @PutMapping("/{id}/reject")
    public PriceApprovalResponse rejectRecommendation(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {

        return priceApprovalService.rejectRecommendation(id, reason);
    }


    // 7. Apply an approved recommendation.
    @PutMapping("/{id}/apply")
    public PriceApprovalResponse applyApprovedPrice(
            @PathVariable Long id) {

        return priceApprovalService.applyApprovedPrice(id);
    }


    // 8. Get all price history.
    @GetMapping("/history")
    public List<PriceHistoryResponse> getAllPriceHistory() {

        return priceApprovalService.getAllPriceHistory();
    }


    // 9. Get price history for one product/service.
    @GetMapping("/history/product/{productServiceId}")
    public List<PriceHistoryResponse> getPriceHistoryByProduct(
            @PathVariable Long productServiceId) {

        return priceApprovalService.getPriceHistoryByProduct(
                productServiceId
        );
    }
}
