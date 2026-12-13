package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductService;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.ProductServiceType;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.ProductsServices;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products-services")
public class ProductsController {

    @Autowired
    ProductsServices productsServices;
    @GetMapping

    public List<ProductService> getAllProduct(){
        return productsServices.getAllProduct();
    }


    //id

    @GetMapping("/{id}")

    public ProductService getAllProductId(@PathVariable("id") Long id){
        return productsServices.getAllProductId(id);

    }

    //outlet id

    @GetMapping("/outlet/{outletId}")

   public List<ProductService>getAllOutlet(@PathVariable("outletId") Long outletId){
        return productsServices.getAllOutlet(outletId);
    }


    //category

    @GetMapping("/category/{category}")

    public List<ProductService> getProductCategory(@PathVariable("category") String category){
        return productsServices.getProductCategory(category);
    }


    //Type

    @GetMapping("/type/{type}")
    public List<ProductService> getByType(
            @PathVariable ProductServiceType type) {

        return productsServices
                .getByType(type);
    }

    //CREATE outletID

    @PostMapping("/outlet/{outletId}")

    public String postByOutletId(@PathVariable ("outletId") Long outletId,
                                         @RequestBody ProductService productService){

        productsServices.postByOutletId(outletId,productService);
        return "Created";
    }

    //Update

    @PutMapping("/{id}")

    public String putByProduct(@PathVariable("id") Long id,
                               @RequestBody ProductService productService){

        productsServices.putByProduct(id,productService);

        return "Updated";
    }


    //DELETE

    @DeleteMapping("/{id}")

    public String deleteByProduct(@PathVariable("id") Long id){

        productsServices.deleteByProduct(id);
        return "Product/Service deleted successfully";
    }
}
