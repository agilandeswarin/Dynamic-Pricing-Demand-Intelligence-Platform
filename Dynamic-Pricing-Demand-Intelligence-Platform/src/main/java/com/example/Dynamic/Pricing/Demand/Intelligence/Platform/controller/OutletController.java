package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Outlet;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.OutletService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/outlets")
public class OutletController {


    @Autowired
    OutletService outletService;

    //All
    @GetMapping()

    public List<Outlet>getAllOutlet(){
        return outletService.getAllOutlet();
    }

    //id
    @GetMapping("/{id}")

    public Outlet getAllOutletDetails(@PathVariable("id") Long id){
        return outletService.getAllOutletDetails(id);
    }


    //get by business id
     @GetMapping("/business/{business_id}")

     public List<Outlet>getAllOutletBusiness(@PathVariable("business_id") Long business_id){
        return outletService.getAllOutletBusiness(business_id);
     }

     //get by city
     @GetMapping("/city/{city}")

    public List<Outlet>getAllOutletCity(@PathVariable("city") String city){
        return outletService.getAllOutletCity(city);
     }

    //create the outlet

    @PostMapping("/business/{business_id}")

    public Outlet postAllOutlet(@PathVariable("business_id") Long business_id,
                                @RequestBody Outlet outlet){
        return outletService.postAllOutlet(business_id,outlet);
    }


    // update
      @PutMapping("/{id}")

    public String putAllOutlet(@PathVariable("id")Long id, @RequestBody Outlet outlet ){
        outletService.putAllOutlet(id,outlet);
        return "Updated";
      }

      //delete

    @DeleteMapping("/{id}")

    public String deleteAllOutlet(@PathVariable("id") Long id){
        outletService.deleteAllOutlet(id);
        return "Outlet deleted successfully";
    }

}
