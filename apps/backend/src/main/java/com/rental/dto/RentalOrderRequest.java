package com.rental.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class RentalOrderRequest {
    @NotNull(message = "User ID is required")
    private Long userId;

    @NotEmpty(message = "At least one item is required")
    private List<ItemRequest> items;

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public List<ItemRequest> getItems() { return items; }
    public void setItems(List<ItemRequest> items) { this.items = items; }
}



//package com.rental.dto;
//
//import com.rental.enums.DeliveryOption;
//
//import jakarta.validation.constraints.NotNull;
//import java.time.LocalDate;
//
//public class RentalOrderRequest {
//    @NotNull(message = "User ID is required for rental initiation.")
//    private Long userId;
//
//    @NotNull(message = "Rental date is required.")
//    private LocalDate rentalDate;
//
//    @NotNull(message = "Return date is required.")
//    private LocalDate returnDate;
//    
//    private String deliveryTimeSlotLabel;
//
//    @NotNull(message = "Delivery option is required.")
//    private DeliveryOption deliveryOption;
//
//    private Long deliveryAddressId;
//    private Long storeLocationId;
//	public Long getUserId() {
//		return userId;
//	}
//	public void setUserId(Long userId) {
//		this.userId = userId;
//	}
//	public LocalDate getRentalDate() {
//		return rentalDate;
//	}
//	public void setRentalDate(LocalDate rentalDate) {
//		this.rentalDate = rentalDate;
//	}
//	public LocalDate getReturnDate() {
//		return returnDate;
//	}
//	public void setReturnDate(LocalDate returnDate) {
//		this.returnDate = returnDate;
//	}
//	public String getDeliveryTimeSlotLabel() {
//		return deliveryTimeSlotLabel;
//	}
//	public void setDeliveryTimeSlotLabel(String deliveryTimeSlotLabel) {
//		this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
//	}
//	public DeliveryOption getDeliveryOption() {
//		return deliveryOption;
//	}
//	public void setDeliveryOption(DeliveryOption deliveryOption) {
//		this.deliveryOption = deliveryOption;
//	}
//	public Long getDeliveryAddressId() {
//		return deliveryAddressId;
//	}
//	public void setDeliveryAddressId(Long deliveryAddressId) {
//		this.deliveryAddressId = deliveryAddressId;
//	}
//	public Long getStoreLocationId() {
//		return storeLocationId;
//	}
//	public void setStoreLocationId(Long storeLocationId) {
//		this.storeLocationId = storeLocationId;
//	}
//	
//}