//package com.rental.entity;
//
//import jakarta.persistence.*;
//import lombok.Data;
//
//import java.math.BigDecimal;
//
//@Entity
//@Data
//@Table(name = "rental_order_items")
//public class RentalOrderItem {
//    @Id
//    @GeneratedValue(strategy = GenerationType.IDENTITY)
//    private Long id;
//
//    @ManyToOne
//    @JoinColumn(name = "rental_order_id")
//    private RentalOrder rentalOrder;
//
//    @ManyToOne
//    @JoinColumn(name = "product_id")
//    private Product product;
//
//    private int quantity;
//    private BigDecimal rentalPrice;
//	public Long getId() {
//		return id;
//	}
//	public void setId(Long id) {
//		this.id = id;
//	}
//	public RentalOrder getRentalOrder() {
//		return rentalOrder;
//	}
//	public void setRentalOrder(RentalOrder rentalOrder) {
//		this.rentalOrder = rentalOrder;
//	}
//	public Product getProduct() {
//		return product;
//	}
//	public void setProduct(Product product) {
//		this.product = product;
//	}
//	public int getQuantity() {
//		return quantity;
//	}
//	public void setQuantity(int quantity) {
//		this.quantity = quantity;
//	}
//	public BigDecimal getRentalPrice() {
//		return rentalPrice;
//	}
//	public void setRentalPrice(BigDecimal rentalPrice) {
//		this.rentalPrice = rentalPrice;
//	}
//    
//}


 package com.rental.entity;
// No changes needed if getters/setters are explicit, and Lombok @Data is not used.

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "rental_order_items")
public class RentalOrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // Use LAZY loading for RentalOrder
    @JoinColumn(name = "rental_order_id")
    private RentalOrder rentalOrder;

    @ManyToOne(fetch = FetchType.LAZY) // Use LAZY loading for Product
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "rental_price", precision = 10, scale = 2, nullable = false)
    private BigDecimal rentalPrice; // This is the price for this item, not the total order

    // Constructors
    public RentalOrderItem() {
    }

    // Getters and Setters (provided by user, ensuring they are here for completeness)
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
