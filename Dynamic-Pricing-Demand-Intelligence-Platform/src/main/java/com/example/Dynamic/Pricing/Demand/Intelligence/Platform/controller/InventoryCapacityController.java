package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.InventoryCapacityRequest;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.InventoryCapacityResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.InventoryCapacityService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory-capacity")

public class InventoryCapacityController {

     @Autowired
    InventoryCapacityService inventoryCapacityService;


     @GetMapping

    public List<InventoryCapacityResponse> getInventory(){
         return inventoryCapacityService.getInventory();
     }


     @GetMapping("/{id}")

    public InventoryCapacityResponse getById(@PathVariable("id") Long id){
         return inventoryCapacityService.getById(id);
     }


     //outlet
     @GetMapping("/outlet/{outletId}")

    public List<InventoryCapacityResponse>getByOutlet(@PathVariable("outletId") Long outletId){
         return inventoryCapacityService.getByOutlet(outletId);
     }

     //product/service

    @GetMapping("/product-service/{productServiceId}")

    public List<InventoryCapacityResponse>getByProduct(@PathVariable("productServiceId") Long productServiceId){
         return inventoryCapacityService.getByProduct(productServiceId);
    }


    //outlet/product service

    @PostMapping("/outlet/{outletId}/product-service/{productServiceId}")
    public InventoryCapacityResponse postByInventory(
            @PathVariable Long outletId,
            @PathVariable Long productServiceId,
            @RequestBody InventoryCapacityRequest request) {

        return inventoryCapacityService.postByInventory(
                outletId, productServiceId, request);
    }


    //Update

    @PutMapping("/{id}")
    public InventoryCapacityResponse updateInventory(
            @PathVariable Long id,
            @RequestBody InventoryCapacityRequest request) {

        return inventoryCapacityService.updateInventory(id, request);
    }


    //  Delete inventory/capacity

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteInventory(
            @PathVariable Long id) {

        inventoryCapacityService.deleteInventory(id);

        return ResponseEntity.noContent().build();
    }
}
