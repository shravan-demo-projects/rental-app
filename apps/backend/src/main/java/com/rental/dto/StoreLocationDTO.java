package com.rental.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public class StoreLocationDTO {
	
    private Long id;

    @NotBlank(message = "Store name is required")
    private String name;

    @NotBlank(message = "Address is required")
    private String address;    
    
    private Double latitude;

    private Double longitude;

    private int radius;
    
    private List<@Valid StoreZipCodeDTO> deliveryZipCodes;

    @NotNull(message = "Business Hours is required")
    private List<@Valid BusinessHourDTO> businessHours;
    
    
    

	public StoreLocationDTO() {
		super();
	}

	public StoreLocationDTO(@NotBlank(message = "Address is required") String address) {
		super();
		this.address = address;
	}

	public StoreLocationDTO(@NotBlank(message = "Store name is required") String name,
			@NotBlank(message = "Address is required") String address) {
		super();
		this.name = name;
		this.address = address;
	}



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
