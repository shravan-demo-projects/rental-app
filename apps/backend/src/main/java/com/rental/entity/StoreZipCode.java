package com.rental.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "store_zip_codes", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"store_id", "zip_code"})
})
public class StoreZipCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private StoreLocation store;

    @Column(name = "zip_code", nullable = false, length = 5)
    private String zipCode;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public StoreLocation getStore() {
		return store;
	}

	public void setStore(StoreLocation store) {
		this.store = store;
	}

	public String getZipCode() {
		return zipCode;
	}

	public void setZipCode(String zipCode) {
		this.zipCode = zipCode;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}
    
}