package com.example.Dynamic.Pricing.Demand.Intelligence.Platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "users",uniqueConstraints = @UniqueConstraint
        (name = "uk_users_email",columnNames = "email"))

public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)

    private Long id;

    @Column(nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, length = 150, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role = Role.ANALYST;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(nullable = false,updatable = false)
    private LocalDateTime createdAt;

    @PrePersist

    public void onCreate(){
        createdAt=LocalDateTime.now();

        if (role==null){
            role=Role.ANALYST;
        }
    }

}
