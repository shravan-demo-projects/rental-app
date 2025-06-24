//package com.rental.serviceimpl;
//
//import com.rental.dto.RentalOrderRequest;
//import com.rental.entity.*;
//import com.rental.repository.*;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//import java.util.List;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    @Autowired
//    private CartItemRepository cartItemRepo;
//
//    @Autowired
//    private UserRepository userRepo;
//
//    @Autowired
//    private ProductRepository productRepo;
//
//    @Autowired
//    private RentalOrderRepository rentalOrderRepo;
//
//    @Autowired
//    private RentalOrderItemRepository rentalOrderItemRepo;
//
//    @Override
//    public ResponseEntity<String> placeRentalOrder(RentalOrderRequest request) {
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            return ResponseEntity.badRequest().body("Cart is empty");
//        }
//
//        BigDecimal totalCost = cartItems.stream()
//                .map(CartItem::getTotalPrice)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setRentalDate(LocalDate.now());
//        order.setReturnDate(request.getReturnDate());
//        order.setTotalCost(totalCost);
//        order.setStatus("PENDING");
//
//        rentalOrderRepo.save(order);
//
//        for (CartItem item : cartItems) {
//            RentalOrderItem orderItem = new RentalOrderItem();
//            orderItem.setRentalOrder(order);
//            orderItem.setProduct(item.getProduct());
//            orderItem.setQuantity(item.getQuantity());
//            orderItem.setRentalPrice(item.getTotalPrice());
//            rentalOrderItemRepo.save(orderItem);
//
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//        }
//
//        cartItemRepo.deleteByUser(user);
//
//        return new ResponseEntity<>("Rental order placed successfully", HttpStatus.CREATED);
//    }
//}


 package com.rental.serviceimpl;

import com.rental.dto.RentalOrderRequest;
import com.rental.dto.RentalOrderDTO;
import com.rental.entity.*;
import com.rental.repository.*;
import com.rental.service.DeliveryAddressService; // Import the DeliveryAddressService
import com.rental.service.RentalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional; // For transactional operations

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementation of the RentalService.
 * Handles placing orders, retrieving, updating status, assigning drivers, and processing returns.
 */
@Service
public class RentalServiceImpl implements RentalService {

    @Autowired
    private CartItemRepository cartItemRepo;

    @Autowired
    private UserRepository userRepo;

    @Autowired
    private ProductRepository productRepo;

    @Autowired
    private RentalOrderRepository rentalOrderRepo;

    @Autowired
    private RentalOrderItemRepository rentalOrderItemRepo;

    @Autowired
    private DeliveryAddressRepository deliveryAddressRepo; // Inject DeliveryAddressRepository

    @Autowired
    private DeliveryAddressService deliveryAddressService; // Inject DeliveryAddressService for deliverability check

    @Autowired
    private DriverRepository driverRepo; // Inject DriverRepository

    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10); // 10% of daily rental price per day late

    @Override
    @Transactional // Ensures atomicity of the order placement process
    public ResponseEntity<String> placeRentalOrder(RentalOrderRequest request) {
        List<CartItem> cartItems;
        User user = null;
        String sessionId = null;

        // Determine if it's a user or guest order
        if (request.getUserId() != null) {
            user = userRepo.findById(request.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
            cartItems = cartItemRepo.findByUser(user);
        } else if (request.getSessionId() != null && !request.getSessionId().isEmpty()) {
            sessionId = request.getSessionId();
            cartItems = cartItemRepo.findBySessionId(sessionId);
        } else {
            return ResponseEntity.badRequest().body("Either userId or sessionId must be provided.");
        }

        if (cartItems.isEmpty()) {
            return ResponseEntity.badRequest().body("Cart is empty. Cannot place an order.");
        }

        // Validate delivery address and deliverability
        DeliveryAddress deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
                .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));

        if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected delivery address is outside the delivery range of any store.");
        }

        // Check product availability and subtract from stock
        BigDecimal totalCost = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            if (product.getAvailableQuantity() < item.getQuantity()) {
                throw new RuntimeException("Insufficient stock for product: " + product.getName() + ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
            }
            totalCost = totalCost.add(item.getTotalPrice());
        }

        // Create RentalOrder
        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setSessionId(sessionId);
        order.setDeliveryAddress(deliveryAddress);
        order.setRentalDate(request.getRentalDate());
        order.setReturnDate(request.getReturnDate());
        order.setTotalCost(totalCost);
        order.setStatus("PENDING"); // Initial status

        // If a driverId is provided in the request, try to assign immediately
        if (request.getDriverId() != null) {
            Driver driver = driverRepo.findById(request.getDriverId())
                    .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + request.getDriverId()));
            if (!isDriverAvailable(driver, request.getRentalDate(), request.getReturnDate())) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver is not available for the requested rental period.");
            }
            order.setDriver(driver);
        }

        rentalOrderRepo.save(order);

        // Create RentalOrderItems and update product quantities
        for (CartItem item : cartItems) {
            RentalOrderItem orderItem = new RentalOrderItem();
            orderItem.setRentalOrder(order);
            orderItem.setProduct(item.getProduct());
            orderItem.setQuantity(item.getQuantity());
            orderItem.setRentalPrice(item.getTotalPrice()); // This is the total price for this item in the cart

            rentalOrderItemRepo.save(orderItem);

            // Update product available quantity
            Product product = item.getProduct();
            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
            productRepo.save(product);
        }

        // Clear cart after successful order placement
        if (user != null) {
            cartItemRepo.deleteByUser(user);
        } else {
            cartItemRepo.deleteBySessionId(sessionId);
        }

        return new ResponseEntity<>("Rental order placed successfully with ID: " + order.getId(), HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
        return rentalOrderRepo.findById(orderId)
                .map(this::mapEntityToDto)
                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @Override
    public ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
        List<RentalOrder> orders = rentalOrderRepo.findByUser(user);
        List<RentalOrderDTO> dtos = orders.stream()
                .map(this::mapEntityToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @Override
    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, Long driverId) {

        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(cb.lower(root.get("status")), status.toLowerCase()));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("user").get("id"), userId));
            }
            if (driverId != null) {
                predicates.add(cb.equal(root.get("driver").get("id"), driverId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<RentalOrder> rentalOrderPage = rentalOrderRepo.findAll(spec, pageable);

        Map<String, Object> response = new HashMap<>();
        response.put("orders", rentalOrderPage.getContent().stream()
                .map(this::mapEntityToDto)
                .collect(Collectors.toList()));
        response.put("currentPage", rentalOrderPage.getNumber());
        response.put("totalItems", rentalOrderPage.getTotalElements());
        response.put("totalPages", rentalOrderPage.getTotalPages());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }


    @Override
    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        // Basic status validation (can be extended with a state machine)
        List<String> validStatuses = List.of("PENDING", "CONFIRMED", "SHIPPED", "DELIVERED", "RETURNED", "CANCELLED", "OVERDUE");
        if (!validStatuses.contains(newStatus.toUpperCase())) {
            return ResponseEntity.badRequest().body("Invalid status: " + newStatus);
        }

        order.setStatus(newStatus.toUpperCase());
        rentalOrderRepo.save(order);
        return ResponseEntity.ok("Rental order status updated to " + newStatus);
    }

    @Override
    @Transactional
    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if (order.getDriver() != null) {
            return ResponseEntity.badRequest().body("Driver already assigned to this order.");
        }

        Driver driver = driverRepo.findById(driverId)
                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));

        // Check driver's availability for the entire rental period
        if (!isDriverAvailable(driver, order.getRentalDate(), order.getReturnDate())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver is not available for the rental period (" +
                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
        }

        order.setDriver(driver);
        // Optionally update status to "CONFIRMED" or "ASSIGNED"
        if ("PENDING".equals(order.getStatus())) {
            order.setStatus("CONFIRMED");
        }
        rentalOrderRepo.save(order);
        return ResponseEntity.ok("Driver " + driver.getFirstName() + " assigned to order " + orderId + " successfully.");
    }


    @Override
    @Transactional // Ensure atomicity of the return process
    public ResponseEntity<String> returnRentalOrder(Long orderId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if ("RETURNED".equals(order.getStatus())) {
            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
        }

        if ("CANCELLED".equals(order.getStatus())) {
            return ResponseEntity.badRequest().body("Cannot return a cancelled order " + orderId + ".");
        }

        order.setActualReturnDate(LocalDate.now());

        // Calculate late fees
        BigDecimal lateFee = calculateLateFee(order);
        order.setLateFee(lateFee);

        order.setStatus("RETURNED");
        rentalOrderRepo.save(order);

        // Return products to available quantity
        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
        for (RentalOrderItem item : orderItems) {
            Product product = item.getProduct();
            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
            productRepo.save(product);
        }

        String responseMessage = "Rental order " + orderId + " returned successfully.";
        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
            responseMessage += " A late fee of $" + lateFee + " has been applied.";
        }
        return ResponseEntity.ok(responseMessage);
    }

    @Override
    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if (damageReport != null) {
            order.setDamageReport(damageReport);
        }
        if (lateFee != null) {
            order.setLateFee(lateFee);
        }
        if (feedback != null) {
            order.setFeedback(feedback);
        }

        rentalOrderRepo.save(order);
        return ResponseEntity.ok("Rental order details updated successfully.");
    }

    /**
     * Helper method to calculate late fees.
     * Calculates based on days between scheduled return date and actual return date.
     * Late fee is a percentage of the total original rental cost per late day.
     * @param order The RentalOrder entity.
     * @return The calculated late fee.
     */
    private BigDecimal calculateLateFee(RentalOrder order) {
        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
            return BigDecimal.ZERO; // Not late or returned early
        }

        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
        if (daysLate <= 0) {
            return BigDecimal.ZERO;
        }

        // Assuming totalCost is the total for the entire rental period.
        // For per-day late fee, we need the daily rental cost.
        // If daily price is not stored in order items, we'll approximate:
        // totalCost / (number of rental days) * LATE_FEE_PER_DAY_PERCENTAGE * daysLate
        long rentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate());
        rentalDays = rentalDays > 0 ? rentalDays : 1; // Ensure at least 1 day to avoid division by zero

        BigDecimal dailyRentalCost = order.getTotalCost().divide(BigDecimal.valueOf(rentalDays), BigDecimal.ROUND_HALF_UP);
        BigDecimal feePerDay = dailyRentalCost.multiply(LATE_FEE_PER_DAY_PERCENTAGE);

        return feePerDay.multiply(BigDecimal.valueOf(daysLate));
    }


    /**
     * Helper method to check if a driver is available for a given date range.
     * A driver is available if the range does not overlap with any of their
     * unavailability periods.
     * @param driver The driver entity.
     * @param fromDate The start date of the period.
     * @param toDate The end date of the period.
     * @return True if the driver is available, false otherwise.
     */
    private boolean isDriverAvailable(Driver driver, LocalDate fromDate, LocalDate toDate) {
        if (driver.getDriverUnavailabilities() == null || driver.getDriverUnavailabilities().isEmpty()) {
            return true; // No unavailability recorded, so assumed available
        }

        for (DriverUnavailability unavail : driver.getDriverUnavailabilities()) {
            // Check for overlap:
            // (start1 <= end2) && (end1 >= start2)
            if (!(fromDate.isAfter(unavail.getUnavailableTo()) || toDate.isBefore(unavail.getUnavailableFrom()))) {
                // There is an overlap, driver is unavailable
                return false;
            }
        }
        return true; // No overlaps found, driver is available
    }

    /**
     * Maps a RentalOrder entity to a RentalOrderDTO.
     * @param rentalOrder The RentalOrder entity.
     * @return A RentalOrderDTO.
     */
    private RentalOrderDTO mapEntityToDto(RentalOrder rentalOrder) {
        RentalOrderDTO dto = new RentalOrderDTO();
        dto.setId(rentalOrder.getId());
        dto.setUserId(rentalOrder.getUser() != null ? rentalOrder.getUser().getId() : null);
        dto.setSessionId(rentalOrder.getSessionId());
        dto.setDeliveryAddressId(rentalOrder.getDeliveryAddress() != null ? rentalOrder.getDeliveryAddress().getId() : null);
        dto.setDriverId(rentalOrder.getDriver() != null ? rentalOrder.getDriver().getId() : null);
        dto.setRentalDate(rentalOrder.getRentalDate());
        dto.setReturnDate(rentalOrder.getReturnDate());
        dto.setActualReturnDate(rentalOrder.getActualReturnDate());
        dto.setTotalCost(rentalOrder.getTotalCost());
        dto.setStatus(rentalOrder.getStatus());
        dto.setDamageReport(rentalOrder.getDamageReport());
        dto.setLateFee(rentalOrder.getLateFee());
        dto.setFeedback(rentalOrder.getFeedback());

        // Map order items
        if (rentalOrder.getRentalOrderItems() != null) {
            dto.setOrderItems(rentalOrder.getRentalOrderItems().stream()
                    .map(item -> new RentalOrderDTO.OrderItemDTO(item.getProduct().getId(), item.getQuantity(), item.getRentalPrice()))
                    .collect(Collectors.toList()));
        } else {
            // Lazy loading might cause this if not fetched. If this happens often, consider EAGER or a specific fetch join in repository.
            // For now, if getRentalOrderItems() returns null, try to fetch them if needed
            List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(rentalOrder);
             dto.setOrderItems(items.stream()
                    .map(item -> new RentalOrderDTO.OrderItemDTO(item.getProduct().getId(), item.getQuantity(), item.getRentalPrice()))
                    .collect(Collectors.toList()));
        }

        return dto;
    }
}