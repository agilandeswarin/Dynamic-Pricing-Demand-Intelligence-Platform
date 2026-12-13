package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;


import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(name = "businesses")
public class Business {



    @Id

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;



    @Column(nullable = false)
    private String businessName;

    @Column(nullable = false)
    private String industry;

    @Column(nullable = false)
    private String businessType;

    @Column(length = 500)
    private String description;

    private String contactEmail;

    private String contactPhone;

     @Enumerated(EnumType.STRING)
    @Column(nullable = false)

    private BusinessStatus status;

     private LocalDateTime createdAt;



     // one business -> many outlets

    @JsonManagedReference

    @OneToMany (
            mappedBy = "business",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )


    private List<Outlet> outlets=new ArrayList<>();


         public Business(){

         }


         //Before insert a new Business into DB ,run this method

    @PrePersist

    public void prePersist(){

             // Default values

             if(createdAt==null){
                 createdAt=LocalDateTime.now();
             }

             if(status==null){
                 status=BusinessStatus.ACTIVE;
             }
    }

    public void addOutlets(Outlet outlet){

             outlets.add(outlet);
             outlet.setBusiness(this);
    }

    public void removeOutlets(Outlet outlet){

             outlets.remove(outlet);
             outlet.setBusiness(null);
    }
}
