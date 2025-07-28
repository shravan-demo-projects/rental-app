package com.rental.entity;
import java.util.HashSet;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonBackReference;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "product_specifications")
public class ProductSpecification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String weightCapacity;
    private String color;
    private String frameMaterial;
    private String upholsteryMaterial;
    private String armType;
    private String seatDimensions;
    private String seatHeight;
    private String backDimensions;
    private String foldedDimensions;
    private String rearWheelSize;
    private String frontWheelSize;
    private String lockType;
    private Boolean footrestAdjustable;
    private Boolean seatBeltIncluded;
    private String storagePouchSize;
    private String warranty;
    private String countryOfOrigin;

//    @OneToOne(mappedBy = "specification", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
//    @JsonBackReference
//    private Product product;
    
    @OneToMany(mappedBy = "specification", cascade = CascadeType.ALL)
    private Set<Product> products = new HashSet<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getWeightCapacity() {
		return weightCapacity;
	}

	public void setWeightCapacity(String weightCapacity) {
		this.weightCapacity = weightCapacity;
	}

	public String getColor() {
		return color;
	}

	public void setColor(String color) {
		this.color = color;
	}

	public String getFrameMaterial() {
		return frameMaterial;
	}

	public void setFrameMaterial(String frameMaterial) {
		this.frameMaterial = frameMaterial;
	}

	public String getUpholsteryMaterial() {
		return upholsteryMaterial;
	}

	public void setUpholsteryMaterial(String upholsteryMaterial) {
		this.upholsteryMaterial = upholsteryMaterial;
	}

	public String getArmType() {
		return armType;
	}

	public void setArmType(String armType) {
		this.armType = armType;
	}

	public String getSeatDimensions() {
		return seatDimensions;
	}

	public void setSeatDimensions(String seatDimensions) {
		this.seatDimensions = seatDimensions;
	}

	public String getSeatHeight() {
		return seatHeight;
	}

	public void setSeatHeight(String seatHeight) {
		this.seatHeight = seatHeight;
	}

	public String getBackDimensions() {
		return backDimensions;
	}

	public void setBackDimensions(String backDimensions) {
		this.backDimensions = backDimensions;
	}

	public String getFoldedDimensions() {
		return foldedDimensions;
	}

	public void setFoldedDimensions(String foldedDimensions) {
		this.foldedDimensions = foldedDimensions;
	}

	public String getRearWheelSize() {
		return rearWheelSize;
	}

	public void setRearWheelSize(String rearWheelSize) {
		this.rearWheelSize = rearWheelSize;
	}

	public String getFrontWheelSize() {
		return frontWheelSize;
	}

	public void setFrontWheelSize(String frontWheelSize) {
		this.frontWheelSize = frontWheelSize;
	}

	public String getLockType() {
		return lockType;
	}

	public void setLockType(String lockType) {
		this.lockType = lockType;
	}

	public Boolean getFootrestAdjustable() {
		return footrestAdjustable;
	}

	public void setFootrestAdjustable(Boolean footrestAdjustable) {
		this.footrestAdjustable = footrestAdjustable;
	}

	public Boolean getSeatBeltIncluded() {
		return seatBeltIncluded;
	}

	public void setSeatBeltIncluded(Boolean seatBeltIncluded) {
		this.seatBeltIncluded = seatBeltIncluded;
	}

	public String getStoragePouchSize() {
		return storagePouchSize;
	}

	public void setStoragePouchSize(String storagePouchSize) {
		this.storagePouchSize = storagePouchSize;
	}

	public String getWarranty() {
		return warranty;
	}

	public void setWarranty(String warranty) {
		this.warranty = warranty;
	}

	public String getCountryOfOrigin() {
		return countryOfOrigin;
	}

	public void setCountryOfOrigin(String countryOfOrigin) {
		this.countryOfOrigin = countryOfOrigin;
	}

	public Set<Product> getProducts() {
		return products;
	}

	public void setProducts(Set<Product> products) {
		this.products = products;
	}

    
}