package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;


import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.exception.ResourceNotFoundException;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Business;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Outlet;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.BusinessRepository;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.OutletRepository;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OutletService {


    @Autowired
    OutletRepository outletRepository;

    @Autowired
    BusinessRepository businessRepository;

    public List<Outlet> getAllOutlet() {
        return outletRepository.findAll();
    }

    public Outlet getAllOutletDetails(Long id) {
        return outletRepository.findById(id).orElseThrow(()->
                new ResourceNotFoundException("Outlet not found with ID " +id));

    }



    public List<Outlet> getAllOutletBusiness(Long businessId) {


        return outletRepository.findByBusinessId(businessId);
    }


    public List<Outlet> getAllOutletCity(String city) {
        return outletRepository.findByCity(city);
    }




    public Outlet postAllOutlet(
            Long businessId,
            Outlet outlet) {


        Business business = businessRepository
                .findById(businessId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Business not found with ID: "
                                        + businessId
                        )
                );

        // Connect Outlet with Business
        outlet.setBusiness(business);

        // Save outlet
        return outletRepository.save(outlet);
    }

    public void putAllOutlet(
            Long id,
            Outlet outlet) {

        Outlet existingOutlet = outletRepository
                .findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Outlet not found with ID: " + id
                        )
                );


        existingOutlet.setOutletName(
                outlet.getOutletName()
        );

        existingOutlet.setCity(
                outlet.getCity()
        );

        existingOutlet.setState(
                outlet.getState()
        );

        existingOutlet.setCountry(
                outlet.getCountry()
        );

        existingOutlet.setAddress(
                outlet.getAddress()
        );

        existingOutlet.setLatitude(
                outlet.getLatitude()
        );

        existingOutlet.setLongitude(
                outlet.getLongitude()
        );

        existingOutlet.setCapacity(
                outlet.getCapacity()
        );

        existingOutlet.setStatus(
                outlet.getStatus()
        );


        outletRepository.save(existingOutlet);
    }



    public void deleteAllOutlet(Long id) {

        Outlet outlet = outletRepository
                .findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Outlet not found with ID: " + id
                        )
                );

        outletRepository.delete(outlet);
    }
}
