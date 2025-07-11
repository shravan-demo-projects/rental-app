package com.rental.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
public class CostManagement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Category must not be blank")
    @Column(nullable = false, unique = true)
    private String category;

    @Min(value = 0, message = "Security deposit must be non-negative")
    @Column(nullable = false)
    private int securityDeposit;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public int getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(int securityDeposit) { this.securityDeposit = securityDeposit; }
}
