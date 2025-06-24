//package com.rental.entity;
//
//import jakarta.persistence.*;
//import lombok.Data;
//
//import java.math.BigDecimal;
//import java.time.LocalDate;
//
//@Entity
//@Data
//@Table(name = "rental_orders")
//public class RentalOrder {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @ManyToOne
//    @JoinColumn(name = "user_id")
//    private User user;
//
//    @Column(name = "session_id")
//    private String sessionId;
//
//    @ManyToOne
//    @JoinColumn(name = "delivery_address_id")
//    private DeliveryAddress deliveryAddress;
//
//    @ManyToOne
//    @JoinColumn(name = "driver_id")
//    private Driver driver;
//
//    private LocalDate rentalDate;
//    private LocalDate returnDate;
//    private LocalDate actualReturnDate;
//
//    private BigDecimal totalCost;
//    private String status;
//
//    private String damageReport;
//    private BigDecimal lateFee;
//    private String feedback;
//	public Long getId() {
//		return id;
//	}
//	public void setId(Long id) {
//		this.id = id;
//	}
//	public User getUser() {
//		return user;
//	}
//	public void setUser(User user) {
//		this.user = user;
//	}
//	public String getSessionId() {
//		return sessionId;
//	}
//	public void setSessionId(String sessionId) {
//		this.sessionId = sessionId;
//	}
//	public DeliveryAddress getDeliveryAddress() {
//		return deliveryAddress;
//	}
//	public void setDeliveryAddress(DeliveryAddress deliveryAddress) {
//		this.deliveryAddress = deliveryAddress;
//	}
//	public Driver getDriver() {
//		return driver;
//	}
//	public void setDriver(Driver driver) {
//		this.driver = driver;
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
//	public LocalDate getActualReturnDate() {
//		return actualReturnDate;
//	}
//	public void setActualReturnDate(LocalDate actualReturnDate) {
//		this.actualReturnDate = actualReturnDate;
//	}
//	public BigDecimal getTotalCost() {
//		return totalCost;
//	}
//	public void setTotalCost(BigDecimal totalCost) {
//		this.totalCost = totalCost;
//	}
//	public String getStatus() {
//		return status;
//	}
//	public void setStatus(String status) {
//		this.status = status;
//	}
//	public String getDamageReport() {
//		return damageReport;
//	}
//	public void setDamageReport(String damageReport) {
//		this.damageReport = damageReport;
//	}
//	public BigDecimal getLateFee() {
//		return lateFee;
//	}
//	public void setLateFee(BigDecimal lateFee) {
//		this.lateFee = lateFee;
//	}
//	public String getFeedback() {
//		return feedback;
//	}
//	public void setFeedback(String feedback) {
//		this.feedback = feedback;
//	}
//    
//}

 package com.rental.entity;
// Ensure this entity also has the @JsonIgnore on relationships to prevent circular serialization if needed
// And ensure the lists are initialized to avoid NullPointerExceptions

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "rental_orders")
public class RentalOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // Use LAZY loading for User
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "session_id")
    private String sessionId;

    @ManyToOne(fetch = FetchType.LAZY) // Use LAZY loading for DeliveryAddress
    @JoinColumn(name = "delivery_address_id")
    private DeliveryAddress deliveryAddress;

    @ManyToOne(fetch = FetchType.LAZY) // Use LAZY loading for Driver
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Column(name = "rental_date", nullable = false)
    private LocalDate rentalDate;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Column(name = "actual_return_date")
    private LocalDate actualReturnDate;

    @Column(name = "total_cost", precision = 10, scale = 2, nullable = false)
    private BigDecimal totalCost;

    @Column(name = "status", nullable = false)
    private String status; // e.g., PENDING, CONFIRMED, SHIPPED, DELIVERED, RETURNED, CANCELLED, OVERDUE

    @Column(name = "damage_report", columnDefinition = "TEXT")
    private String damageReport;

    @Column(name = "late_fee", precision = 10, scale = 2)
    private BigDecimal lateFee;

    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;

    @OneToMany(mappedBy = "rentalOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<RentalOrderItem> rentalOrderItems = new ArrayList<>(); // Initialize list to avoid NPE

    // Constructors
    public RentalOrder() {
    }

    // Getters and Setters (provided by user, so just ensuring they are here for completeness)
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public DeliveryAddress getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(DeliveryAddress deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public Driver getDriver() {
        return driver;
    }

    public void setDriver(Driver driver) {
        this.driver = driver;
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

    public BigDecimal getTotalCost() {
        return totalCost;
    }

    public void setTotalCost(BigDecimal totalCost) {
        this.totalCost = totalCost;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDamageReport() {
        return damageReport;
    }

    public void setDamageReport(String damageReport) {
        this.damageReport = damageReport;
    }

    public BigDecimal getLateFee() {
        return lateFee;
    }

    public void setLateFee(BigDecimal lateFee) {
        this.lateFee = lateFee;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public List<RentalOrderItem> getRentalOrderItems() {
        return rentalOrderItems;
    }

    public void setRentalOrderItems(List<RentalOrderItem> rentalOrderItems) {
        this.rentalOrderItems = rentalOrderItems;
    }
}
