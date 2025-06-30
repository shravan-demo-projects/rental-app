//package com.rental.entity;
//
//import jakarta.persistence.*;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.ArrayList;
//import java.util.List;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.DeliveryStatus;
//
//@Entity
//@Table(name = "rental_orders")
//public class RentalOrder {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "user_id")
//    private User user;
//
//    @Column(name = "session_id")
//    private String sessionId;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "delivery_address_id")
//    private DeliveryAddress deliveryAddress;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "driver_id")
//    private Driver driver;
//
//    @Column(name = "rental_date", nullable = false)
//    private LocalDate rentalDate;
//
//    @Column(name = "return_date", nullable = false)
//    private LocalDate returnDate;
//    
//    @Enumerated(EnumType.STRING)
//    @Column(name = "delivery_option")
//    private DeliveryOption deliveryOption;
//
//    
//    @Column(name = "actual_return_date")
//    private LocalDate actualReturnDate;
//
//    @Column(name = "total_cost", precision = 10, scale = 2, nullable = false)
//    private BigDecimal totalCost;
//
//    @Enumerated(EnumType.STRING)
//    @Column(name = "delivery_status",nullable = false)
//    private DeliveryStatus deliveryStatus;
//    
//
//    @Column(name = "damage_report", columnDefinition = "TEXT")
//    private String damageReport;
//
//    @Column(name = "late_fee", precision = 10, scale = 2)
//    private BigDecimal lateFee;
//
//    @Column(name = "feedback", columnDefinition = "TEXT")
//    private String feedback;
//
//    @OneToMany(mappedBy = "rentalOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
//    private List<RentalOrderItem> rentalOrderItems = new ArrayList<>();
//
//}

package com.rental.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.rental.enums.DeliveryOption;
import com.rental.enums.RentalStatus; // Changed from DeliveryStatus to RentalStatus

@Entity
@Table(name = "rental_orders")
public class RentalOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "session_id")
    private String sessionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_address_id")
    private DeliveryAddress deliveryAddress;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Column(name = "rental_date", nullable = false)
    private LocalDate rentalDate;

    @Column(name = "return_date", nullable = false)
    private LocalDate returnDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_option")
    private DeliveryOption deliveryOption;

    @Column(name = "actual_return_date")
    private LocalDate actualReturnDate;

    @Column(name = "total_cost", precision = 10, scale = 2, nullable = false)
    private BigDecimal totalCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false)
    private RentalStatus deliveryStatus; // Changed from DeliveryStatus to RentalStatus

    @Column(name = "damage_report", columnDefinition = "TEXT")
    private String damageReport;

    @Column(name = "late_fee", precision = 10, scale = 2)
    private BigDecimal lateFee;

    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;

    @OneToMany(mappedBy = "rentalOrder", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<RentalOrderItem> rentalOrderItems = new ArrayList<>();
    
    // Getters and Setters (as you provided)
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
    public DeliveryOption getDeliveryOption() {
        return deliveryOption;
    }
    public void setDeliveryOption(DeliveryOption deliveryOption) {
        this.deliveryOption = deliveryOption;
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
    public RentalStatus getDeliveryStatus() {
        return deliveryStatus;
    }
    public void setDeliveryStatus(RentalStatus deliveryStatus) {
        this.deliveryStatus = deliveryStatus;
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
