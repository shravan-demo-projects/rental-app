package com.rental.dto;
import jakarta.persistence.Column;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public class StoreLocationDTO {
	
    private Long id;

    @NotBlank(message = "Store name is required")
    private String name;

    @NotBlank(message = "Address is required")
    private String address;

//    @NotNull(message = "Latitude is required")
//    @Column(name = "latitude", precision = 10, scale = 7)
//    private Double latitude;
//
//    @NotNull(message = "Longitude is required")
//    @Column(name = "longitude", precision = 10, scale = 7)
//    private Double longitude;
    
    
    private Double latitude;

    private Double longitude;

    private int radius;
    
    private List<@Valid StoreZipCodeDTO> deliveryZipCodes;

    @NotNull(message = "Business Hours is required")
    private List<@Valid BusinessHourDTO> businessHours;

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

	public List<StoreZipCodeDTO> getDeliveryZipCodes() {
		return deliveryZipCodes;
	}

	public void setDeliveryZipCodes(List<StoreZipCodeDTO> deliveryZipCodes) {
		this.deliveryZipCodes = deliveryZipCodes;
	}

	public List<BusinessHourDTO> getBusinessHours() {
		return businessHours;
	}

	public void setBusinessHours(List<BusinessHourDTO> businessHours) {
		this.businessHours = businessHours;
	}

}
