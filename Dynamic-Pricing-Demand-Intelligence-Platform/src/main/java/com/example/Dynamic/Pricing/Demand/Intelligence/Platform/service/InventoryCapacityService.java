package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.InventoryCapacityRequest;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.dto.InventoryCapacityResponse;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.InventoryCapacity;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.InventoryRecordStatus;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Outlet;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.exception.ResourceNotFoundException;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.InventoryCapacityRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.OutletRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.ProductsRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class InventoryCapacityService {

    @Autowired
    private InventoryCapacityRepository inventoryCapacityRepository;

    @Autowired
    private ProductsRepository productsRepository;

    @Autowired
    private OutletRepository outletRepository;


    // 1. Get all records
    @Transactional(readOnly = true)
    public List<InventoryCapacityResponse> getInventory() {

        return inventoryCapacityRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // 2. Get record by ID
    @Transactional(readOnly = true)
    public InventoryCapacityResponse getById(Long id) {

        InventoryCapacity inventory = findInventory(id);

        return mapToResponse(inventory);
    }


    // 3. Get records by outlet
    @Transactional(readOnly = true)
    public List<InventoryCapacityResponse> getByOutlet(Long outletId) {

        if (!outletRepository.existsById(outletId)) {
            throw new ResourceNotFoundException(
                    "Outlet not found with ID " + outletId);
        }

        return inventoryCapacityRepository.findByOutletId(outletId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // 4. Get records by product/service
    @Transactional(readOnly = true)
    public List<InventoryCapacityResponse> getByProduct(
            Long productServiceId) {

        if (!productsRepository.existsById(productServiceId)) {
            throw new ResourceNotFoundException(
                    "Product/service not found with ID " + productServiceId);
        }

        return inventoryCapacityRepository
                .findByProductServiceId(productServiceId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // 5. Create a record
    public InventoryCapacityResponse postByInventory(
            Long outletId,
            Long productServiceId,
            InventoryCapacityRequest request) {

        validateRequestExists(request);

        Outlet outlet = outletRepository.findById(outletId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Outlet not found with ID " + outletId));

        ProductService productService =
                productsRepository.findById(productServiceId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Product/service not found with ID "
                                                + productServiceId));

        // Ensure the product/service belongs to the selected outlet.
        if (productService.getOutlet() == null
                || !outletId.equals(productService.getOutlet().getId())) {

            throw new IllegalArgumentException(
                    "The selected product/service does not belong "
                            + "to the selected outlet");
        }

        // Prevent duplicate inventory records.
        if (inventoryCapacityRepository
                .findByOutletIdAndProductServiceId(
                        outletId, productServiceId)
                .isPresent()) {

            throw new IllegalArgumentException(
                    "An inventory/capacity record already exists "
                            + "for this outlet and product/service");
        }

        InventoryCapacity inventory = new InventoryCapacity();

        inventory.setOutlet(outlet);
        inventory.setProductService(productService);

        // Derive type from the linked product/service.
        inventory.setRecordType(productService.getType());

        copyRequestValues(inventory, request);

        validateInventory(inventory);

        InventoryCapacity saved =
                inventoryCapacityRepository.save(inventory);

        return mapToResponse(saved);
    }


    // 6. Update stock/capacity values
    public InventoryCapacityResponse updateInventory(
            Long id,
            InventoryCapacityRequest request) {

        validateRequestExists(request);

        InventoryCapacity existing = findInventory(id);

        // Keep the existing outlet, product/service and record type.
        // The client cannot change these through this endpoint.
        copyRequestValues(existing, request);

        validateInventory(existing);

        InventoryCapacity updated =
                inventoryCapacityRepository.save(existing);

        return mapToResponse(updated);
    }


    // 7. Delete a record
    public void deleteInventory(Long id) {

        InventoryCapacity inventory = findInventory(id);

        inventoryCapacityRepository.delete(inventory);
    }


    // Find inventory record or return 404.
    private InventoryCapacity findInventory(Long id) {

        return inventoryCapacityRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory capacity not found with ID " + id));
    }


    // Ensure request body exists.
    private void validateRequestExists(InventoryCapacityRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Inventory request cannot be empty");
        }
    }


    // Copy request fields to the entity.
    private void copyRequestValues(
            InventoryCapacity inventory,
            InventoryCapacityRequest request) {

        inventory.setTotalStock(request.getTotalStock());
        inventory.setReservedStock(request.getReservedStock());
        inventory.setReorderLevel(request.getReorderLevel());

        inventory.setTotalCapacity(request.getTotalCapacity());
        inventory.setReservedCapacity(request.getReservedCapacity());

        if (request.getStatus() != null) {
            inventory.setStatus(request.getStatus());
        } else if (inventory.getStatus() == null) {
            inventory.setStatus(InventoryRecordStatus.ACTIVE);
        }
    }


    // Validate stock or service capacity.
    private void validateInventory(InventoryCapacity inventory) {

        ProductServiceType type = inventory.getRecordType();

        if (type == null) {
            throw new IllegalArgumentException(
                    "Product/service type is required");
        }

        switch (type) {

            case PRODUCT:

                if (inventory.getTotalStock() == null
                        || inventory.getReservedStock() == null
                        || inventory.getReorderLevel() == null) {

                    throw new IllegalArgumentException(
                            "Total stock, reserved stock and reorder level "
                                    + "are required for products");
                }

                if (inventory.getTotalStock() < 0
                        || inventory.getReservedStock() < 0
                        || inventory.getReorderLevel() < 0) {

                    throw new IllegalArgumentException(
                            "Stock values and reorder level cannot be negative");
                }

                if (inventory.getReservedStock()
                        > inventory.getTotalStock()) {

                    throw new IllegalArgumentException(
                            "Reserved stock cannot exceed total stock");
                }

                // A product must not store service-capacity values.
                inventory.setTotalCapacity(null);
                inventory.setReservedCapacity(null);

                break;


            case SERVICE:

                if (inventory.getTotalCapacity() == null
                        || inventory.getReservedCapacity() == null) {

                    throw new IllegalArgumentException(
                            "Total capacity and reserved capacity "
                                    + "are required for services");
                }

                if (inventory.getTotalCapacity() < 0
                        || inventory.getReservedCapacity() < 0) {

                    throw new IllegalArgumentException(
                            "Capacity values cannot be negative");
                }

                if (inventory.getReservedCapacity()
                        > inventory.getTotalCapacity()) {

                    throw new IllegalArgumentException(
                            "Reserved capacity cannot exceed total capacity");
                }

                // A service must not store product-stock values.
                inventory.setTotalStock(null);
                inventory.setReservedStock(null);
                inventory.setReorderLevel(null);

                break;
        }
    }


    // Convert entity to response DTO.
    private InventoryCapacityResponse mapToResponse(
            InventoryCapacity inventory) {

        InventoryCapacityResponse response =
                new InventoryCapacityResponse();

        response.setId(inventory.getId());

        response.setOutletId(inventory.getOutlet().getId());
        response.setOutletName(inventory.getOutlet().getOutletName());
        response.setCity(inventory.getOutlet().getCity());

        response.setProductServiceId(
                inventory.getProductService().getId());
        response.setProductServiceName(
                inventory.getProductService().getName());

        response.setRecordType(inventory.getRecordType());

        response.setTotalStock(inventory.getTotalStock());
        response.setReservedStock(inventory.getReservedStock());
        response.setAvailableQuantity(inventory.getAvailableQuantity());
        response.setReorderLevel(inventory.getReorderLevel());

        response.setTotalCapacity(inventory.getTotalCapacity());
        response.setReservedCapacity(inventory.getReservedCapacity());
        response.setAvailableCapacity(inventory.getAvailableCapacity());

        response.setStatus(inventory.getStatus());
        response.setLastUpdated(inventory.getLastUpdated());

        return response;
    }
}