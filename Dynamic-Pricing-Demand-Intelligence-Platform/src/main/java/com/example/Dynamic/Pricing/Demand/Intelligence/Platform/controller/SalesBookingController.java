package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.controller;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.SalesBooking;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.TransactionStatus;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.TransactionType;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service.SalesBookingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/sales-bookings")
public class SalesBookingController {

      @Autowired
    SalesBookingService salesBookingService;

      @GetMapping

    public List<SalesBooking> getAllSales(){
          return salesBookingService.getAllSales();
      }

      //Id
      @GetMapping("/{id}")

    public SalesBooking getSalesId(@PathVariable("id") Long id){
          return salesBookingService.getSalesId(id);
      }

      //outlet

    @GetMapping("/outlet/{outletId}")

    public List<SalesBooking>getSalesOutlet(@PathVariable("outletId") Long outletId){
          return salesBookingService.getSalesOutlet(outletId);
    }

    //product

    @GetMapping("/product-service/{productServiceId}")

    public List<SalesBooking>getSalesProduct(@PathVariable("productServiceId") Long productServiceId){
          return salesBookingService.getSalesProduct(productServiceId);
    }

    //Type

    @GetMapping("/type/{type}")

    public List<SalesBooking> getSalesType(@PathVariable ("type")TransactionType type){
          return salesBookingService.getSalesType(type);

    }


    //status

    @GetMapping("/status/{status}")

    public List<SalesBooking>getSaleStatus(@PathVariable("status") TransactionStatus status){
          return salesBookingService.getSalesStatus(status);
    }

    //date/time range

    @GetMapping("/date-range")

    public List<SalesBooking>getSalesRange(@RequestParam
                                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                           LocalDateTime start,

                                          @RequestParam
                                            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                                           LocalDateTime end){
          return salesBookingService.getSalesRange(start,end);
    }



    //create

    @PostMapping("/outlet/{outletId}/product-service/{productServiceId}")

    public SalesBooking postSales(@PathVariable("outletId") Long outletId,
                                  @PathVariable("productServiceId") Long productServiceId,
                                  @RequestBody SalesBooking booking){
          return salesBookingService.postSales(outletId,productServiceId,booking);
    }


    @PutMapping("/{id}")

    public SalesBooking putSales(@PathVariable("id") Long id ,
                                 @RequestBody SalesBooking booking){
          return salesBookingService.putSales(id,booking);
    }


    @DeleteMapping("/{id}")

    public String deleteSales(@PathVariable("id") Long id){
         salesBookingService.deleteSales(id);
         return "Transaction deleted successfully";
    }
  }


