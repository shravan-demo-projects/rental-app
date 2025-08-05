package com.rental.dto;

import com.rental.enums.DeliveryOption;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class FulfillmentRequest {
	
    @NotNull(message = "Rental date is required")
    private LocalDate rentalDate;

    @NotNull(message = "Return date is required")
    private LocalDate returnDate;

    @NotNull(message = "Delivery option is required")
    private DeliveryOption deliveryOption;

    private Long storeLocationId;

    private Long deliveryAddressId;
    
    private String deliveryTimeSlotLabel;
    
    
    private int quantity;


	public LocalDate getRentalDate() {
		return rentalDate;
	}


	public void setRentalDate(LocalDate rentalDate) {
		this.rentalDate = rentalDate;
	}


	public LocalDate getReturnDate() {
		return returnDate;
	}


	public void setReturnDate(LocalDate returnDate) {
		this.returnDate = returnDate;
	}


	public DeliveryOption getDeliveryOption() {
		return deliveryOption;
	}


	public void setDeliveryOption(DeliveryOption deliveryOption) {
		this.deliveryOption = deliveryOption;
	}


	public Long getStoreLocationId() {
		return storeLocationId;
	}


	public void setStoreLocationId(Long storeLocationId) {
		this.storeLocationId = storeLocationId;
	}


	public Long getDeliveryAddressId() {
		return deliveryAddressId;
	}


	public void setDeliveryAddressId(Long deliveryAddressId) {
		this.deliveryAddressId = deliveryAddressId;
	}


	public String getDeliveryTimeSlotLabel() {
		return deliveryTimeSlotLabel;
	}


	public void setDeliveryTimeSlotLabel(String deliveryTimeSlotLabel) {
		this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
	}


	public int getQuantity() {
		return quantity;
	}


	public void setQuantity(int quantity) {
		this.quantity = quantity;
	} 

}
