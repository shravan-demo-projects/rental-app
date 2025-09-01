package com.rental.dto;

import com.rental.enums.RentalStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class RentalOrderDTO {

    private Long id;
    private Long userId;

    private BigDecimal totalCost;
    private RentalStatus deliveryStatus;       
    private BigDecimal amountPaidAtCheckout;

    private List<OrderItemDTO> orderItems = new ArrayList<>();

    public RentalOrderDTO() {}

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

    public List<OrderItemDTO> getOrderItems() {
        return orderItems;
    }

    public void setOrderItems(List<OrderItemDTO> orderItems) {
        this.orderItems = orderItems;
    }

    public static class OrderItemDTO {
        private Long productId;
        private int quantity;
        private BigDecimal rentalPrice;

        public OrderItemDTO() {}

        public OrderItemDTO(Long productId, int quantity, BigDecimal rentalPrice) {
            this.productId = productId;
            this.quantity = quantity;
            this.rentalPrice = rentalPrice;
        }

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public int getQuantity() {
            return quantity;
        }

        public void setQuantity(int quantity) {
            this.quantity = quantity;
        }

        public BigDecimal getRentalPrice() {
            return rentalPrice;
        }

        public void setRentalPrice(BigDecimal rentalPrice) {
            this.rentalPrice = rentalPrice;
        }
    }
}







//package com.rental.dto;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import jakarta.persistence.Column;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//
//public class RentalOrderDTO {
//    private Long id;
//    private Long userId;
//    private Long deliveryAddressId;
//    private Long driverId;
//    private LocalDate rentalDate;
//    private LocalDate returnDate;
//    
//    @Column(name = "deliveryTimeSlotLabel", nullable = false)
//    private String deliveryTimeSlotLabel;
//    
//    private LocalDate actualReturnDate;
//    private DeliveryOption deliveryOption;
//    private BigDecimal totalCost;
//    private RentalStatus deliveryStatus;
//    private String damageReport;
//    private BigDecimal lateFee;
//    private String feedback;
//    private List<OrderItemDTO> orderItems;
//    private BigDecimal securityDeposit;
//
//    public static class OrderItemDTO {
//        private Long productId;
//        private int quantity;
//        private BigDecimal rentalPrice;
//
//        public OrderItemDTO(Long productId, int quantity, BigDecimal rentalPrice) {
//            this.productId = productId;
//            this.quantity = quantity;
//            this.rentalPrice = rentalPrice;
//        }
//
//        public Long getProductId() { return productId; }
//        public void setProductId(Long productId) { this.productId = productId; }
//        public int getQuantity() { return quantity; }
//        public void setQuantity(int quantity) { this.quantity = quantity; }
//        public BigDecimal getRentalPrice() { return rentalPrice; }
//        public void setRentalPrice(BigDecimal rentalPrice) { this.rentalPrice = rentalPrice; }
//    }
//
//	public Long getId() {
//		return id;
//	}
//
//	public void setId(Long id) {
//		this.id = id;
//	}
//
//	public Long getUserId() {
//		return userId;
//	}
//
//	public void setUserId(Long userId) {
//		this.userId = userId;
//	}
//
//	public Long getDeliveryAddressId() {
//		return deliveryAddressId;
//	}
//
//	public void setDeliveryAddressId(Long deliveryAddressId) {
//		this.deliveryAddressId = deliveryAddressId;
//	}
//
//	public Long getDriverId() {
//		return driverId;
//	}
//
//	public void setDriverId(Long driverId) {
//		this.driverId = driverId;
//	}
//
//	public LocalDate getRentalDate() {
//		return rentalDate;
//	}
//
//	public void setRentalDate(LocalDate rentalDate) {
//		this.rentalDate = rentalDate;
//	}
//
//	public LocalDate getReturnDate() {
//		return returnDate;
//	}
//
//	public void setReturnDate(LocalDate returnDate) {
//		this.returnDate = returnDate;
//	}
//
//	public String getDeliveryTimeSlotLabel() {
//		return deliveryTimeSlotLabel;
//	}
//
//	public void setDeliveryTimeSlotLabel(String deliveryTimeSlotLabel) {
//		this.deliveryTimeSlotLabel = deliveryTimeSlotLabel;
//	}
//
//	public LocalDate getActualReturnDate() {
//		return actualReturnDate;
//	}
//
//	public void setActualReturnDate(LocalDate actualReturnDate) {
//		this.actualReturnDate = actualReturnDate;
//	}
//
//	public DeliveryOption getDeliveryOption() {
//		return deliveryOption;
//	}
//
//	public void setDeliveryOption(DeliveryOption deliveryOption) {
//		this.deliveryOption = deliveryOption;
//	}
//
//	public BigDecimal getTotalCost() {
//		return totalCost;
//	}
//
//	public void setTotalCost(BigDecimal totalCost) {
//		this.totalCost = totalCost;
//	}
//
//	public RentalStatus getDeliveryStatus() {
//		return deliveryStatus;
//	}
//
//	public void setDeliveryStatus(RentalStatus deliveryStatus) {
//		this.deliveryStatus = deliveryStatus;
//	}
//
//	public String getDamageReport() {
//		return damageReport;
//	}
//
//	public void setDamageReport(String damageReport) {
//		this.damageReport = damageReport;
//	}
//
//	public BigDecimal getLateFee() {
//		return lateFee;
//	}
//
//	public void setLateFee(BigDecimal lateFee) {
//		this.lateFee = lateFee;
//	}
//
//	public String getFeedback() {
//		return feedback;
//	}
//
//	public void setFeedback(String feedback) {
//		this.feedback = feedback;
//	}
//
//	public List<OrderItemDTO> getOrderItems() {
//		return orderItems;
//	}
//
//	public void setOrderItems(List<OrderItemDTO> orderItems) {
//		this.orderItems = orderItems;
//	}
//
//	public BigDecimal getSecurityDeposit() {
//		return securityDeposit;
//	}
//
//	public void setSecurityDeposit(BigDecimal securityDeposit) {
//		this.securityDeposit = securityDeposit;
//	}
//
//}
