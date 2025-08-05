package com.rental.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonBackReference;

@Entity
@Table(name = "store_locations", 
uniqueConstraints = {
    @UniqueConstraint(columnNames = {"name", "address"}),
    @UniqueConstraint(columnNames = {"latitude", "longitude"})
})
public class StoreLocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String address;

//    @Column(nullable = false)
//    private Double latitude;
//
//    @Column(nullable = false)
//    private Double longitude;
    
   
    private Double latitude;

    private Double longitude;
    
    @Column(nullable = false)
    private int radius;

    @OneToMany(mappedBy = "store", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StoreZipCode> deliveryZipCodes = new ArrayList<>();

    @OneToMany(mappedBy = "store", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BusinessHour> businessHours = new ArrayList<>();
  
    @ManyToMany(mappedBy = "stores", fetch = FetchType.LAZY)
    private Set<Product> products = new HashSet<>();


	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public Double getLatitude() {
		return latitude;
	}

	public void setLatitude(Double latitude) {
		this.latitude = latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public void setLongitude(Double longitude) {
		this.longitude = longitude;
	}

	public int getRadius() {
		return radius;
	}

	public void setRadius(int radius) {
		this.radius = radius;
	}

	public List<StoreZipCode> getDeliveryZipCodes() {
		return deliveryZipCodes;
	}

	public void setDeliveryZipCodes(List<StoreZipCode> deliveryZipCodes) {
		this.deliveryZipCodes = deliveryZipCodes;
	}

	public List<BusinessHour> getBusinessHours() {
		return businessHours;
	}

	public void setBusinessHours(List<BusinessHour> businessHours) {
		this.businessHours = businessHours;
	}

	public Set<Product> getProducts() {
		return products;
	}

	public void setProducts(Set<Product> products) {
		this.products = products;
	}
}