package com.rental.dto;

import com.rental.enums.RentalStatus;

import jakarta.persistence.Column;
import jakarta.persistence.PrePersist;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RentalOrderDTO {

    private Long id;
    private Long userId;

    private BigDecimal totalCost;
    private RentalStatus deliveryStatus;       
    private BigDecimal amountPaidAtCheckout;
    
    private Instant createdAt;

    private List<OrderItemDTO> orderItems = new ArrayList<>();

    public RentalOrderDTO() {}
    
    public static class OrderItemDTO {

		private Long id;
        private Long productId;
        private String productName;
        private String productCategory;
        private DeliveryAddressDTO productDeliveryAddress;
        private StoreLocationDTO storeLocation;
        private Integer quantity;
        private BigDecimal rentalPrice;
        private BigDecimal securityDeposit;
        private LocalDate rentalDate;
        private LocalDate returnDate;
        private LocalDate actualReturnDate;
        private BigDecimal lateFee;
        private String deliveryOption;
        private String itemStatus;
        private String deliveryTimeSlotLabel;
        private String dispatchBarcode;
        private Instant dispatchScannedAt;
        private String pickupBarcode;
        private Instant pickupScannedAt;
        private Instant pickupBarcodeExpiresAt;
        private String returnBarcode;
        private Instant returnScannedAt;
        private Instant returnBarcodeExpiresAt;
        private String deliveryProofPhotoUrl;
        private String deliveryProofSignatureUrl;
        private Instant deliveredAt;
        private String pickedUpByName;
        private String pickedUpByEmail;
        private Instant reminder3dSentAt;
        private Instant reminder1dSentAt;
        private String returnPickupSlotLabel;
        private Instant returnPickupAssignedAt;

        public OrderItemDTO() {}

		public OrderItemDTO(Long id, Long productId, String productName, String productCategory,
				DeliveryAddressDTO productDeliveryAddress, StoreLocationDTO storeLocation, Integer quantity,
				BigDecimal rentalPrice, BigDecimal securityDeposit, LocalDate rentalDate, LocalDate returnDate,
				LocalDate actualReturnDate, BigDecimal lateFee, String deliveryOption, String itemStatus,
				String deliveryTimeSlotLabel, String dispatchBarcode, Instant dispatchScannedAt, String pickupBarcode,
				Instant pickupScannedAt, Instant pickupBarcodeExpiresAt, String returnBarcode, Instant returnScannedAt,
				Instant returnBarcodeExpiresAt, String deliveryProofPhotoUrl, String deliveryProofSignatureUrl,
				Instant deliveredAt, String pickedUpByName, String pickedUpByEmail, Instant reminder3dSentAt,
				Instant reminder1dSentAt, String returnPickupSlotLabel, Instant returnPickupAssignedAt) {
			super();
			this.id = id;
			this.productId = productId;
			this.productName = productName;
			this.productCategory = productCategory;
			this.productDeliveryAddress = productDeliveryAddress;
			this.storeLocation = storeLocation;
			this.quantity = quantity;
			this.rentalPrice = rentalPrice;
			this.securityDeposit = securityDeposit;
			this.rentalDate = rentalDate;
			this.returnDate = returnDate;
			this.actualReturnDate = actualReturnDate;
			this.lateFee = lateFee;
			this.deliveryOption = deliveryOption;
			this.itemStatus = itemStatus;
			this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
			this.dispatchBarcode = dispatchBarcode;
			this.dispatchScannedAt = dispatchScannedAt;
			this.pickupBarcode = pickupBarcode;
			this.pickupScannedAt = pickupScannedAt;
			this.pickupBarcodeExpiresAt = pickupBarcodeExpiresAt;
			this.returnBarcode = returnBarcode;
			this.returnScannedAt = returnScannedAt;
			this.returnBarcodeExpiresAt = returnBarcodeExpiresAt;
			this.deliveryProofPhotoUrl = deliveryProofPhotoUrl;
			this.deliveryProofSignatureUrl = deliveryProofSignatureUrl;
			this.deliveredAt = deliveredAt;
			this.pickedUpByName = pickedUpByName;
			this.pickedUpByEmail = pickedUpByEmail;
			this.reminder3dSentAt = reminder3dSentAt;
			this.reminder1dSentAt = reminder1dSentAt;
			this.returnPickupSlotLabel = returnPickupSlotLabel;
			this.returnPickupAssignedAt = returnPickupAssignedAt;
		}

		public Long getId() {
			return id;
		}

		public void setId(Long id) {
			this.id = id;
		}

		public Long getProductId() {
			return productId;
		}

		public void setProductId(Long productId) {
			this.productId = productId;
		}

		public String getProductName() {
			return productName;
		}

		public void setProductName(String productName) {
			this.productName = productName;
		}

		public String getProductCategory() {
			return productCategory;
		}

		public void setProductCategory(String productCategory) {
			this.productCategory = productCategory;
		}

		public DeliveryAddressDTO getProductDeliveryAddress() {
			return productDeliveryAddress;
		}

		public void setProductDeliveryAddress(DeliveryAddressDTO productDeliveryAddress) {
			this.productDeliveryAddress = productDeliveryAddress;
		}

		public StoreLocationDTO getStoreLocation() {
			return storeLocation;
		}

		public void setStoreLocation(StoreLocationDTO storeLocation) {
			this.storeLocation = storeLocation;
		}

		public Integer getQuantity() {
			return quantity;
		}

		public void setQuantity(Integer quantity) {
			this.quantity = quantity;
		}

		public BigDecimal getRentalPrice() {
			return rentalPrice;
		}

		public void setRentalPrice(BigDecimal rentalPrice) {
			this.rentalPrice = rentalPrice;
		}

		public BigDecimal getSecurityDeposit() {
			return securityDeposit;
		}

		public void setSecurityDeposit(BigDecimal securityDeposit) {
			this.securityDeposit = securityDeposit;
		}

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

		public LocalDate getActualReturnDate() {
			return actualReturnDate;
		}

		public void setActualReturnDate(LocalDate actualReturnDate) {
			this.actualReturnDate = actualReturnDate;
		}

		public BigDecimal getLateFee() {
			return lateFee;
		}

		public void setLateFee(BigDecimal lateFee) {
			this.lateFee = lateFee;
		}

		public String getDeliveryOption() {
			return deliveryOption;
		}

		public void setDeliveryOption(String deliveryOption) {
			this.deliveryOption = deliveryOption;
		}

		public String getItemStatus() {
			return itemStatus;
		}

		public void setItemStatus(String itemStatus) {
			this.itemStatus = itemStatus;
		}

		public String getDeliveryTimeSlotLabel() {
			return deliveryTimeSlotLabel;
		}

		public void setDeliveryTimeSlotLabel(String deliveryTimeSlotLabel) {
			this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
		}

		public String getDispatchBarcode() {
			return dispatchBarcode;
		}

		public void setDispatchBarcode(String dispatchBarcode) {
			this.dispatchBarcode = dispatchBarcode;
		}

		public Instant getDispatchScannedAt() {
			return dispatchScannedAt;
		}

		public void setDispatchScannedAt(Instant dispatchScannedAt) {
			this.dispatchScannedAt = dispatchScannedAt;
		}

		public String getPickupBarcode() {
			return pickupBarcode;
		}

		public void setPickupBarcode(String pickupBarcode) {
			this.pickupBarcode = pickupBarcode;
		}

		public Instant getPickupScannedAt() {
			return pickupScannedAt;
		}

		public void setPickupScannedAt(Instant pickupScannedAt) {
			this.pickupScannedAt = pickupScannedAt;
		}

		public Instant getPickupBarcodeExpiresAt() {
			return pickupBarcodeExpiresAt;
		}

		public void setPickupBarcodeExpiresAt(Instant pickupBarcodeExpiresAt) {
			this.pickupBarcodeExpiresAt = pickupBarcodeExpiresAt;
		}

		public String getReturnBarcode() {
			return returnBarcode;
		}

		public void setReturnBarcode(String returnBarcode) {
			this.returnBarcode = returnBarcode;
		}

		public Instant getReturnScannedAt() {
			return returnScannedAt;
		}

		public void setReturnScannedAt(Instant returnScannedAt) {
			this.returnScannedAt = returnScannedAt;
		}

		public Instant getReturnBarcodeExpiresAt() {
			return returnBarcodeExpiresAt;
		}

		public void setReturnBarcodeExpiresAt(Instant returnBarcodeExpiresAt) {
			this.returnBarcodeExpiresAt = returnBarcodeExpiresAt;
		}

		public String getDeliveryProofPhotoUrl() {
			return deliveryProofPhotoUrl;
		}

		public void setDeliveryProofPhotoUrl(String deliveryProofPhotoUrl) {
			this.deliveryProofPhotoUrl = deliveryProofPhotoUrl;
		}

		public String getDeliveryProofSignatureUrl() {
			return deliveryProofSignatureUrl;
		}

		public void setDeliveryProofSignatureUrl(String deliveryProofSignatureUrl) {
			this.deliveryProofSignatureUrl = deliveryProofSignatureUrl;
		}

		public Instant getDeliveredAt() {
			return deliveredAt;
		}

		public void setDeliveredAt(Instant deliveredAt) {
			this.deliveredAt = deliveredAt;
		}

		public String getPickedUpByName() {
			return pickedUpByName;
		}

		public void setPickedUpByName(String pickedUpByName) {
			this.pickedUpByName = pickedUpByName;
		}

		public String getPickedUpByEmail() {
			return pickedUpByEmail;
		}

		public void setPickedUpByEmail(String pickedUpByEmail) {
			this.pickedUpByEmail = pickedUpByEmail;
		}

		public Instant getReminder3dSentAt() {
			return reminder3dSentAt;
		}

		public void setReminder3dSentAt(Instant reminder3dSentAt) {
			this.reminder3dSentAt = reminder3dSentAt;
		}

		public Instant getReminder1dSentAt() {
			return reminder1dSentAt;
		}

		public void setReminder1dSentAt(Instant reminder1dSentAt) {
			this.reminder1dSentAt = reminder1dSentAt;
		}

		public String getReturnPickupSlotLabel() {
			return returnPickupSlotLabel;
		}

		public void setReturnPickupSlotLabel(String returnPickupSlotLabel) {
			this.returnPickupSlotLabel = returnPickupSlotLabel;
		}

		public Instant getReturnPickupAssignedAt() {
			return returnPickupAssignedAt;
		}

		public void setReturnPickupAssignedAt(Instant returnPickupAssignedAt) {
			this.returnPickupAssignedAt = returnPickupAssignedAt;
		}
        
        

//        public OrderItemDTO(
//                Long id,
//                Long productId,
//                String productName,
//                String productCategory,
//                DeliveryAddressDTO productDeliveryAddress,
//                StoreLocationDTO storeLocation,
//                Integer quantity,
//                BigDecimal rentalPrice,
//                BigDecimal securityDeposit,
//                LocalDate rentalDate,
//                LocalDate returnDate,
//                LocalDate actualReturnDate,
//                BigDecimal lateFee,
//                String deliveryOption,
//                String itemStatus,
//                String deliveryTimeSlotLabel,
//                String dispatchBarcode,
//                Instant dispatchScannedAt,
//                String pickupBarcode,
//                Instant pickupScannedAt,
//                Instant pickupBarcodeExpiresAt,
//                String returnBarcode,
//                Instant returnScannedAt,
//                Instant returnBarcodeExpiresAt,
//                String deliveryProofPhotoUrl,
//                String deliveryProofSignatureUrl,
//                Instant deliveredAt,
//                String pickedUpByName,
//                String pickedUpByEmail,
//                Instant reminder3dSentAt,
//                Instant reminder1dSentAt,
//                String returnPickupSlotLabel,
//                Instant returnPickupAssignedAt
//        ) {
//            this.id = id;
//            this.productId = productId;
//            this.productName = productName;
//            this.productCategory = productCategory;
//            this.quantity = quantity;
//            this.rentalPrice = rentalPrice;
//            this.securityDeposit = securityDeposit;
//            this.rentalDate = rentalDate;
//            this.returnDate = returnDate;
//            this.actualReturnDate = actualReturnDate;
//            this.lateFee = lateFee;
//            this.deliveryOption = deliveryOption;
//            this.itemStatus = itemStatus;
//            this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
//            this.dispatchBarcode = dispatchBarcode;
//            this.dispatchScannedAt = dispatchScannedAt;
//            this.pickupBarcode = pickupBarcode;
//            this.pickupScannedAt = pickupScannedAt;
//            this.pickupBarcodeExpiresAt = pickupBarcodeExpiresAt;
//            this.returnBarcode = returnBarcode;
//            this.returnScannedAt = returnScannedAt;
//            this.returnBarcodeExpiresAt = returnBarcodeExpiresAt;
//            this.deliveryProofPhotoUrl = deliveryProofPhotoUrl;
//            this.deliveryProofSignatureUrl = deliveryProofSignatureUrl;
//            this.deliveredAt = deliveredAt;
//            this.pickedUpByName = pickedUpByName;
//            this.pickedUpByEmail = pickedUpByEmail;
//            this.reminder3dSentAt = reminder3dSentAt;
//            this.reminder1dSentAt = reminder1dSentAt;
//            this.returnPickupSlotLabel = returnPickupSlotLabel;
//            this.returnPickupAssignedAt = returnPickupAssignedAt;
//        }
//
//		public Long getId() {
//			return id;
//		}
//
//		public void setId(Long id) {
//			this.id = id;
//		}
//
//		public Long getProductId() {
//			return productId;
//		}
//
//		public void setProductId(Long productId) {
//			this.productId = productId;
//		}
//
//		public String getProductName() {
//			return productName;
//		}
//
//		public void setProductName(String productName) {
//			this.productName = productName;
//		}
//
//		public String getProductCategory() {
//			return productCategory;
//		}
//
//		public void setProductCategory(String productCategory) {
//			this.productCategory = productCategory;
//		}
//
//		public Integer getQuantity() {
//			return quantity;
//		}
//
//		public void setQuantity(Integer quantity) {
//			this.quantity = quantity;
//		}
//
//		public BigDecimal getRentalPrice() {
//			return rentalPrice;
//		}
//
//		public void setRentalPrice(BigDecimal rentalPrice) {
//			this.rentalPrice = rentalPrice;
//		}
//
//		public BigDecimal getSecurityDeposit() {
//			return securityDeposit;
//		}
//
//		public void setSecurityDeposit(BigDecimal securityDeposit) {
//			this.securityDeposit = securityDeposit;
//		}
//
//		public LocalDate getRentalDate() {
//			return rentalDate;
//		}
//
//		public void setRentalDate(LocalDate rentalDate) {
//			this.rentalDate = rentalDate;
//		}
//
//		public LocalDate getReturnDate() {
//			return returnDate;
//		}
//
//		public void setReturnDate(LocalDate returnDate) {
//			this.returnDate = returnDate;
//		}
//
//		public LocalDate getActualReturnDate() {
//			return actualReturnDate;
//		}
//
//		public void setActualReturnDate(LocalDate actualReturnDate) {
//			this.actualReturnDate = actualReturnDate;
//		}
//
//		public BigDecimal getLateFee() {
//			return lateFee;
//		}
//
//		public void setLateFee(BigDecimal lateFee) {
//			this.lateFee = lateFee;
//		}
//
//		public String getDeliveryOption() {
//			return deliveryOption;
//		}
//
//		public void setDeliveryOption(String deliveryOption) {
//			this.deliveryOption = deliveryOption;
//		}
//
//		public String getItemStatus() {
//			return itemStatus;
//		}
//
//		public void setItemStatus(String itemStatus) {
//			this.itemStatus = itemStatus;
//		}
//
//		public String getDeliveryTimeSlotLabel() {
//			return deliveryTimeSlotLabel;
//		}
//
//		public void setDeliveryTimeSlotLabel(String deliveryTimeSlotLabel) {
//			this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
//		}
//
//		public String getDispatchBarcode() {
//			return dispatchBarcode;
//		}
//
//		public void setDispatchBarcode(String dispatchBarcode) {
//			this.dispatchBarcode = dispatchBarcode;
//		}
//
//		public Instant getDispatchScannedAt() {
//			return dispatchScannedAt;
//		}
//
//		public void setDispatchScannedAt(Instant dispatchScannedAt) {
//			this.dispatchScannedAt = dispatchScannedAt;
//		}
//
//		public String getPickupBarcode() {
//			return pickupBarcode;
//		}
//
//		public void setPickupBarcode(String pickupBarcode) {
//			this.pickupBarcode = pickupBarcode;
//		}
//
//		public Instant getPickupScannedAt() {
//			return pickupScannedAt;
//		}
//
//		public void setPickupScannedAt(Instant pickupScannedAt) {
//			this.pickupScannedAt = pickupScannedAt;
//		}
//
//		public Instant getPickupBarcodeExpiresAt() {
//			return pickupBarcodeExpiresAt;
//		}
//
//		public void setPickupBarcodeExpiresAt(Instant pickupBarcodeExpiresAt) {
//			this.pickupBarcodeExpiresAt = pickupBarcodeExpiresAt;
//		}
//
//		public String getReturnBarcode() {
//			return returnBarcode;
//		}
//
//		public void setReturnBarcode(String returnBarcode) {
//			this.returnBarcode = returnBarcode;
//		}
//
//		public Instant getReturnScannedAt() {
//			return returnScannedAt;
//		}
//
//		public void setReturnScannedAt(Instant returnScannedAt) {
//			this.returnScannedAt = returnScannedAt;
//		}
//
//		public Instant getReturnBarcodeExpiresAt() {
//			return returnBarcodeExpiresAt;
//		}
//
//		public void setReturnBarcodeExpiresAt(Instant returnBarcodeExpiresAt) {
//			this.returnBarcodeExpiresAt = returnBarcodeExpiresAt;
//		}
//
//		public String getDeliveryProofPhotoUrl() {
//			return deliveryProofPhotoUrl;
//		}
//
//		public void setDeliveryProofPhotoUrl(String deliveryProofPhotoUrl) {
//			this.deliveryProofPhotoUrl = deliveryProofPhotoUrl;
//		}
//
//		public String getDeliveryProofSignatureUrl() {
//			return deliveryProofSignatureUrl;
//		}
//
//		public void setDeliveryProofSignatureUrl(String deliveryProofSignatureUrl) {
//			this.deliveryProofSignatureUrl = deliveryProofSignatureUrl;
//		}
//
//		public Instant getDeliveredAt() {
//			return deliveredAt;
//		}
//
//		public void setDeliveredAt(Instant deliveredAt) {
//			this.deliveredAt = deliveredAt;
//		}
//
//		public String getPickedUpByName() {
//			return pickedUpByName;
//		}
//
//		public void setPickedUpByName(String pickedUpByName) {
//			this.pickedUpByName = pickedUpByName;
//		}
//
//		public String getPickedUpByEmail() {
//			return pickedUpByEmail;
//		}
//
//		public void setPickedUpByEmail(String pickedUpByEmail) {
//			this.pickedUpByEmail = pickedUpByEmail;
//		}
//
//		public Instant getReminder3dSentAt() {
//			return reminder3dSentAt;
//		}
//
//		public void setReminder3dSentAt(Instant reminder3dSentAt) {
//			this.reminder3dSentAt = reminder3dSentAt;
//		}
//
//		public Instant getReminder1dSentAt() {
//			return reminder1dSentAt;
//		}
//
//		public void setReminder1dSentAt(Instant reminder1dSentAt) {
//			this.reminder1dSentAt = reminder1dSentAt;
//		}
//
//		public String getReturnPickupSlotLabel() {
//			return returnPickupSlotLabel;
//		}
//
//		public void setReturnPickupSlotLabel(String returnPickupSlotLabel) {
//			this.returnPickupSlotLabel = returnPickupSlotLabel;
//		}
//
//		public Instant getReturnPickupAssignedAt() {
//			return returnPickupAssignedAt;
//		}
//
//		public void setReturnPickupAssignedAt(Instant returnPickupAssignedAt) {
//			this.returnPickupAssignedAt = returnPickupAssignedAt;
//		}
        
    }

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getUserId() {
		return userId;
	}

	public void setUserId(Long userId) {
		this.userId = userId;
	}

	public BigDecimal getTotalCost() {
		return totalCost;
	}

	public void setTotalCost(BigDecimal totalCost) {
		this.totalCost = totalCost;
	}

	public RentalStatus getDeliveryStatus() {
		return deliveryStatus;
	}

	public void setDeliveryStatus(RentalStatus deliveryStatus) {
		this.deliveryStatus = deliveryStatus;
	}

	public BigDecimal getAmountPaidAtCheckout() {
		return amountPaidAtCheckout;
	}

	public void setAmountPaidAtCheckout(BigDecimal amountPaidAtCheckout) {
		this.amountPaidAtCheckout = amountPaidAtCheckout;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public List<OrderItemDTO> getOrderItems() {
		return orderItems;
	}

	public void setOrderItems(List<OrderItemDTO> orderItems) {
		this.orderItems = orderItems;
	}
}

//========================================

//
//package com.rental.dto;
//
//import com.rental.enums.RentalStatus;
//
//import java.math.BigDecimal;
//import java.time.Instant;
//import java.util.ArrayList;
//import java.util.List;
//
//public class RentalOrderDTO {
//
//    private Long id;
//    private Long userId;
//
//    private BigDecimal totalCost;
//    private RentalStatus deliveryStatus;       
//    private BigDecimal amountPaidAtCheckout;
//    
//    private Instant createdAt;
//
//    private List<OrderItemDTO> orderItems = new ArrayList<>();
//
//    public RentalOrderDTO() {}
//
//    public Long getId() {
//        return id;
//    }
//
//    public void setId(Long id) {
//        this.id = id;
//    }
//
//    public Long getUserId() {
//        return userId;
//    }
//
//    public void setUserId(Long userId) {
//        this.userId = userId;
//    }
//
//    public BigDecimal getTotalCost() {
//        return totalCost;
//    }
//
//    public void setTotalCost(BigDecimal totalCost) {
//        this.totalCost = totalCost;
//    }
//
//    public RentalStatus getDeliveryStatus() {
//        return deliveryStatus;
//    }
//
//    public void setDeliveryStatus(RentalStatus deliveryStatus) {
//        this.deliveryStatus = deliveryStatus;
//    }
//
//    public BigDecimal getAmountPaidAtCheckout() {
//        return amountPaidAtCheckout;
//    }
//
//    public void setAmountPaidAtCheckout(BigDecimal amountPaidAtCheckout) {
//        this.amountPaidAtCheckout = amountPaidAtCheckout;
//    }
//    
//    public Instant getCreatedAt() {
//		return createdAt;
//	}
//
//	public void setCreatedAt(Instant createdAt) {
//		this.createdAt = createdAt;
//	}
//    
//    
//
//    public List<OrderItemDTO> getOrderItems() {
//        return orderItems;
//    }
//
//    public void setOrderItems(List<OrderItemDTO> orderItems) {
//        this.orderItems = orderItems;
//    }
//
//    public static class OrderItemDTO {
//        private Long productId;
//        private int quantity;
//        private BigDecimal rentalPrice;
//        
//        
//
//        public OrderItemDTO() {}
//
//        public OrderItemDTO(Long productId, int quantity, BigDecimal rentalPrice) {
//            this.productId = productId;
//            this.quantity = quantity;
//            this.rentalPrice = rentalPrice;
//        }
//
//        public Long getProductId() {
//            return productId;
//        }
//
//        public void setProductId(Long productId) {
//            this.productId = productId;
//        }
//
//        public int getQuantity() {
//            return quantity;
//        }
//
//        public void setQuantity(int quantity) {
//            this.quantity = quantity;
//        }
//
//        public BigDecimal getRentalPrice() {
//            return rentalPrice;
//        }
//
//        public void setRentalPrice(BigDecimal rentalPrice) {
//            this.rentalPrice = rentalPrice;
//        }
//    }
//}