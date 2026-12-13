package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.exception.ResourceNotFoundException;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.*;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.OutletRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.ProductsRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.SalesBookingRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SalesBookingService {

         @Autowired
    SalesBookingRepository salesBookingRepository;

         @Autowired
    OutletRepository outletRepository;

         @Autowired
    ProductsRepository productsRepository;



    public List<SalesBooking> getAllSales() {
        return salesBookingRepository.findAll();
    }

    public SalesBooking getSalesId(Long id) {
        return salesBookingRepository.findById(id).orElseThrow(()->
                new ResourceNotFoundException("Sales/Booking not found with id "+id));
    }


    public List<SalesBooking> getSalesOutlet(Long outletId) {
       if(!outletRepository.existsById(outletId)){
           throw new ResourceNotFoundException("Outlet not found "+outletId);
       }
       return salesBookingRepository.findByOutletId(outletId);
    }


    public List<SalesBooking> getSalesProduct(Long productServiceId) {
        if (!productsRepository.existsById(productServiceId)){
            throw new ResourceNotFoundException("Product/Service not food "+productServiceId);
        }
        return salesBookingRepository.findByProductServiceId(productServiceId);
    }



    public List<SalesBooking> getSalesType(TransactionType type) {
         return salesBookingRepository.findByTransactionType(type);
    }


    public List<SalesBooking> getSalesStatus(TransactionStatus status) {
        return salesBookingRepository.findByStatus(status);
    }



    public List<SalesBooking> getSalesRange(LocalDateTime start, LocalDateTime end) {

        if(start==null || end==null ||start.isAfter(end)){
            throw new IllegalArgumentException("Valid start and end are required");
        }

        return salesBookingRepository.findByTransactionDateBetween(start,end);
    }


//create

    @Transactional
    public SalesBooking postSales(Long outletId, Long productServiceId, SalesBooking booking) {

        Outlet outlet=outletRepository.findById(outletId)
                .orElseThrow(()->new ResourceNotFoundException
                        ("Outlet not found "+outletId));


        ProductService productService=productsRepository.findById(productServiceId)
                .orElseThrow(()->new ResourceNotFoundException
                        ("Product/Service not found "+productServiceId));


        // Prevent a product/service from being sold
        // through a different outlet.

        if(!productService.getOutlet().getId().equals(outletId)){

            throw new IllegalArgumentException("This Product/Service does not belong to this outlet");


        }

        if(booking.getQuantity()==null|| booking.getQuantity()<=0){
             throw new IllegalArgumentException("Quantity must be greater than zero");
         }

      if ((productService.getCurrentPrice() == null ||productService.getCurrentPrice()<0)){
          throw new IllegalArgumentException("The Product/Service has no valid current price");
      }

      TransactionType expectedType
              =productService.getType()==ProductServiceType.PRODUCT
              ?TransactionType.SALE:TransactionType.BOOKING;

      if (booking.getTransactionType()!=expectedType){
          throw new IllegalArgumentException("Transaction type must be "+expectedType);
      }

      if (booking.getTransactionCode()==null||booking.getTransactionCode().isBlank()){
          throw new IllegalArgumentException("Transaction code is required");
      }

      if(booking.getTransactionDate()!=null&&
              booking.getTransactionDate().isAfter(LocalDateTime.now())){

          throw new IllegalArgumentException("Transaction date cannot be in future");

      }

        SalesBooking transaction = new SalesBooking();

      transaction.setTransactionCode(booking.getTransactionCode());

      transaction.setTransactionType(expectedType);

      transaction.setStatus(booking.getStatus()==null
              ?TransactionStatus.COMPLETED:booking.getStatus());

      transaction.setQuantity(booking.getQuantity());

      transaction.setUnitPrice(BigDecimal.valueOf(productService.getCurrentPrice()));

      transaction.setTransactionDate(booking.getTransactionDate()==null
              ?LocalDateTime.now():booking.getTransactionDate());

      transaction.setCustomerReference(booking.getCustomerReference());

      transaction.setOutlet(outlet);

      transaction.setProductService(productService);

      return salesBookingRepository.save(transaction);
    }


    //update

    @Transactional
    public SalesBooking putSales(Long id, SalesBooking booking) {

        SalesBooking existing = getSalesId(id);

        if (booking.getQuantity() == null
                || booking.getQuantity() <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
            );
        }

        if (booking.getStatus() == null) {
            throw new IllegalArgumentException(
                    "Transaction status is required"
            );
        }

        existing.setQuantity(booking.getQuantity());
        existing.setStatus(booking.getStatus());

        if (booking.getCustomerReference() != null) {
            existing.setCustomerReference(
                    booking.getCustomerReference()
            );
        }

        // Recalculate using the original transaction price.
        existing.setUnitPrice(existing.getUnitPrice());

        // The entity's prePersist runs only on insertion,
        // so total amount must be recalculated on updates.
        // We use the setter below.
        existing.recalculateTotalAmount();

        return salesBookingRepository.save(existing);
    }




   //delete

    @Transactional
    public void deleteSales(Long id) {
        SalesBooking booking=getSalesId(id);
        salesBookingRepository.delete(booking);
    }


}

