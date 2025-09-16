//package com.rental.entity;
//
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import jakarta.persistence.*;
//
//import java.math.BigDecimal;
//import java.time.Instant;
//import java.time.LocalDate;
//
//@Entity
//@Table(name = "rental_order_item",
//       indexes = {
//           @Index(name = "idx_rental_order_item_order", columnList = "rental_order_id"),
//           @Index(name = "idx_rental_order_item_product", columnList = "product_id"),
//           @Index(name = "idx_rental_order_item_driver", columnList = "driver_id"),
//           @Index(name = "idx_rental_order_item_dispatch_barcode", columnList = "dispatch_barcode"),
//           @Index(name = "idx_rental_order_item_pickup_barcode", columnList = "pickup_barcode"),
//           @Index(name = "idx_rental_order_item_return_barcode", columnList = "return_barcode")
//       })
//public class RentalOrderItem {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    /* ------------ Relationships ------------ */
//
//    @ManyToOne(fetch = FetchType.LAZY, optional = false)
//    @JoinColumn(name = "rental_order_id", nullable = false)
//    private RentalOrder rentalOrder;
//
//    @ManyToOne(fetch = FetchType.LAZY, optional = false)
//    @JoinColumn(name = "product_id", nullable = false)
//    private Product product;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "delivery_address_id")
//    private DeliveryAddress deliveryAddress;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "store_location_id")
//    private StoreLocation storeLocation;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "driver_id")
//    private Driver driver;
//
//    /* ------------ Commercials & Dates ------------ */
//
//    @Column(nullable = false)
//    private Integer quantity;
//
//    @Column(name = "rental_price", precision = 12, scale = 2)
//    private BigDecimal rentalPrice; // line total for this item
//
//    @Column(name = "security_deposit", precision = 12, scale = 2)
//    private BigDecimal securityDeposit;
//
//    @Column(name = "rental_date", nullable = false)
//    private LocalDate rentalDate;
//
//    @Column(name = "return_date", nullable = false)
//    private LocalDate returnDate;
//
//    @Column(name = "actual_return_date")
//    private LocalDate actualReturnDate;
//
//    @Column(name = "late_fee", precision = 12, scale = 2)
//    private BigDecimal lateFee;
//
//    /* ------------ Fulfillment & Status ------------ */
//
//    @Enumerated(EnumType.STRING)
//    @Column(name = "delivery_option", length = 32, nullable = false)
//    private DeliveryOption deliveryOption;
//
//    @Enumerated(EnumType.STRING)
//    @Column(name = "item_status", length = 32, nullable = false)
//    private RentalStatus itemStatus;
//
//    @Column(name = "delivery_time_slot_label", length = 64)
//    private String deliveryTimeSlotLabel;
//
//    /* ------------ Barcodes & Scans ------------ */
//
//    @Column(name = "dispatch_barcode", length = 64, unique = true)
//    private String dispatchBarcode;
//
//    @Column(name = "dispatch_scanned_at")
//    private Instant dispatchScannedAt;
//
//    @Column(name = "pickup_barcode", length = 64, unique = true)
//    private String pickupBarcode;
//
//    @Column(name = "pickup_scanned_at")
//    private Instant pickupScannedAt;
//
//    @Column(name = "pickup_barcode_expires_at")
//    private Instant pickupBarcodeExpiresAt;
//
//    @Column(name = "return_barcode", length = 64, unique = true)
//    private String returnBarcode;
//
//    @Column(name = "return_scanned_at")
//    private Instant returnScannedAt;
//
//    @Column(name = "return_barcode_expires_at")
//    private Instant returnBarcodeExpiresAt;
//
//    /* ------------ Proof of Delivery (S3) ------------ */
//
//    @Column(name = "delivery_proof_photo_url", length = 512)
//    private String deliveryProofPhotoUrl;
//
//    @Column(name = "delivery_proof_signature_url", length = 512)
//    private String deliveryProofSignatureUrl;
//
//    @Column(name = "delivered_at")
//    private Instant deliveredAt;
//
//    /* ------------ Store Pickup Attester ------------ */
//
//    @Column(name = "picked_up_by_name", length = 120)
//    private String pickedUpByName;
//
//    @Column(name = "picked_up_by_email", length = 160)
//    private String pickedUpByEmail;
//
//    /* ------------ Reminder tracking ------------ */
//
//    @Column(name = "reminder_3d_sent_at")
//    private Instant reminder3dSentAt;
//
//    @Column(name = "reminder_1d_sent_at")
//    private Instant reminder1dSentAt;
//
//    /* ------------ Audit ------------ */
//
//    @Column(name = "created_at", updatable = false)
//    private Instant createdAt;
//
//    @Column(name = "updated_at")
//    private Instant updatedAt;
//
//    @PrePersist
//    protected void onCreate() {
//        Instant now = Instant.now();
//        this.createdAt = now;
//        this.updatedAt = now;
//    }
//
//    @PreUpdate
//    protected void onUpdate() {
//        this.updatedAt = Instant.now();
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
//	public RentalOrder getRentalOrder() {
//		return rentalOrder;
//	}
//
//	public void setRentalOrder(RentalOrder rentalOrder) {
//		this.rentalOrder = rentalOrder;
//	}
//
//	public Product getProduct() {
//		return product;
//	}
//
//	public void setProduct(Product product) {
//		this.product = product;
//	}
//
//	public DeliveryAddress getDeliveryAddress() {
//		return deliveryAddress;
//	}
//
//	public void setDeliveryAddress(DeliveryAddress deliveryAddress) {
//		this.deliveryAddress = deliveryAddress;
//	}
//
//	public StoreLocation getStoreLocation() {
//		return storeLocation;
//	}
//
//	public void setStoreLocation(StoreLocation storeLocation) {
//		this.storeLocation = storeLocation;
//	}
//
//	public Driver getDriver() {
//		return driver;
//	}
//
//	public void setDriver(Driver driver) {
//		this.driver = driver;
//	}
//
//	public Integer getQuantity() {
//		return quantity;
//	}
//
//	public void setQuantity(Integer quantity) {
//		this.quantity = quantity;
//	}
//
//	public BigDecimal getRentalPrice() {
//		return rentalPrice;
//	}
//
//	public void setRentalPrice(BigDecimal rentalPrice) {
//		this.rentalPrice = rentalPrice;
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
//	public LocalDate getActualReturnDate() {
//		return actualReturnDate;
//	}
//
//	public void setActualReturnDate(LocalDate actualReturnDate) {
//		this.actualReturnDate = actualReturnDate;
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
//	public DeliveryOption getDeliveryOption() {
//		return deliveryOption;
//	}
//
//	public void setDeliveryOption(DeliveryOption deliveryOption) {
//		this.deliveryOption = deliveryOption;
//	}
//
//	public RentalStatus getItemStatus() {
//		return itemStatus;
//	}
//
//	public void setItemStatus(RentalStatus itemStatus) {
//		this.itemStatus = itemStatus;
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
//	public String getDispatchBarcode() {
//		return dispatchBarcode;
//	}
//
//	public void setDispatchBarcode(String dispatchBarcode) {
//		this.dispatchBarcode = dispatchBarcode;
//	}
//
//	public Instant getDispatchScannedAt() {
//		return dispatchScannedAt;
//	}
//
//	public void setDispatchScannedAt(Instant dispatchScannedAt) {
//		this.dispatchScannedAt = dispatchScannedAt;
//	}
//
//	public String getPickupBarcode() {
//		return pickupBarcode;
//	}
//
//	public void setPickupBarcode(String pickupBarcode) {
//		this.pickupBarcode = pickupBarcode;
//	}
//
//	public Instant getPickupScannedAt() {
//		return pickupScannedAt;
//	}
//
//	public void setPickupScannedAt(Instant pickupScannedAt) {
//		this.pickupScannedAt = pickupScannedAt;
//	}
//
//	public Instant getPickupBarcodeExpiresAt() {
//		return pickupBarcodeExpiresAt;
//	}
//
//	public void setPickupBarcodeExpiresAt(Instant pickupBarcodeExpiresAt) {
//		this.pickupBarcodeExpiresAt = pickupBarcodeExpiresAt;
//	}
//
//	public String getReturnBarcode() {
//		return returnBarcode;
//	}
//
//	public void setReturnBarcode(String returnBarcode) {
//		this.returnBarcode = returnBarcode;
//	}
//
//	public Instant getReturnScannedAt() {
//		return returnScannedAt;
//	}
//
//	public void setReturnScannedAt(Instant returnScannedAt) {
//		this.returnScannedAt = returnScannedAt;
//	}
//
//	public Instant getReturnBarcodeExpiresAt() {
//		return returnBarcodeExpiresAt;
//	}
//
//	public void setReturnBarcodeExpiresAt(Instant returnBarcodeExpiresAt) {
//		this.returnBarcodeExpiresAt = returnBarcodeExpiresAt;
//	}
//
//	public String getDeliveryProofPhotoUrl() {
//		return deliveryProofPhotoUrl;
//	}
//
//	public void setDeliveryProofPhotoUrl(String deliveryProofPhotoUrl) {
//		this.deliveryProofPhotoUrl = deliveryProofPhotoUrl;
//	}
//
//	public String getDeliveryProofSignatureUrl() {
//		return deliveryProofSignatureUrl;
//	}
//
//	public void setDeliveryProofSignatureUrl(String deliveryProofSignatureUrl) {
//		this.deliveryProofSignatureUrl = deliveryProofSignatureUrl;
//	}
//
//	public Instant getDeliveredAt() {
//		return deliveredAt;
//	}
//
//	public void setDeliveredAt(Instant deliveredAt) {
//		this.deliveredAt = deliveredAt;
//	}
//
//	public String getPickedUpByName() {
//		return pickedUpByName;
//	}
//
//	public void setPickedUpByName(String pickedUpByName) {
//		this.pickedUpByName = pickedUpByName;
//	}
//
//	public String getPickedUpByEmail() {
//		return pickedUpByEmail;
//	}
//
//	public void setPickedUpByEmail(String pickedUpByEmail) {
//		this.pickedUpByEmail = pickedUpByEmail;
//	}
//
//	public Instant getReminder3dSentAt() {
//		return reminder3dSentAt;
//	}
//
//	public void setReminder3dSentAt(Instant reminder3dSentAt) {
//		this.reminder3dSentAt = reminder3dSentAt;
//	}
//
//	public Instant getReminder1dSentAt() {
//		return reminder1dSentAt;
//	}
//
//	public void setReminder1dSentAt(Instant reminder1dSentAt) {
//		this.reminder1dSentAt = reminder1dSentAt;
//	}
//
//	public Instant getCreatedAt() {
//		return createdAt;
//	}
//
//	public void setCreatedAt(Instant createdAt) {
//		this.createdAt = createdAt;
//	}
//
//	public Instant getUpdatedAt() {
//		return updatedAt;
//	}
//
//	public void setUpdatedAt(Instant updatedAt) {
//		this.updatedAt = updatedAt;
//	}
//
//}



package com.rental.entity;

import com.rental.enums.DeliveryOption;
import com.rental.enums.RentalStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "rental_order_item",
       indexes = {
           @Index(name = "idx_rental_order_item_order", columnList = "rental_order_id"),
           @Index(name = "idx_rental_order_item_product", columnList = "product_id"),
           @Index(name = "idx_rental_order_item_driver", columnList = "driver_id"),
           @Index(name = "idx_rental_order_item_return_driver", columnList = "return_driver_id"),
           @Index(name = "idx_rental_order_item_dispatch_barcode", columnList = "dispatch_barcode"),
           @Index(name = "idx_rental_order_item_pickup_barcode", columnList = "pickup_barcode"),
           @Index(name = "idx_rental_order_item_return_barcode", columnList = "return_barcode")
       })
public class RentalOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /* ------------ Relationships ------------ */

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rental_order_id", nullable = false)
    private RentalOrder rentalOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    
    @Column(name = "product_category", nullable = false)
    private String productCategory;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_address_id")
    private DeliveryAddress deliveryAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_location_id")
    private StoreLocation storeLocation;

    // Delivery driver (to customer)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    // Return pickup driver (from customer)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "return_driver_id")
    private Driver returnDriver;

    /* ------------ Commercials & Dates ------------ */

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "rental_price", precision = 12, scale = 2)
    private BigDecimal rentalPrice; // line total for this item

    @Column(name = "security_deposit", precision = 12, scale = 2)
    private BigDecimal securityDeposit;

    @Column(name = "rental_date", nullable = false)
    private LocalDate rentalDate;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Column(name = "actual_return_date")
    private LocalDate actualReturnDate;

    @Column(name = "late_fee", precision = 12, scale = 2)
    private BigDecimal lateFee;

    /* ------------ Fulfillment & Status ------------ */

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_option", length = 32, nullable = false)
    private DeliveryOption deliveryOption;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_status", length = 32, nullable = false)
    private RentalStatus itemStatus;

    @Column(name = "delivery_time_slot_label", length = 64)
    private String deliveryTimeSlotLabel;

    /* ------------ Barcodes & Scans ------------ */

    @Column(name = "dispatch_barcode", length = 64, unique = true)
    private String dispatchBarcode;

    @Column(name = "dispatch_scanned_at")
    private Instant dispatchScannedAt;

    @Column(name = "pickup_barcode", length = 64, unique = true)
    private String pickupBarcode;

    @Column(name = "pickup_scanned_at")
    private Instant pickupScannedAt;

    @Column(name = "pickup_barcode_expires_at")
    private Instant pickupBarcodeExpiresAt;

    @Column(name = "return_barcode", length = 64, unique = true)
    private String returnBarcode;

    @Column(name = "return_scanned_at")
    private Instant returnScannedAt;

    @Column(name = "return_barcode_expires_at")
    private Instant returnBarcodeExpiresAt;

    /* ------------ Proof of Delivery (S3) ------------ */

    @Column(name = "delivery_proof_photo_url", length = 512)
    private String deliveryProofPhotoUrl;

    @Column(name = "delivery_proof_signature_url", length = 512)
    private String deliveryProofSignatureUrl;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    /* ------------ Store Pickup Attester ------------ */

    @Column(name = "picked_up_by_name", length = 120)
    private String pickedUpByName;

    @Column(name = "picked_up_by_email", length = 160)
    private String pickedUpByEmail;

    /* ------------ Reminder tracking ------------ */

    @Column(name = "reminder_3d_sent_at")
    private Instant reminder3dSentAt;

    @Column(name = "reminder_1d_sent_at")
    private Instant reminder1dSentAt;

    /* ------------ Return pickup scheduling ------------ */

    @Column(name = "return_pickup_slot_label", length = 64)
    private String returnPickupSlotLabel;

    @Column(name = "return_pickup_assigned_at")
    private Instant returnPickupAssignedAt;

    /* ------------ Audit ------------ */

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public RentalOrder getRentalOrder() {
		return rentalOrder;
	}

	public void setRentalOrder(RentalOrder rentalOrder) {
		this.rentalOrder = rentalOrder;
	}

	public Product getProduct() {
		return product;
	}

	public void setProduct(Product product) {
		this.product = product;
	}

	public String getProductCategory() {
		return productCategory;
	}

	public void setProductCategory(String productCategory) {
		this.productCategory = productCategory;
	}

	public DeliveryAddress getDeliveryAddress() {
		return deliveryAddress;
	}

	public void setDeliveryAddress(DeliveryAddress deliveryAddress) {
		this.deliveryAddress = deliveryAddress;
	}

	public StoreLocation getStoreLocation() {
		return storeLocation;
	}

	public void setStoreLocation(StoreLocation storeLocation) {
		this.storeLocation = storeLocation;
	}

	public Driver getDriver() {
		return driver;
	}

	public void setDriver(Driver driver) {
		this.driver = driver;
	}

	public Driver getReturnDriver() {
		return returnDriver;
	}

	public void setReturnDriver(Driver returnDriver) {
		this.returnDriver = returnDriver;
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

	public DeliveryOption getDeliveryOption() {
		return deliveryOption;
	}

	public void setDeliveryOption(DeliveryOption deliveryOption) {
		this.deliveryOption = deliveryOption;
	}

	public RentalStatus getItemStatus() {
		return itemStatus;
	}

	public void setItemStatus(RentalStatus itemStatus) {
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

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}

    /* ------------ Getters & Setters ------------ */

    
    
}






//package com.rental.entity;
//
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//
//import jakarta.persistence.*;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//
//@Entity
//@Table(name = "rental_order_items")
//public class RentalOrderItem {
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "rental_order_id")
//    private RentalOrder rentalOrder;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "product_id")
//    private Product product;
//
//    @Column(nullable = false)
//    private int quantity;
//
//    @Column(name = "rental_price", precision = 10, scale = 2, nullable = false)
//    private BigDecimal rentalPrice;
//
//    @Column(name = "rental_date", nullable = false)
//    private LocalDate rentalDate;
//
//    @Column(name = "return_date", nullable = false)
//    private LocalDate returnDate;
//
//    @Enumerated(EnumType.STRING)
//    @Column(name = "delivery_option", nullable = false)
//    private DeliveryOption deliveryOption;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "store_location_id")
//    private StoreLocation storeLocation;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "delivery_address_id")
//    private DeliveryAddress deliveryAddress;
//
//    @Column(name = "delivery_time_slot_label")
//    private String deliveryTimeSlotLabel;
//    
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "driver_id")
//    private Driver driver;
//
//    @Enumerated(EnumType.STRING)
//    @Column(name = "item_status")
//    private RentalStatus itemStatus;
//    
//    @Column(name = "security_deposit", precision = 10, scale = 2)
//    private BigDecimal securityDeposit;
//    
//    @Column(name = "actual_return_date")
//    private LocalDate actualReturnDate;
//    
//    @Column(name = "late_fee", precision = 10, scale = 2)
//    private BigDecimal lateFee;
//
//	public Long getId() {
//		return id;
//	}
//
//	public void setId(Long id) {
//		this.id = id;
//	}
//
//	public RentalOrder getRentalOrder() {
//		return rentalOrder;
//	}
//
//	public void setRentalOrder(RentalOrder rentalOrder) {
//		this.rentalOrder = rentalOrder;
//	}
//
//	public Product getProduct() {
//		return product;
//	}
//
//	public void setProduct(Product product) {
//		this.product = product;
//	}
//
//	public int getQuantity() {
//		return quantity;
//	}
//
//	public void setQuantity(int quantity) {
//		this.quantity = quantity;
//	}
//
//	public BigDecimal getRentalPrice() {
//		return rentalPrice;
//	}
//
//	public void setRentalPrice(BigDecimal rentalPrice) {
//		this.rentalPrice = rentalPrice;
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
//	public DeliveryOption getDeliveryOption() {
//		return deliveryOption;
//	}
//
//	public void setDeliveryOption(DeliveryOption deliveryOption) {
//		this.deliveryOption = deliveryOption;
//	}
//
//	public StoreLocation getStoreLocation() {
//		return storeLocation;
//	}
//
//	public void setStoreLocation(StoreLocation storeLocation) {
//		this.storeLocation = storeLocation;
//	}
//
//	public DeliveryAddress getDeliveryAddress() {
//		return deliveryAddress;
//	}
//
//	public void setDeliveryAddress(DeliveryAddress deliveryAddress) {
//		this.deliveryAddress = deliveryAddress;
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
//	public Driver getDriver() {
//		return driver;
//	}
//
//	public void setDriver(Driver driver) {
//		this.driver = driver;
//	}
//
//	public RentalStatus getItemStatus() {
//		return itemStatus;
//	}
//
//	public void setItemStatus(RentalStatus itemStatus) {
//		this.itemStatus = itemStatus;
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
//	public LocalDate getActualReturnDate() {
//		return actualReturnDate;
//	}
//
//	public void setActualReturnDate(LocalDate actualReturnDate) {
//		this.actualReturnDate = actualReturnDate;
//	}
//
//	public BigDecimal getLateFee() {
//		return lateFee;
//	}
//
//	public void setLateFee(BigDecimal lateFee) {
//		this.lateFee = lateFee;
//	}
//}