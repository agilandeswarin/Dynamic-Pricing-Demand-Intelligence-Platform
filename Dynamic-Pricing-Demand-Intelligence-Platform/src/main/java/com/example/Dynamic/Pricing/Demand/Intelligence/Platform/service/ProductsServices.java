package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.exception.ResourceNotFoundException;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Outlet;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.OutletRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.ProductsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProductsServices {

    @Autowired
    ProductsRepository productsRepository;

    @Autowired
    OutletRepository outletRepository;

    public List<ProductService> getAllProduct() {
        return productsRepository.findAll();
    }

    public ProductService getAllProductId(Long id) {
        return productsRepository.findById(id).orElseThrow(()
                ->new ResourceNotFoundException("Product/Service not found with ID "+id));
    }




    public List<ProductService> getAllOutlet(Long outletId) {

        return productsRepository.findByOutletId(outletId);
    }

    public List<ProductService> getProductCategory(String category) {
        return productsRepository.findByCategory(category);
    }


    public List<ProductService> getByType(ProductServiceType type)
    {
        return productsRepository.findByType(type);
    }

    public void postByOutletId(Long outletId, ProductService productService) {

        Outlet outlet=outletRepository.findById(outletId)
                .orElseThrow(()->
                        new ResourceNotFoundException("Outlet not found with ID "+outletId));

           productService.setOutlet(outlet);

           if (productService.getCurrentPrice()==null){
               productService.setCurrentPrice(productService.getBasePrice());
           }

           productsRepository.save(productService);

    }

    public void putByProduct(Long id, ProductService productService) {

          ProductService existingProduct=getAllProductId(id);

          existingProduct.setName(productService.getName());

          existingProduct.setCategory(productService.getCategory());

          existingProduct.setDescription(productService.getDescription());

          existingProduct.setBasePrice(productService.getBasePrice());

          existingProduct.setCurrentPrice(productService.getCurrentPrice());

          existingProduct.setAvailableQuantity(productService.getAvailableQuantity());

          existingProduct.setCapacity(productService.getCapacity());

          existingProduct.setStatus(productService.getStatus());

          productsRepository.save(existingProduct);

    }




    public void deleteByProduct(Long id) {

       ProductService productService=productsRepository.findById(id)
               .orElseThrow(()
                       ->new ResourceNotFoundException("Product/Service not found with ID " +id));

       productsRepository.delete(productService);

    }
}
