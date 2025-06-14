package com.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductSpecificationDto {
	
	private Long specificationsId;

    @NotBlank(message = "Weight capacity is required")
    @Size(max = 50, message = "Weight capacity must not exceed 50 characters")
    private String weightCapacity;

    @NotBlank(message = "Color is required")
    @Size(max = 30, message = "Color must not exceed 30 characters")
    private String color;

    @NotBlank(message = "Frame material is required")
    @Size(max = 50, message = "Frame material must not exceed 50 characters")
    private String frameMaterial;

    @NotBlank(message = "Upholstery material is required")
    @Size(max = 50, message = "Upholstery material must not exceed 50 characters")
    private String upholsteryMaterial;

    @NotBlank(message = "Arm type is required")
    @Size(max = 50, message = "Arm type must not exceed 50 characters")
    private String armType;

    @NotBlank(message = "Seat dimensions are required")
    @Size(max = 50, message = "Seat dimensions must not exceed 50 characters")
    private String seatDimensions;

    @NotBlank(message = "Seat height is required")
    @Size(max = 20, message = "Seat height must not exceed 20 characters")
    private String seatHeight;

    @NotBlank(message = "Back dimensions are required")
    @Size(max = 50, message = "Back dimensions must not exceed 50 characters")
    private String backDimensions;

    @NotBlank(message = "Folded dimensions are required")
    @Size(max = 50, message = "Folded dimensions must not exceed 50 characters")
    private String foldedDimensions;

    @NotBlank(message = "Rear wheel size is required")
    @Size(max = 20, message = "Rear wheel size must not exceed 20 characters")
    private String rearWheelSize;

    @NotBlank(message = "Front wheel size is required")
    @Size(max = 20, message = "Front wheel size must not exceed 20 characters")
    private String frontWheelSize;

    @NotBlank(message = "Lock type is required")
    @Size(max = 30, message = "Lock type must not exceed 30 characters")
    private String lockType;

    @NotNull(message = "Footrest adjustable flag is required")
    private Boolean footrestAdjustable;

    @NotNull(message = "Seat belt included flag is required")
    private Boolean seatBeltIncluded;

    @NotBlank(message = "Storage pouch size is required")
    @Size(max = 50, message = "Storage pouch size must not exceed 50 characters")
    private String storagePouchSize;

    @NotBlank(message = "Warranty information is required")
    @Size(max = 100, message = "Warranty information must not exceed 100 characters")
    private String warranty;

    @NotBlank(message = "Country of origin is required")
    @Size(max = 50, message = "Country of origin must not exceed 50 characters")
    private String countryOfOrigin;

	public Long getSpecificationsId() {
		return specificationsId;
	}

	public void setSpecificationsId(Long specificationsId) {
		this.specificationsId = specificationsId;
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
    
}