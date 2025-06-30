//package com.rental.serviceimpl;
//
//import com.rental.dto.PaymentConfirmationRequest;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.DriverNotAvailableException;
//import com.rental.globalexception.InsufficientStockException;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.PaymentGatewayService;
//import com.rental.service.RentalService;
//import jakarta.persistence.criteria.Predicate;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.domain.Sort;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.temporal.ChronoUnit;
//import java.util.ArrayList;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.stream.Collectors;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    // Inject the weekly rental rate from application.properties
//    @Value("${rental.rate.weekly}")
//    private BigDecimal weeklyRentalRate;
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
//    @Autowired
//    private DeliveryAddressRepository deliveryAddressRepo;
//
//    @Autowired
//    private DeliveryAddressService deliveryAddressService;
//
//    @Autowired
//    private DriverRepository driverRepo;
//
//    @Autowired
//    private DriverUnavailabilityRepository driverUnavailabilityRepo;
//
//    @Autowired
//    private DriverAvailabilityRepository driverAvailabilityRepo;
//    
//    @Autowired
//    private PaymentGatewayService paymentGatewayService;
//
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final BigDecimal DELIVERY_CHARGE = BigDecimal.valueOf(25.00);
//
//    /**
//     * Initiates a rental order by creating a DRAFT order based on the user's cart.
//     * This is the first step before payment.
//     * @param request The rental order request DTO.
//     * @return A ResponseEntity with the order ID and total amount, or an error.
//     */
//    @Override
//    @Transactional
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
//        List<CartItem> cartItems;
//        User user = null;
//        String sessionId = null;
//
//        if (request.getUserId() != null) {
//            user = userRepo.findById(request.getUserId())
//                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
//            cartItems = cartItemRepo.findByUser(user);
//        } else if (request.getSessionId() != null && !request.getSessionId().isEmpty()) {
//            sessionId = request.getSessionId();
//            cartItems = cartItemRepo.findBySessionId(sessionId);
//        } else {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Either userId or sessionId must be provided to initiate an order.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        if (cartItems.isEmpty()) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        // 1. Validate rental dates
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//            request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(LocalDate.now())) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        // 2. Check stock availability for all items in the cart
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
//                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
//            }
//        }
//
//        // 3. Calculate total cost based on the new weekly rate logic
//        BigDecimal totalCost = BigDecimal.ZERO;
//        DeliveryAddress deliveryAddress = null;
//        
//        // Calculate rental duration in days, including the start and end date
//        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        
//        // Calculate the number of rental weeks by rounding up
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7);
//
//        for (CartItem item : cartItems) {
//            // Use the injected weekly rate, which is the same for all products
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()))
//                    .multiply(BigDecimal.valueOf(rentalWeeks));
//            totalCost = totalCost.add(itemPrice);
//        }
//
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Delivery address ID is required for home delivery.");
//                return ResponseEntity.badRequest().body(errorResponse);
//            }
//            deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            // Check if address is within the deliverable zone
//            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//            totalCost = totalCost.add(DELIVERY_CHARGE); // Add delivery charge
//        }
//        
//        // 4. Create the DRAFT RentalOrder
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setSessionId(sessionId);
//        order.setDeliveryAddress(deliveryAddress);
//        order.setRentalDate(request.getRentalDate());
//        order.setReturnDate(request.getReturnDate());
//        order.setTotalCost(totalCost.setScale(2, RoundingMode.HALF_UP));
//        order.setDeliveryStatus(RentalStatus.DRAFT);
//        order.setDeliveryOption(request.getDeliveryOption());
//
//        rentalOrderRepo.save(order);
//
//        Map<String, Object> response = new HashMap<>();
//        response.put("orderId", order.getId());
//        response.put("totalAmount", order.getTotalCost());
//        response.put("message", "Rental order initiated successfully. Please proceed to payment.");
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//
//    /**
//     * Confirms a DRAFT rental order by processing payment and finalizing the order.
//     * @param orderId The ID of the order to confirm.
//     * @param paymentRequest The payment confirmation details from the client.
//     * @return A ResponseEntity with a success or failure message.
//     */
//    @Override
//    @Transactional
//    public ResponseEntity<String> confirmRentalOrder(Long orderId, PaymentConfirmationRequest paymentRequest) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        // Ensure the order is in a DRAFT state before processing confirmation
//        if (order.getDeliveryStatus() != RentalStatus.DRAFT) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Order is not in DRAFT status. Current status: " + order.getDeliveryStatus());
//        }
//
//        // Use the simulated payment gateway service to process the payment
//        boolean paymentSuccessful = paymentGatewayService.processPayment(order.getId(), order.getTotalCost(),
//                paymentRequest.getTransactionId(), paymentRequest.getPaymentToken());
//
//        if (!paymentSuccessful) {
//            order.setDeliveryStatus(RentalStatus.PAYMENT_FAILED);
//            rentalOrderRepo.save(order);
//            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body("Payment failed. Please check your card details and try again.");
//        }
//
//        // Payment is confirmed, proceed to finalize the order.
//        // Retrieve cart items and move them to rental order items.
//        List<CartItem> cartItems;
//        if (order.getUser() != null) {
//            cartItems = cartItemRepo.findByUser(order.getUser());
//        } else if (order.getSessionId() != null) {
//            cartItems = cartItemRepo.findBySessionId(order.getSessionId());
//        } else {
//            throw new RuntimeException("Order has no associated user or session ID. Cannot confirm order items.");
//        }
//
//        // Decrement product quantities and create RentalOrderItems
//        for (CartItem item : cartItems) {
//            Product product = productRepo.findById(item.getProduct().getId())
//                    .orElseThrow(() -> new RuntimeException("Product not found."));
//
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                // This is a critical check. If stock is insufficient after payment, it's a race condition.
//                // Revert transaction and inform.
//                throw new InsufficientStockException("Critical stock shortage for product: " + product.getName() + ". Manual intervention/refund required.");
//            }
//
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//
//            RentalOrderItem orderItem = new RentalOrderItem();
//            orderItem.setRentalOrder(order);
//            orderItem.setProduct(product);
//            orderItem.setQuantity(item.getQuantity());
//            
//            // Recalculate rental price based on the new weekly rate logic
//            long rentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//            long rentalWeeks = (long) Math.ceil((double) rentalDays / 7);
//            
//            // Use the injected weekly rate, which is the same for all products
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()))
//                    .multiply(BigDecimal.valueOf(rentalWeeks));
//            
//            orderItem.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//            rentalOrderItemRepo.save(orderItem);
//        }
//
//        // Clear the cart items after order is confirmed
//        if (order.getUser() != null) {
//            cartItemRepo.deleteByUser(order.getUser());
//        } else if (order.getSessionId() != null) {
//            cartItemRepo.deleteBySessionId(order.getSessionId());
//        }
//
//        // Handle driver assignment for home delivery
//        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            try {
//                // Attempt to automatically assign a driver
//                assignAvailableDriverAutomatically(order);
//                // If successful, status is CONFIRMED and driver is assigned
//                order.setDeliveryStatus(RentalStatus.CONFIRMED);
//                rentalOrderRepo.save(order);
//                return new ResponseEntity<>("Rental order placed and confirmed successfully. Driver assigned. Order ID: " + order.getId(), HttpStatus.CREATED);
//            } catch (DriverNotAvailableException e) {
//                // If no driver is available, change status to PENDING_DISPATCH
//                order.setDeliveryStatus(RentalStatus.PENDING_DISPATCH);
//                rentalOrderRepo.save(order);
//                return new ResponseEntity<>("Rental order placed and payment confirmed, but no driver could be automatically assigned. Order ID: " + order.getId() + ". Status: PENDING_DISPATCH.", HttpStatus.ACCEPTED);
//            }
//        } else {
//            // For STORE_PICKUP, no driver is needed, so confirm immediately.
//            order.setDeliveryStatus(RentalStatus.CONFIRMED);
//            rentalOrderRepo.save(order);
//            return new ResponseEntity<>("Rental order placed and confirmed for store pickup. Order ID: " + order.getId(), HttpStatus.CREATED);
//        }
//    }
//
//    /**
//     * Finds and assigns an available driver to a HOME_DELIVERY order.
//     * This method is transactional and designed to be called after payment confirmation.
//     *
//     * @param order The rental order to assign a driver to.
//     * @throws DriverNotAvailableException if no driver is available for the specified dates.
//     */
//    private void assignAvailableDriverAutomatically(RentalOrder order) {
//        LocalDate rentalDate = order.getRentalDate();
//        LocalDate returnDate = order.getReturnDate();
//        
//        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(rentalDate, returnDate);
//
//        if (availableDrivers.isEmpty()) {
//            throw new DriverNotAvailableException("No available drivers found for the period: " + rentalDate + " to " + returnDate);
//        }
//
//        // For this simple example, we'll pick the first available driver.
//        // In a real-time system, you'd use a more sophisticated algorithm (e.g., nearest driver by location, etc.).
//        Driver assignedDriver = availableDrivers.get(0);
//        order.setDriver(assignedDriver);
//        rentalOrderRepo.save(order);
//
//        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
//    }
//    
//    /**
//     * Manually assigns a driver to a HOME_DELIVERY order.
//     * This is useful for `PENDING_DISPATCH` orders.
//     * @param orderId The ID of the order.
//     * @param driverId The ID of the driver to assign.
//     * @return A ResponseEntity with a success message or an error.
//     */
//    @Override
//    @Transactional
//    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
//            return ResponseEntity.badRequest().body("Driver assignment is only applicable for HOME_DELIVERY orders.");
//        }
//
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//
//        // Check driver's availability using the custom query
//        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(order.getRentalDate(), order.getReturnDate());
//        if (!availableDrivers.contains(driver)) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
//                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
//        }
//
//        order.setDriver(driver);
//        // If the order was PENDING_DISPATCH, it can now be confirmed/shipped
//        if (order.getDeliveryStatus() == RentalStatus.PENDING_DISPATCH) {
//            order.setDeliveryStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Driver " + driver.getFirstName() + " (ID: " + driverId + ") assigned to order " + orderId + " successfully.");
//    }
//
//    /**
//     * Gets a rental order by its ID.
//     * @param orderId The ID of the order.
//     * @return A ResponseEntity with the RentalOrderDTO or NOT_FOUND.
//     */
//    @Override
//    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .map(this::mapEntityToDto)
//                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK))
//                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
//    }
//
//    /**
//     * Gets all rental orders for a specific user.
//     * @param userId The ID of the user.
//     * @return A ResponseEntity with a list of RentalOrderDTOs.
//     */
//    @Override
//    public ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
//        List<RentalOrder> orders = rentalOrderRepo.findByUser(user);
//        List<RentalOrderDTO> dtos = orders.stream()
//                .map(this::mapEntityToDto)
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(dtos);
//    }
//
//    /**
//     * Gets all rental orders with pagination, sorting, and filtering.
//     * @param page Page number.
//     * @param size Page size.
//     * @param sortBy Field to sort by.
//     * @param direction Sort direction (asc/desc).
//     * @param status Filter by delivery status.
//     * @param userId Filter by user ID.
//     * @param driverId Filter by driver ID.
//     * @param rentalDate Filter orders starting on or after this date.
//     * @param returnDate Filter orders returning on or before this date.
//     * @return A map containing a list of orders and pagination metadata.
//     */
//    @Override
//    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate) {
//
//        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
//        Pageable pageable = PageRequest.of(page, size, sort);
//
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//
//            if (status != null && !status.isEmpty()) {
//                predicates.add(cb.equal(root.get("deliveryStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            if (userId != null) {
//                predicates.add(cb.equal(root.get("user").get("id"), userId));
//            }
//            if (driverId != null) {
//                predicates.add(cb.equal(root.get("driver").get("id"), driverId));
//            }
//            if (rentalDate != null) {
//                predicates.add(cb.greaterThanOrEqualTo(root.get("rentalDate"), rentalDate));
//            }
//            if (returnDate != null) {
//                predicates.add(cb.lessThanOrEqualTo(root.get("returnDate"), returnDate));
//            }
//
//            return cb.and(predicates.toArray(new Predicate[0]));
//        };
//
//        Page<RentalOrder> rentalOrderPage = rentalOrderRepo.findAll(spec, pageable);
//
//        Map<String, Object> response = new HashMap<>();
//        response.put("orders", rentalOrderPage.getContent().stream()
//                .map(this::mapEntityToDto)
//                .collect(Collectors.toList()));
//        response.put("currentPage", rentalOrderPage.getNumber());
//        response.put("totalItems", rentalOrderPage.getTotalElements());
//        response.put("totalPages", rentalOrderPage.getTotalPages());
//
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//
//    /**
//     * Updates the status of a rental order.
//     * @param orderId The ID of the order.
//     * @param newStatus The new status.
//     * @return A ResponseEntity with a success or error.
//     */
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        try {
//            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
//            order.setDeliveryStatus(status);
//            rentalOrderRepo.save(order);
//            return ResponseEntity.ok("Rental order status updated to " + newStatus);
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body("Invalid status: " + newStatus + ". Valid statuses are: " +
//                    java.util.Arrays.toString(RentalStatus.values()));
//        }
//    }
//
//    /**
//     * Handles the return process of a rental order.
//     * @param orderId The ID of the order to return.
//     * @return A ResponseEntity with a success message and late fee details.
//     */
//    @Override
//    @Transactional
//    public ResponseEntity<String> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (order.getDeliveryStatus() == RentalStatus.RETURNED) {
//            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
//        }
//
//        order.setActualReturnDate(LocalDate.now());
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        order.setDeliveryStatus(RentalStatus.RETURNED);
//        rentalOrderRepo.save(order);
//
//        // Return the items to stock
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
//            productRepo.save(product);
//        }
//
//        String responseMessage = "Rental order " + orderId + " returned successfully.";
//        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
//            responseMessage += " A late fee of $" + lateFee.setScale(2, RoundingMode.HALF_UP) + " has been applied.";
//        }
//        return ResponseEntity.ok(responseMessage);
//    }
//    
//    /**
//     * Updates optional rental details like damage report and feedback.
//     * @param orderId The ID of the order.
//     * @param damageReport The damage report.
//     * @param lateFee The late fee.
//     * @param feedback The feedback.
//     * @return A ResponseEntity with a success message.
//     */
//    @Override
//    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (damageReport != null) {
//            order.setDamageReport(damageReport);
//        }
//        if (lateFee != null) {
//            order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (feedback != null) {
//            order.setFeedback(feedback);
//        }
//
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Rental order details updated successfully for order " + orderId + ".");
//    }
//
//    /**
//     * Helper method to calculate late fees.
//     * @param order The rental order.
//     * @return The calculated late fee.
//     */
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) {
//            return BigDecimal.ZERO;
//        }
//
//        // Calculate the number of weeks late, rounding up
//        long weeksLate = (long) Math.ceil((double) daysLate / 7);
//
//        // The penalty is based on the weekly rental rate
//        // We'll calculate the base weekly cost of the order based on total items
//        // This is a simplified calculation; you might want to retrieve the cart items again to be precise
//        BigDecimal baseWeeklyCostPerItem = weeklyRentalRate; // Use the injected rate
//
//        BigDecimal totalBaseWeeklyCost = BigDecimal.ZERO;
//        for (RentalOrderItem item : rentalOrderItemRepo.findByRentalOrder(order)) {
//            totalBaseWeeklyCost = totalBaseWeeklyCost.add(
//                baseWeeklyCostPerItem.multiply(BigDecimal.valueOf(item.getQuantity()))
//            );
//        }
//        
//        // Use a more appropriate late fee calculation
//        // For example, 10% of the weekly rate per day late or a fixed amount.
//        // Let's calculate it as the total base weekly cost of all items * number of weeks late.
//        return totalBaseWeeklyCost.multiply(BigDecimal.valueOf(weeksLate)).setScale(2, RoundingMode.HALF_UP);
//    }
//
//    /**
//     * Helper method to map a RentalOrder entity to a DTO.
//     * @param rentalOrder The entity to map.
//     * @return The mapped DTO.
//     */
//    private RentalOrderDTO mapEntityToDto(RentalOrder rentalOrder) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(rentalOrder.getId());
//        dto.setUserId(rentalOrder.getUser() != null ? rentalOrder.getUser().getId() : null);
//        dto.setSessionId(rentalOrder.getSessionId());
//        dto.setDeliveryAddressId(rentalOrder.getDeliveryAddress() != null ? rentalOrder.getDeliveryAddress().getId() : null);
//        dto.setDriverId(rentalOrder.getDriver() != null ? rentalOrder.getDriver().getId() : null);
//        dto.setRentalDate(rentalOrder.getRentalDate());
//        dto.setReturnDate(rentalOrder.getReturnDate());
//        dto.setActualReturnDate(rentalOrder.getActualReturnDate());
//        dto.setDeliveryOption(rentalOrder.getDeliveryOption());
//        dto.setTotalCost(rentalOrder.getTotalCost());
//        dto.setDeliveryStatus(rentalOrder.getDeliveryStatus());
//        dto.setDamageReport(rentalOrder.getDamageReport());
//        dto.setLateFee(rentalOrder.getLateFee());
//        dto.setFeedback(rentalOrder.getFeedback());
//
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(rentalOrder);
//        dto.setOrderItems(items.stream()
//                .map(item -> new RentalOrderDTO.OrderItemDTO(
//                        item.getProduct().getId(),
//                        item.getQuantity(),
//                        item.getRentalPrice()
//                ))
//                .collect(Collectors.toList()));
//
//        return dto;
//    }
//}


package com.rental.serviceimpl;

import com.rental.dto.PaymentConfirmationRequest;
import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.entity.*;
import com.rental.enums.DeliveryOption;
import com.rental.enums.RentalStatus;
import com.rental.globalexception.DriverNotAvailableException;
import com.rental.globalexception.InsufficientStockException;
import com.rental.repository.*;
import com.rental.service.DeliveryAddressService;
import com.rental.service.PaymentGatewayService;
import com.rental.service.RentalService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RentalServiceImpl implements RentalService {

    // Inject the weekly rental rate from application.properties
    @Value("${rental.rate.weekly}")
    private BigDecimal weeklyRentalRate;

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
    private DeliveryAddressRepository deliveryAddressRepo;

    @Autowired
    private DeliveryAddressService deliveryAddressService;

    @Autowired
    private DriverRepository driverRepo;

    @Autowired
    private DriverUnavailabilityRepository driverUnavailabilityRepo;

    @Autowired
    private DriverAvailabilityRepository driverAvailabilityRepo;
    
    @Autowired
    private PaymentGatewayService paymentGatewayService;

    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
    private static final BigDecimal DELIVERY_CHARGE = BigDecimal.valueOf(25.00);

    /**
     * Initiates a rental order by creating a DRAFT order based on the user's cart.
     * This is the first step before payment.
     * @param request The rental order request DTO.
     * @return A ResponseEntity with the order ID and total amount, or an error.
     */
    @Override
    @Transactional
    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
        List<CartItem> cartItems;
        User user = null;
        String sessionId = null;

        if (request.getUserId() != null) {
            user = userRepo.findById(request.getUserId())
                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
            cartItems = cartItemRepo.findByUser(user);
        } else if (request.getSessionId() != null && !request.getSessionId().isEmpty()) {
            sessionId = request.getSessionId();
            cartItems = cartItemRepo.findBySessionId(sessionId);
        } else {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Either userId or sessionId must be provided to initiate an order.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        if (cartItems.isEmpty()) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        // 1. Validate rental dates
        if (request.getRentalDate() == null || request.getReturnDate() == null ||
            request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(LocalDate.now())) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        // 2. Check stock availability for all items in the cart
        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            if (product.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
            }
        }

        // 3. Calculate total cost based on the new weekly rate logic
        BigDecimal totalCost = BigDecimal.ZERO;
        DeliveryAddress deliveryAddress = null;
        
        // Calculate rental duration in days, including the start and end date
        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
        
        // Calculate the number of rental weeks by rounding up
        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7);

        for (CartItem item : cartItems) {
            // Use the injected weekly rate, which is the same for all products
            BigDecimal itemPrice = weeklyRentalRate
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .multiply(BigDecimal.valueOf(rentalWeeks));
            totalCost = totalCost.add(itemPrice);
        }

        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            if (request.getDeliveryAddressId() == null) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Delivery address ID is required for home delivery.");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));

            // CHECK DELIVERY ADDRESS AGAINST THE DELIVERY SERVICE LOGIC
            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }
            totalCost = totalCost.add(DELIVERY_CHARGE); // Add delivery charge
        }
        
        // 4. Create the DRAFT RentalOrder
        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setSessionId(sessionId);
        order.setDeliveryAddress(deliveryAddress);
        order.setRentalDate(request.getRentalDate());
        order.setReturnDate(request.getReturnDate());
        order.setTotalCost(totalCost.setScale(2, RoundingMode.HALF_UP));
        order.setDeliveryStatus(RentalStatus.DRAFT);
        order.setDeliveryOption(request.getDeliveryOption());

        rentalOrderRepo.save(order);

        Map<String, Object> response = new HashMap<>();
        response.put("orderId", order.getId());
        response.put("totalAmount", order.getTotalCost());
        response.put("message", "Rental order initiated successfully. Please proceed to payment.");
        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    /**
     * Confirms a DRAFT rental order by processing payment and finalizing the order.
     * @param orderId The ID of the order to confirm.
     * @param paymentRequest The payment confirmation details from the client.
     * @return A ResponseEntity with a success or failure message.
     */
    @Override
    @Transactional
    public ResponseEntity<String> confirmRentalOrder(Long orderId, PaymentConfirmationRequest paymentRequest) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        // Ensure the order is in a DRAFT state before processing confirmation
        if (order.getDeliveryStatus() != RentalStatus.DRAFT) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Order is not in DRAFT status. Current status: " + order.getDeliveryStatus());
        }

        // Use the simulated payment gateway service to process the payment
        boolean paymentSuccessful = paymentGatewayService.processPayment(order.getId(), order.getTotalCost(),
                paymentRequest.getTransactionId(), paymentRequest.getPaymentToken());

        if (!paymentSuccessful) {
            order.setDeliveryStatus(RentalStatus.PAYMENT_FAILED);
            rentalOrderRepo.save(order);
            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body("Payment failed. Please check your card details and try again.");
        }

        // Payment is confirmed, proceed to finalize the order.
        // Retrieve cart items and move them to rental order items.
        List<CartItem> cartItems;
        if (order.getUser() != null) {
            cartItems = cartItemRepo.findByUser(order.getUser());
        } else if (order.getSessionId() != null) {
            cartItems = cartItemRepo.findBySessionId(order.getSessionId());
        } else {
            throw new RuntimeException("Order has no associated user or session ID. Cannot confirm order items.");
        }

        // Decrement product quantities and create RentalOrderItems
        for (CartItem item : cartItems) {
            Product product = productRepo.findById(item.getProduct().getId())
                    .orElseThrow(() -> new RuntimeException("Product not found."));

            if (product.getAvailableQuantity() < item.getQuantity()) {
                // This is a critical check. If stock is insufficient after payment, it's a race condition.
                // Revert transaction and inform.
                throw new InsufficientStockException("Critical stock shortage for product: " + product.getName() + ". Manual intervention/refund required.");
            }

            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
            productRepo.save(product);

            RentalOrderItem orderItem = new RentalOrderItem();
            orderItem.setRentalOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(item.getQuantity());
            
            // Recalculate rental price based on the new weekly rate logic
            long rentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
            long rentalWeeks = (long) Math.ceil((double) rentalDays / 7);
            
            // Use the injected weekly rate, which is the same for all products
            BigDecimal itemPrice = weeklyRentalRate
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .multiply(BigDecimal.valueOf(rentalWeeks));
            
            orderItem.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
            rentalOrderItemRepo.save(orderItem);
        }

        // Clear the cart items after order is confirmed
        if (order.getUser() != null) {
            cartItemRepo.deleteByUser(order.getUser());
        } else if (order.getSessionId() != null) {
            cartItemRepo.deleteBySessionId(order.getSessionId());
        }

        // Handle driver assignment for home delivery
        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            try {
                // Attempt to automatically assign a driver
                assignAvailableDriverAutomatically(order);
                // If successful, status is CONFIRMED and driver is assigned
                order.setDeliveryStatus(RentalStatus.CONFIRMED);
                rentalOrderRepo.save(order);
                return new ResponseEntity<>("Rental order placed and confirmed successfully. Driver assigned. Order ID: " + order.getId(), HttpStatus.CREATED);
            } catch (DriverNotAvailableException e) {
                // If no driver is available, change status to PENDING_DISPATCH
                order.setDeliveryStatus(RentalStatus.PENDING_DISPATCH);
                rentalOrderRepo.save(order);
                return new ResponseEntity<>("Rental order placed and payment confirmed, but no driver could be automatically assigned. Order ID: " + order.getId() + ". Status: PENDING_DISPATCH.", HttpStatus.ACCEPTED);
            }
        } else {
            // For STORE_PICKUP, no driver is needed, so confirm immediately.
            order.setDeliveryStatus(RentalStatus.CONFIRMED);
            rentalOrderRepo.save(order);
            return new ResponseEntity<>("Rental order placed and confirmed for store pickup. Order ID: " + order.getId(), HttpStatus.CREATED);
        }
    }

    /**
     * Finds and assigns an available driver to a HOME_DELIVERY order.
     * This method is transactional and designed to be called after payment confirmation.
     *
     * @param order The rental order to assign a driver to.
     * @throws DriverNotAvailableException if no driver is available for the specified dates.
     */
    private void assignAvailableDriverAutomatically(RentalOrder order) {
        LocalDate rentalDate = order.getRentalDate();
        LocalDate returnDate = order.getReturnDate();
        
        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(rentalDate, returnDate);

        if (availableDrivers.isEmpty()) {
            throw new DriverNotAvailableException("No available drivers found for the period: " + rentalDate + " to " + returnDate);
        }

        // For this simple example, we'll pick the first available driver.
        // In a real-time system, you'd use a more sophisticated algorithm (e.g., nearest driver by location, etc.).
        Driver assignedDriver = availableDrivers.get(0);
        order.setDriver(assignedDriver);
        rentalOrderRepo.save(order);

        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
    }
    
    /**
     * Manually assigns a driver to a HOME_DELIVERY order.
     * This is useful for `PENDING_DISPATCH` orders.
     * @param orderId The ID of the order.
     * @param driverId The ID of the driver to assign.
     * @return A ResponseEntity with a success message or an error.
     */
    @Override
    @Transactional
    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
            return ResponseEntity.badRequest().body("Driver assignment is only applicable for HOME_DELIVERY orders.");
        }

        Driver driver = driverRepo.findById(driverId)
                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));

        // Check driver's availability using the custom query
        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(order.getRentalDate(), order.getReturnDate());
        if (!availableDrivers.contains(driver)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
        }

        order.setDriver(driver);
        // If the order was PENDING_DISPATCH, it can now be confirmed/shipped
        if (order.getDeliveryStatus() == RentalStatus.PENDING_DISPATCH) {
            order.setDeliveryStatus(RentalStatus.CONFIRMED);
        }
        rentalOrderRepo.save(order);
        return ResponseEntity.ok("Driver " + driver.getFirstName() + " (ID: " + driverId + ") assigned to order " + orderId + " successfully.");
    }

    /**
     * Gets a rental order by its ID.
     * @param orderId The ID of the order.
     * @return A ResponseEntity with the RentalOrderDTO or NOT_FOUND.
     */
    @Override
    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
        return rentalOrderRepo.findById(orderId)
                .map(this::mapEntityToDto)
                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    /**
     * Gets all rental orders for a specific user.
     * @param userId The ID of the user.
     * @return A ResponseEntity with a list of RentalOrderDTOs.
     */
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

    /**
     * Gets all rental orders with pagination, sorting, and filtering.
     * @param page Page number.
     * @param size Page size.
     * @param sortBy Field to sort by.
     * @param direction Sort direction (asc/desc).
     * @param status Filter by delivery status.
     * @param userId Filter by user ID.
     * @param driverId Filter by driver ID.
     * @param rentalDate Filter orders starting on or after this date.
     * @param returnDate Filter orders returning on or before this date.
     * @return A map containing a list of orders and pagination metadata.
     */
    @Override
    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate) {

        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("deliveryStatus"), RentalStatus.valueOf(status.toUpperCase())));
            }
            if (userId != null) {
                predicates.add(cb.equal(root.get("user").get("id"), userId));
            }
            if (driverId != null) {
                predicates.add(cb.equal(root.get("driver").get("id"), driverId));
            }
            if (rentalDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("rentalDate"), rentalDate));
            }
            if (returnDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("returnDate"), returnDate));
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

    /**
     * Updates the status of a rental order.
     * @param orderId The ID of the order.
     * @param newStatus The new status.
     * @return A ResponseEntity with a success or error.
     */
    @Override
    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        try {
            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
            order.setDeliveryStatus(status);
            rentalOrderRepo.save(order);
            return ResponseEntity.ok("Rental order status updated to " + newStatus);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid status: " + newStatus + ". Valid statuses are: " +
                    java.util.Arrays.toString(RentalStatus.values()));
        }
    }

    /**
     * Handles the return process of a rental order.
     * @param orderId The ID of the order to return.
     * @return A ResponseEntity with a success message and late fee details.
     */
    @Override
    @Transactional
    public ResponseEntity<String> returnRentalOrder(Long orderId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if (order.getDeliveryStatus() == RentalStatus.RETURNED) {
            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
        }

        order.setActualReturnDate(LocalDate.now());
        BigDecimal lateFee = calculateLateFee(order);
        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
        order.setDeliveryStatus(RentalStatus.RETURNED);
        rentalOrderRepo.save(order);

        // Return the items to stock
        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
        for (RentalOrderItem item : orderItems) {
            Product product = item.getProduct();
            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
            productRepo.save(product);
        }

        String responseMessage = "Rental order " + orderId + " returned successfully.";
        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
            responseMessage += " A late fee of $" + lateFee.setScale(2, RoundingMode.HALF_UP) + " has been applied.";
        }
        return ResponseEntity.ok(responseMessage);
    }
    
    /**
     * Updates optional rental details like damage report and feedback.
     * @param orderId The ID of the order.
     * @param damageReport The damage report.
     * @param lateFee The late fee.
     * @param feedback The feedback.
     * @return A ResponseEntity with a success message.
     */
    @Override
    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if (damageReport != null) {
            order.setDamageReport(damageReport);
        }
        if (lateFee != null) {
            order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
        }
        if (feedback != null) {
            order.setFeedback(feedback);
        }

        rentalOrderRepo.save(order);
        return ResponseEntity.ok("Rental order details updated successfully for order " + orderId + ".");
    }

    /**
     * Helper method to calculate late fees.
     * @param order The rental order.
     * @return The calculated late fee.
     */
    private BigDecimal calculateLateFee(RentalOrder order) {
        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
            return BigDecimal.ZERO;
        }

        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
        if (daysLate <= 0) {
            return BigDecimal.ZERO;
        }

        // Calculate the number of weeks late, rounding up
        long weeksLate = (long) Math.ceil((double) daysLate / 7);

        // The penalty is based on the weekly rental rate
        BigDecimal baseWeeklyCostPerItem = weeklyRentalRate; // Use the injected rate

        BigDecimal totalBaseWeeklyCost = BigDecimal.ZERO;
        for (RentalOrderItem item : rentalOrderItemRepo.findByRentalOrder(order)) {
            totalBaseWeeklyCost = totalBaseWeeklyCost.add(
                baseWeeklyCostPerItem.multiply(BigDecimal.valueOf(item.getQuantity()))
            );
        }
        
        // Use a more appropriate late fee calculation
        // For example, 10% of the weekly rate per day late or a fixed amount.
        // Let's calculate it as the total base weekly cost of all items * number of weeks late.
        return totalBaseWeeklyCost.multiply(BigDecimal.valueOf(weeksLate)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Helper method to map a RentalOrder entity to a DTO.
     * @param rentalOrder The entity to map.
     * @return The mapped DTO.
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
        dto.setDeliveryOption(rentalOrder.getDeliveryOption());
        dto.setTotalCost(rentalOrder.getTotalCost());
        dto.setDeliveryStatus(rentalOrder.getDeliveryStatus());
        dto.setDamageReport(rentalOrder.getDamageReport());
        dto.setLateFee(rentalOrder.getLateFee());
        dto.setFeedback(rentalOrder.getFeedback());

        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(rentalOrder);
        dto.setOrderItems(items.stream()
                .map(item -> new RentalOrderDTO.OrderItemDTO(
                        item.getProduct().getId(),
                        item.getQuantity(),
                        item.getRentalPrice()
                ))
                .collect(Collectors.toList()));

        return dto;
    }
}