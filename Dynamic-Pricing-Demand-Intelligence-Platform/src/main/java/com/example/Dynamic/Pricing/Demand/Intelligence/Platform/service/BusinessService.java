package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.service;

import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.exception.ResourceNotFoundException;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity.Business;
import com.example.Dynamic.Pricing.Demand.Intelligence.Platform.repository.BusinessRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BusinessService {

    @Autowired
    BusinessRepository businessRepository;


    public List<Business> getAllBusiness() {
        return businessRepository.findAll();
    }

    public Business getallDetails(Long id) {
        return businessRepository.findById(id).orElseThrow(()
                ->new ResourceNotFoundException("Business not found"));
    }


    public List<Business> getAllIndustry(String industry) {
        return businessRepository.findByIndustry(industry);
    }

    public void postAllDetails(Business business) {
        businessRepository.save(business);
    }


    public void putAllDetails(Long id, Business business) {
        Business exitingBusiness=businessRepository.findById(id).orElseThrow(()
                ->new ResourceNotFoundException("Business not Found with ID " +id));

        exitingBusiness.setBusinessName(
                business.getBusinessName()
        );

        exitingBusiness.setIndustry(
                business.getIndustry()

        );

         exitingBusiness.setBusinessType(
                 business.getBusinessType()
         );

         exitingBusiness.setDescription(
                 business.getDescription()
         );

         exitingBusiness.setContactEmail(
                 business.getContactEmail()
         );

         exitingBusiness.setContactPhone(
                 business.getContactPhone()
         );

         exitingBusiness.setStatus(
                 business.getStatus()
         );

         businessRepository.save(exitingBusiness);
    }

    public void deleteAllDetails(Long id) {
       Business business=businessRepository
               .findById(id)
               .orElseThrow(()->
                       new ResourceNotFoundException("Business not found with ID "+id));

       businessRepository.delete(business);
    }
}
