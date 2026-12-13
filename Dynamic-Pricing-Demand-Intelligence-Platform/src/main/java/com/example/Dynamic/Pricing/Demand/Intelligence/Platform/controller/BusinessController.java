package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Business;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.BusinessService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/businesses")
public class BusinessController {

   @Autowired

    BusinessService businessService;


   @GetMapping

    public List<Business> getAllBusiness(){
       return businessService.getAllBusiness();
   }


    @GetMapping("/{id}")

      public Business getallDetails(@PathVariable("id") Long id){
       return businessService.getallDetails(id);
    }


    @GetMapping("/industry/{industry}")

    public List<Business>getAllIndustry(@PathVariable("industry") String industry){
       return businessService.getAllIndustry(industry);
    }


    @PostMapping

    public String postAllDetails(@RequestBody Business business){
       businessService.postAllDetails(business);
       return "Created";
    }

    @PutMapping("/{id}")

    public String putAllDetails(@PathVariable("id") Long id,
                                @RequestBody Business business){
       businessService.putAllDetails(id,business);
       return "Updated ";
    }

    @DeleteMapping("/{id}")

    public String deleteAllDetails(@PathVariable("id") Long id){
       businessService.deleteAllDetails(id);
       return "Business deleted successfully ";
    }
}
