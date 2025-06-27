//package com.rental.serviceimpl;
//
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.entity.*;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.domain.Sort;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import jakarta.persistence.criteria.Predicate;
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
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> placeRentalOrder(RentalOrderRequest request) {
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
//            return ResponseEntity.badRequest().body("Either userId or sessionId must be provided.");
//        }
//
//        if (cartItems.isEmpty()) {
//            return ResponseEntity.badRequest().body("Cart is empty. Cannot place an order.");
//        }
//
//        DeliveryAddress deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//        if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected delivery address is outside the delivery range of any store.");
//        }
//
//        BigDecimal totalCost = BigDecimal.ZERO;
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new RuntimeException("Insufficient stock for product: " + product.getName() + ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
//            }
//            totalCost = totalCost.add(item.getTotalPrice());
//        }
//
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setSessionId(sessionId);
//        order.setDeliveryAddress(deliveryAddress);
//        order.setRentalDate(request.getRentalDate());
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
//
//            rentalOrderItemRepo.save(orderItem);
//
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//        }
//
//        if (user != null) {
//            cartItemRepo.deleteByUser(user);
//        } else {
//            cartItemRepo.deleteBySessionId(sessionId);
//        }
//
//      
//        try {
//            assignAvailableDriverAutomatically(order);
//           
//        } catch (RuntimeException e) {
//
//            System.err.println("Failed to automatically assign driver for order " + order.getId() + ": " + e.getMessage());
//            if ("PENDING".equals(order.getStatus())) { 
//                order.setStatus("PENDING_DISPATCH");
//                rentalOrderRepo.save(order);
//            }
//            return new ResponseEntity<>("Rental order placed successfully but no driver could be automatically assigned. Order ID: " + order.getId(), HttpStatus.ACCEPTED);
//        }
//
//        return new ResponseEntity<>("Rental order placed successfully. Order ID: " + order.getId(), HttpStatus.CREATED);
//    }
//
//    private void assignAvailableDriverAutomatically(RentalOrder order) {
//        LocalDate rentalDate = order.getRentalDate();
//        LocalDate returnDate = order.getReturnDate();
//
//        List<Driver> allDrivers = driverRepo.findByIsActive(true);
//
//        List<Driver> availableDrivers = allDrivers.stream()
//                .filter(driver -> isDriverAvailable(driver, rentalDate, returnDate))
//                .collect(Collectors.toList());
//
//        if (availableDrivers.isEmpty()) {
//            throw new RuntimeException("No available drivers found for the period: " + rentalDate + " to " + returnDate);
//        }
//
//       
//        Driver assignedDriver = availableDrivers.get(0);
//
//        order.setDriver(assignedDriver);
//        order.setStatus("CONFIRMED");
//        rentalOrderRepo.save(order);
//
//        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " assigned to order " + order.getId());
//    }
//    
//    @Override
//    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .map(this::mapEntityToDto)
//                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK))
//                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
//    }
//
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
//    @Override
//    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId) {
//
//        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
//        Pageable pageable = PageRequest.of(page, size, sort);
//
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//
//            if (status != null && !status.isEmpty()) {
//                predicates.add(cb.equal(cb.lower(root.get("status")), status.toLowerCase()));
//            }
//            if (userId != null) {
//                predicates.add(cb.equal(root.get("user").get("id"), userId));
//            }
//            if (driverId != null) {
//                predicates.add(cb.equal(root.get("driver").get("id"), driverId));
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
//
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        List<String> validStatuses = List.of("PENDING", "CONFIRMED", "SHIPPED", "DELIVERED", "RETURNED", "CANCELLED", "OVERDUE", "PENDING_DISPATCH");
//        if (!validStatuses.contains(newStatus.toUpperCase())) {
//            return ResponseEntity.badRequest().body("Invalid status: " + newStatus);
//        }
//
//        order.setStatus(newStatus.toUpperCase());
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Rental order status updated to " + newStatus);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//       
//        if (order.getDriver() != null) {
//            System.out.println("Warning: Driver " + order.getDriver().getId() + " is being reassigned for order " + orderId);
//        }
//
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//
//        if (!isDriverAvailable(driver, order.getRentalDate(), order.getReturnDate())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver is not available for the rental period (" +
//                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
//        }
//
//        order.setDriver(driver);
//        
//        if ("PENDING".equals(order.getStatus()) || "PENDING_DISPATCH".equals(order.getStatus())) {
//            order.setStatus("CONFIRMED");
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Driver " + driver.getFirstName() + " assigned to order " + orderId + " successfully.");
//    }
//
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if ("RETURNED".equals(order.getStatus())) {
//            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
//        }
//
//        if ("CANCELLED".equals(order.getStatus())) {
//            return ResponseEntity.badRequest().body("Cannot return a cancelled order " + orderId + ".");
//        }
//
//        order.setActualReturnDate(LocalDate.now());
//
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee);
//
//        order.setStatus("RETURNED");
//        rentalOrderRepo.save(order);
//
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
//            productRepo.save(product);
//        }
//
//        String responseMessage = "Rental order " + orderId + " returned successfully.";
//        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
//            responseMessage += " A late fee of $" + lateFee + " has been applied.";
//        }
//        return ResponseEntity.ok(responseMessage);
//    }
//
//    @Override
//    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (damageReport != null) {
//            order.setDamageReport(damageReport);
//        }
//        if (lateFee != null) {
//            order.setLateFee(lateFee);
//        }
//        if (feedback != null) {
//            order.setFeedback(feedback);
//        }
//
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Rental order details updated successfully.");
//    }
//
//
//private BigDecimal calculateLateFee(RentalOrder order) {
//    if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//        return BigDecimal.ZERO;
//    }
//
//    long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//    if (daysLate <= 0) {
//        return BigDecimal.ZERO;
//    }
//
//    long rentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate());
//    rentalDays = rentalDays > 0 ? rentalDays : 1;
//
//    BigDecimal dailyRentalCost = order.getTotalCost()
//        .divide(BigDecimal.valueOf(rentalDays), RoundingMode.HALF_UP); 
//
//    BigDecimal feePerDay = dailyRentalCost.multiply(LATE_FEE_PER_DAY_PERCENTAGE);
//
//    return feePerDay.multiply(BigDecimal.valueOf(daysLate));
//}
//
//    private boolean isDriverAvailable(Driver driver, LocalDate fromDate, LocalDate toDate) {
//        if (driver.getDriverUnavailabilities() == null || driver.getDriverUnavailabilities().isEmpty()) {
//            return true;
//        }
//
//        for (DriverUnavailability unavail : driver.getDriverUnavailabilities()) {
//            if (!(fromDate.isAfter(unavail.getUnavailableTo()) || toDate.isBefore(unavail.getUnavailableFrom()))) {
//                return false;
//            }
//        }
//        return true;
//    }
//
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
//        dto.setTotalCost(rentalOrder.getTotalCost());
//        dto.setStatus(rentalOrder.getStatus());
//        dto.setDamageReport(rentalOrder.getDamageReport());
//        dto.setLateFee(rentalOrder.getLateFee());
//        dto.setFeedback(rentalOrder.getFeedback());
//
//       
//        List<RentalOrderItem> items = rentalOrder.getRentalOrderItems();
//        if (items == null || items.isEmpty()) {
//             items = rentalOrderItemRepo.findByRentalOrder(rentalOrder);
//        }
//
//        dto.setOrderItems(items.stream()
//                .map(item -> new RentalOrderDTO.OrderItemDTO(item.getProduct().getId(), item.getQuantity(), item.getRentalPrice()))
//                .collect(Collectors.toList()));
//
//        return dto;
//    }
//}

//
//package com.rental.serviceimpl;
//
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.PaymentConfirmationRequest;
//import com.rental.entity.*;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.RentalService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.domain.Sort;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import jakarta.persistence.criteria.Predicate;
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
//    // You would typically have a dedicated service for payment gateway interactions
//    // @Autowired
//    // private PaymentGatewayService paymentGatewayService;
//
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//
//    /**
//     * Initiates a rental order by validating the cart, delivery address (if applicable), and stock.
//     * Creates a DRAFT order and returns details for payment.
//     * No stock is decremented and no driver is assigned at this stage.
//     *
//     * @param request The rental order request containing user/session ID, delivery address, rental/return dates, and delivery option.
//     * @return ResponseEntity containing orderId and totalAmount for payment, or an error.
//     */
////    @Override
////    @Transactional
////    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
////        List<CartItem> cartItems;
////        User user = null;
////        String sessionId = null;
////
////        // Determine if it's a user or guest order based on provided IDs
////        if (request.getUserId() != null) {
////            user = userRepo.findById(request.getUserId())
////                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
////            cartItems = cartItemRepo.findByUser(user);
////        } else if (request.getSessionId() != null && !request.getSessionId().isEmpty()) {
////            sessionId = request.getSessionId();
////            cartItems = cartItemRepo.findBySessionId(sessionId);
////        } else {
////            return ResponseEntity.badRequest().body("Either userId or sessionId must be provided for order initiation.");
////        }
////
////        // Check if the cart is empty before proceeding
////        if (cartItems.isEmpty()) {
////            return ResponseEntity.badRequest().body("Cart is empty. Cannot initiate an order.");
////        }
////
////        // Validate the requested delivery option
////        if (request.getDeliveryOption() == null || (!"HOME_DELIVERY".equals(request.getDeliveryOption()) && !"STORE_PICKUP".equals(request.getDeliveryOption()))) {
////            return ResponseEntity.badRequest().body("Delivery option must be specified as 'HOME_DELIVERY' or 'STORE_PICKUP'.");
////        }
////
////        // Handle delivery address validation conditionally based on delivery option
////        DeliveryAddress deliveryAddress = null;
////        if ("HOME_DELIVERY".equals(request.getDeliveryOption())) {
////            // Delivery address ID is mandatory for home delivery
////            if (request.getDeliveryAddressId() == null) {
////                return ResponseEntity.badRequest().body("Delivery address ID is required for home delivery.");
////            }
////            // Fetch the delivery address
////            deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
////                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
////
////            // Validate if the selected address is within any store's delivery range
////            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
////                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected delivery address is outside the delivery range of any store.");
////            }
////        }
////        // For 'STORE_PICKUP', no delivery address is associated with the order
////
////        // Calculate total cost and perform initial stock check (without decrementing stock yet)
////        BigDecimal totalCost = BigDecimal.ZERO;
////        for (CartItem item : cartItems) {
////            Product product = item.getProduct();
////            if (product.getAvailableQuantity() < item.getQuantity()) {
////                // Return a specific HTTP 400 error if stock is insufficient
////                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
////                        .body("Insufficient stock for product: " + product.getName() + ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
////            }
////            totalCost = totalCost.add(item.getTotalPrice());
////        }
////
////        // Create the DRAFT RentalOrder entity
////        RentalOrder order = new RentalOrder();
////        order.setUser(user);
////        order.setSessionId(sessionId); // This will be null if a user is provided
////        order.setDeliveryAddress(deliveryAddress); // This will be null if deliveryOption is 'STORE_PICKUP'
////        order.setRentalDate(request.getRentalDate());
////        order.setReturnDate(request.getReturnDate());
////        order.setTotalCost(totalCost);
////        order.setStatus("DRAFT"); // Set initial status to DRAFT, awaiting payment confirmation
////        order.setDeliveryOption(request.getDeliveryOption()); // Store the chosen delivery option
////
////        rentalOrderRepo.save(order); // Persist the draft order to the database
////
////        // Prepare the response for the client to proceed with payment
////        Map<String, Object> response = new HashMap<>();
////        response.put("orderId", order.getId());
////        response.put("totalAmount", totalCost);
////        response.put("message", "Rental order initiated successfully. Please proceed with payment using the provided Order ID.");
////        return new ResponseEntity<>(response, HttpStatus.OK);
////    }
//    
//    
//    @Override
//    @Transactional
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
//        List<CartItem> cartItems;
//        User user = null;
//        String sessionId = null;
//
//        // Determine if it's a user or guest order
//        if (request.getUserId() != null) {
//            user = userRepo.findById(request.getUserId())
//                    .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
//            cartItems = cartItemRepo.findByUser(user);
//        } else if (request.getSessionId() != null && !request.getSessionId().isEmpty()) {
//            sessionId = request.getSessionId();
//            cartItems = cartItemRepo.findBySessionId(sessionId);
//        } else {
//            // CORRECTED: Return a Map with the error message
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Either userId or sessionId must be provided for order initiation.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        if (cartItems.isEmpty()) {
//            // CORRECTED: Return a Map with the error message
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//        
//        // NEW VALIDATION: Check for delivery option
//        if (request.getDeliveryOption() == null || (!"HOME_DELIVERY".equals(request.getDeliveryOption()) && !"STORE_PICKUP".equals(request.getDeliveryOption()))) {
//            // CORRECTED: Return a Map with the error message
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Delivery option must be specified as 'HOME_DELIVERY' or 'STORE_PICKUP'.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//        
//        // NEW LOGIC: Only validate delivery address if it's a home delivery
//        DeliveryAddress deliveryAddress = null;
//        if ("HOME_DELIVERY".equals(request.getDeliveryOption())) {
//            if (request.getDeliveryAddressId() == null) {
//                // CORRECTED: Return a Map with the error message
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Delivery address ID is required for home delivery.");
//                return ResponseEntity.badRequest().body(errorResponse);
//            }
//            deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//                // CORRECTED: Return a Map with the error message
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Selected delivery address is outside the delivery range of any store.");
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//        }
//        // For STORE_PICKUP, no delivery address is needed
//
//        // Calculate total cost and perform initial stock check (without decrementing)
//        BigDecimal totalCost = BigDecimal.ZERO;
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                // CORRECTED: Return a Map with the error message
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Insufficient stock for product: " + product.getName() + ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//            totalCost = totalCost.add(item.getTotalPrice());
//        }
//
//        // Create the DRAFT RentalOrder
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setSessionId(sessionId); // Will be null if user is set
//        order.setDeliveryAddress(deliveryAddress); // This will be null for STORE_PICKUP
//        order.setRentalDate(request.getRentalDate());
//        order.setReturnDate(request.getReturnDate());
//        order.setTotalCost(totalCost);
//        order.setStatus("DRAFT");
//        // NEW: Set the delivery option
//        order.setDeliveryOption(request.getDeliveryOption());
//
//        rentalOrderRepo.save(order);
//
//        Map<String, Object> response = new HashMap<>();
//        response.put("orderId", order.getId());
//        response.put("totalAmount", totalCost);
//        response.put("message", "Rental order initiated successfully. Please proceed with payment using the provided Order ID.");
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//
//    /**
//     * Confirms a rental order after successful payment.
//     * This method verifies the payment, finalizes the order by decrementing stock,
//     * clearing the cart, and attempting automatic driver assignment (if home delivery).
//     *
//     * @param orderId The ID of the DRAFT rental order.
//     * @param paymentRequest Details about the confirmed payment from the client.
//     * @return ResponseEntity indicating success or failure of the confirmation.
//     */
//    @Override
//    @Transactional
//    public ResponseEntity<String> confirmRentalOrder(Long orderId, PaymentConfirmationRequest paymentRequest) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        // Ensure the order is in a DRAFT state before processing confirmation
//        if (!"DRAFT".equals(order.getStatus())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Order is not in DRAFT status or has already been confirmed/processed. Current status: " + order.getStatus());
//        }
//
//        // --- IMPORTANT: PAYMENT GATEWAY VERIFICATION LOGIC GOES HERE ---
//        // This is a conceptual placeholder. In a real application, you would
//        // make an API call to your chosen payment gateway (e.g., Stripe, PayPal, Razorpay)
//        // to verify that the transactionId is valid and the amountPaid matches
//        // order.getTotalCost().
//        // Example pseudo-code:
//        // boolean paymentVerified = paymentGatewayService.verifyPayment(
//        //     paymentRequest.getTransactionId(),
//        //     paymentRequest.getAmountPaid(),
//        //     order.getTotalCost()
//        // );
//        // if (!paymentVerified) {
//        //     order.setStatus("PAYMENT_FAILED"); // Set order status to indicate payment failure
//        //     rentalOrderRepo.save(order);
//        //     return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body("Payment verification failed for transaction ID: " + paymentRequest.getTransactionId() + ". Please check details or try again.");
//        // }
//
//        // Basic check for amount paid (replace with actual gateway verification)
//        if (paymentRequest.getAmountPaid() == null || paymentRequest.getAmountPaid().compareTo(order.getTotalCost()) < 0) {
//            order.setStatus("PAYMENT_FAILED"); // Set status for payment mismatch/failure
//            rentalOrderRepo.save(order);
//            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body("Amount paid is less than the total order cost. Payment not confirmed.");
//        }
//        // Optionally, you might store the `paymentRequest.getTransactionId()` in your `RentalOrder` entity here
//        // order.setPaymentTransactionId(paymentRequest.getTransactionId());
//        // --- END PAYMENT GATEWAY VERIFICATION ---
//
//        // Payment is confirmed, proceed to finalize the order. Update status to PENDING_CONFIRMATION
//        order.setStatus("PENDING_CONFIRMATION");
//        rentalOrderRepo.save(order);
//
//        // Retrieve cart items associated with this order (user or session)
//        List<CartItem> cartItems;
//        if (order.getUser() != null) {
//            cartItems = cartItemRepo.findByUser(order.getUser());
//        } else if (order.getSessionId() != null) {
//            cartItems = cartItemRepo.findBySessionId(order.getSessionId());
//        } else {
//            // This scenario should ideally not occur if the DRAFT order was created correctly
//            throw new RuntimeException("Order has no associated user or session ID. Cannot confirm order items.");
//        }
//
//        // Iterate through cart items to create RentalOrderItems and decrement product quantities
//        for (CartItem item : cartItems) {
//            RentalOrderItem orderItem = new RentalOrderItem();
//            orderItem.setRentalOrder(order);
//            orderItem.setProduct(item.getProduct());
//            orderItem.setQuantity(item.getQuantity());
//            orderItem.setRentalPrice(item.getTotalPrice()); // Use total price from cart item
//            rentalOrderItemRepo.save(orderItem); // Persist the order item
//
//            Product product = item.getProduct();
//            // Critical re-check: ensure sufficient stock right before decrementing,
//            // to handle potential concurrent updates between initiate and confirm.
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                // This is a serious edge case after payment. Consider rolling back
//                // the transaction, notifying an admin, or initiating a refund process.
//                throw new RuntimeException("Critical stock shortage for product: " + product.getName() + " (ID: " + product.getId() + ") after payment. Available: " + product.getAvailableQuantity() + ", Ordered: " + item.getQuantity() + ". Manual intervention/refund required.");
//            }
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product); // Update product quantity
//        }
//
//        // Clear the cart items after they have been successfully transferred to the rental order
//        if (order.getUser() != null) {
//            cartItemRepo.deleteByUser(order.getUser());
//        } else if (order.getSessionId() != null) {
//            cartItemRepo.deleteBySessionId(order.getSessionId());
//        }
//
//        // Conditional logic for driver assignment based on delivery option
//        if ("HOME_DELIVERY".equals(order.getDeliveryOption())) {
//            try {
//                assignAvailableDriverAutomatically(order); // Attempt to assign a driver
//                // If successful, `assignAvailableDriverAutomatically` will set order status to "CONFIRMED"
//            } catch (RuntimeException e) {
//                System.err.println("Failed to automatically assign driver for order " + order.getId() + ": " + e.getMessage());
//                // If auto-assignment fails, and the status hasn't already been set to CONFIRMED,
//                // update it to PENDING_DISPATCH, indicating manual intervention is needed.
//                if (!"CONFIRMED".equals(order.getStatus())) {
//                    order.setStatus("PENDING_DISPATCH");
//                    rentalOrderRepo.save(order);
//                }
//                return new ResponseEntity<>("Rental order placed successfully and payment confirmed, but no driver could be automatically assigned. Order ID: " + order.getId(), HttpStatus.ACCEPTED);
//            }
//            return new ResponseEntity<>("Rental order placed and confirmed successfully. Order ID: " + order.getId(), HttpStatus.CREATED);
//        } else if ("STORE_PICKUP".equals(order.getDeliveryOption())) {
//            // For store pickup, no driver assignment is needed. Directly confirm the order.
//            order.setStatus("CONFIRMED");
//            rentalOrderRepo.save(order);
//            return new ResponseEntity<>("Rental order placed and confirmed for store pickup. Order ID: " + order.getId(), HttpStatus.CREATED);
//        } else {
//             // Fallback for an unexpected delivery option. This case should ideally not be reached
//             // due to validation in `initiateRentalOrder`.
//             System.err.println("Unexpected delivery option encountered for order " + order.getId() + ": " + order.getDeliveryOption());
//             order.setStatus("PENDING_CONFIRMATION"); // Keep as pending confirmation for manual review
//             rentalOrderRepo.save(order);
//             return new ResponseEntity<>("Rental order placed and payment confirmed, but an unexpected delivery option was encountered. Order ID: " + order.getId(), HttpStatus.CREATED);
//        }
//    }
//
//    /**
//     * Attempts to automatically assign an available driver to a rental order for home delivery.
//     * Updates the order status to "CONFIRMED" upon successful assignment.
//     *
//     * @param order The rental order to which a driver should be assigned.
//     * @throws RuntimeException if no available drivers are found for the rental period.
//     */
//    private void assignAvailableDriverAutomatically(RentalOrder order) {
//        // Retrieve rental dates from the order
//        LocalDate rentalDate = order.getRentalDate();
//        LocalDate returnDate = order.getReturnDate();
//
//        // Find all active drivers
//        List<Driver> allDrivers = driverRepo.findByIsActive(true);
//
//        // Filter for drivers who are available during the entire rental period
//        List<Driver> availableDrivers = allDrivers.stream()
//                .filter(driver -> isDriverAvailable(driver, rentalDate, returnDate))
//                .collect(Collectors.toList());
//
//        // If no drivers are available, throw an exception
//        if (availableDrivers.isEmpty()) {
//            throw new RuntimeException("No available drivers found for the period: " + rentalDate + " to " + returnDate + " for order " + order.getId());
//        }
//
//        // Simple strategy: pick the first available driver from the list.
//        // In a more complex system, this would involve a dispatch algorithm (e.g., closest, load balancing).
//        Driver assignedDriver = availableDrivers.get(0);
//
//        // Assign the driver to the order and update the order status to CONFIRMED
//        order.setDriver(assignedDriver);
//        order.setStatus("CONFIRMED");
//        rentalOrderRepo.save(order); // Save the updated order
//
//        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
//    }
//
//    /**
//     * Retrieves a single rental order by its ID.
//     *
//     * @param orderId The ID of the rental order.
//     * @return ResponseEntity containing the RentalOrderDTO or NOT_FOUND status.
//     */
//    @Override
//    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .map(this::mapEntityToDto) // Map the entity to DTO
//                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK)) // Wrap in ResponseEntity with OK status
//                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND)); // Return NOT_FOUND if order is not found
//    }
//
//    /**
//     * Retrieves a list of rental orders for a specific user.
//     *
//     * @param userId The ID of the user.
//     * @return ResponseEntity containing a list of RentalOrderDTOs.
//     */
//    @Override
//    public ResponseEntity<List<RentalOrderDTO>> getRentalOrdersByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId)); // Ensure user exists
//        List<RentalOrder> orders = rentalOrderRepo.findByUser(user); // Fetch orders by user
//        List<RentalOrderDTO> dtos = orders.stream()
//                .map(this::mapEntityToDto) // Map each entity to DTO
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(dtos); // Return the list of DTOs
//    }
//
//    /**
//     * Retrieves all rental orders with pagination, sorting, and optional filtering.
//     *
//     * @param page The page number (0-indexed).
//     * @param size The number of items per page.
//     * @param sortBy The field to sort by (e.g., "id", "rentalDate").
//     * @param direction The sort direction ("asc" or "desc").
//     * @param status Optional: Filter by order status.
//     * @param userId Optional: Filter by user ID.
//     * @param driverId Optional: Filter by driver ID.
//     * @return ResponseEntity containing a map with order list, current page, total items, and total pages.
//     */
//    @Override
//    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId) {
//
//        // Determine sort direction
//        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
//        // Create Pageable object for pagination and sorting
//        Pageable pageable = PageRequest.of(page, size, sort);
//
//        // Build dynamic query specification based on provided filters
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//
//            if (status != null && !status.isEmpty()) {
//                predicates.add(cb.equal(cb.lower(root.get("status")), status.toLowerCase()));
//            }
//            if (userId != null) {
//                // Join to the 'user' relationship and filter by user ID
//                predicates.add(cb.equal(root.get("user").get("id"), userId));
//            }
//            if (driverId != null) {
//                // Join to the 'driver' relationship and filter by driver ID
//                predicates.add(cb.equal(root.get("driver").get("id"), driverId));
//            }
//
//            return cb.and(predicates.toArray(new Predicate[0])); // Combine all predicates with AND
//        };
//
//        // Execute the query with specification and pageable
//        Page<RentalOrder> rentalOrderPage = rentalOrderRepo.findAll(spec, pageable);
//
//        // Prepare the response map including paginated data
//        Map<String, Object> response = new HashMap<>();
//        response.put("orders", rentalOrderPage.getContent().stream()
//                .map(this::mapEntityToDto) // Map entities to DTOs for the response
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
//     *
//     * @param orderId The ID of the rental order.
//     * @param newStatus The new status to set (e.g., "SHIPPED", "DELIVERED").
//     * @return ResponseEntity indicating success or failure.
//     */
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        // Define a list of all valid statuses including new ones like DRAFT, PAYMENT_FAILED, PENDING_CONFIRMATION
//        List<String> validStatuses = List.of("PENDING", "CONFIRMED", "SHIPPED", "DELIVERED", "RETURNED", "CANCELLED", "OVERDUE", "PENDING_DISPATCH", "DRAFT", "PAYMENT_FAILED", "PENDING_CONFIRMATION");
//        if (!validStatuses.contains(newStatus.toUpperCase())) {
//            return ResponseEntity.badRequest().body("Invalid status: " + newStatus + ". Valid statuses are: " + String.join(", ", validStatuses));
//        }
//
//        order.setStatus(newStatus.toUpperCase());
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Rental order status updated to " + newStatus);
//    }
//
//    /**
//     * Assigns a driver to a specific rental order.
//     * Checks driver availability for the rental period.
//     * This method is used for manual assignment or reassignment.
//     *
//     * @param orderId The ID of the rental order.
//     * @param driverId The ID of the driver to assign.
//     * @return ResponseEntity indicating success or failure.
//     */
//    @Override
//    @Transactional // Ensure atomicity for driver assignment
//    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        // Log a warning if a driver is being reassigned
//        if (order.getDriver() != null) {
//            System.out.println("Warning: Driver " + order.getDriver().getId() + " is being reassigned for order " + orderId);
//        }
//
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//
//        // Validate if the selected driver is available for the order's rental period
//        if (!isDriverAvailable(driver, order.getRentalDate(), order.getReturnDate())) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
//                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
//        }
//
//        // Assign the driver to the order
//        order.setDriver(driver);
//        // If the order was PENDING, PENDING_DISPATCH, or PENDING_CONFIRMATION, now it can be CONFIRMED
//        if ("PENDING".equals(order.getStatus()) || "PENDING_DISPATCH".equals(order.getStatus()) || "PENDING_CONFIRMATION".equals(order.getStatus())) {
//            order.setStatus("CONFIRMED");
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Driver " + driver.getFirstName() + " (ID: " + driverId + ") assigned to order " + orderId + " successfully.");
//    }
//
//    /**
//     * Marks a rental order as returned, calculates any applicable late fees,
//     * and restores the product quantities to available stock.
//     *
//     * @param orderId The ID of the rental order to be returned.
//     * @return ResponseEntity indicating success, including information about any late fee applied.
//     */
//    @Override
//    @Transactional // Ensure atomicity for returning an order
//    public ResponseEntity<String> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        // Prevent returning orders that are already returned, cancelled, or not yet confirmed
//        if ("RETURNED".equals(order.getStatus())) {
//            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
//        }
//        if ("CANCELLED".equals(order.getStatus()) || "DRAFT".equals(order.getStatus()) || "PAYMENT_FAILED".equals(order.getStatus()) || "PENDING_CONFIRMATION".equals(order.getStatus())) {
//            return ResponseEntity.badRequest().body("Cannot return an order with status " + order.getStatus() + " for order " + orderId + ".");
//        }
//
//        order.setActualReturnDate(LocalDate.now()); // Set the actual return date to today
//
//        BigDecimal lateFee = calculateLateFee(order); // Calculate any late fees
//        order.setLateFee(lateFee); // Apply the calculated late fee
//
//        order.setStatus("RETURNED"); // Update order status
//        rentalOrderRepo.save(order); // Save the updated order
//
//        // Restore product quantities for each item in the order
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity()); // Add quantity back to stock
//            productRepo.save(product); // Save the updated product
//        }
//
//        String responseMessage = "Rental order " + orderId + " returned successfully.";
//        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
//            responseMessage += " A late fee of $" + lateFee.setScale(2, RoundingMode.HALF_UP) + " has been applied."; // Format late fee to 2 decimal places
//        }
//        return ResponseEntity.ok(responseMessage);
//    }
//
//    /**
//     * Updates additional details for a rental order, such as damage report, late fee, and feedback.
//     *
//     * @param orderId The ID of the rental order.
//     * @param damageReport Optional: Report on any damage to rented items.
//     * @param lateFee Optional: Manually set late fee.
//     * @param feedback Optional: User feedback.
//     * @return ResponseEntity indicating success.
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
//            order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP)); // Ensure consistency in scale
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
//     * Calculates the late fee for a rental order based on the actual return date
//     * compared to the planned return date.
//     *
//     * @param order The RentalOrder object.
//     * @return The calculated late fee, or BigDecimal.ZERO if no late fee applies.
//     */
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        // No late fee if actual return date is null or before the planned return date
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//
//        // Calculate days late
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) { // Should technically be caught by the above, but as a safeguard
//            return BigDecimal.ZERO;
//        }
//
//        // Calculate planned rental days, ensure it's at least 1 to prevent division by zero
//        long rentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate());
//        rentalDays = rentalDays > 0 ? rentalDays : 1;
//
//        // Calculate daily rental cost based on the order's total cost over planned rental days
//        BigDecimal dailyRentalCost = order.getTotalCost()
//                .divide(BigDecimal.valueOf(rentalDays), RoundingMode.HALF_UP);
//
//        // Calculate the fee per day (e.g., 10% of daily rental cost)
//        BigDecimal feePerDay = dailyRentalCost.multiply(LATE_FEE_PER_DAY_PERCENTAGE);
//
//        // Total late fee is fee per day multiplied by days late, formatted to 2 decimal places
//        return feePerDay.multiply(BigDecimal.valueOf(daysLate)).setScale(2, RoundingMode.HALF_UP);
//    }
//
//    /**
//     * Checks if a specific driver is available for a given date range.
//     * A driver is considered unavailable if any of their pre-defined unavailability periods
//     * overlap with the requested `fromDate` to `toDate` range.
//     *
//     * @param driver The Driver entity to check.
//     * @param fromDate The start date of the desired availability period.
//     * @param toDate The end date of the desired availability period.
//     * @return true if the driver is available, false otherwise (due to an overlap with unavailability).
//     */
//    private boolean isDriverAvailable(Driver driver, LocalDate fromDate, LocalDate toDate) {
//        // If the driver has no registered unavailability periods, they are considered available
//        if (driver.getDriverUnavailabilities() == null || driver.getDriverUnavailabilities().isEmpty()) {
//            return true;
//        }
//
//        // Check each unavailability period for overlap with the requested rental period
//        for (DriverUnavailability unavail : driver.getDriverUnavailabilities()) {
//            // Overlap condition:
//            // (rental_start <= unavail_end) AND (rental_end >= unavail_start)
//            // If there's an overlap, the driver is NOT available
//            if (!fromDate.isAfter(unavail.getUnavailableTo()) && !toDate.isBefore(unavail.getUnavailableFrom())) {
//                return false; // Overlap found, driver is unavailable
//            }
//        }
//        return true; // No overlaps found, driver is available for the requested period
//    }
//
//    /**
//     * Maps a RentalOrder entity to a RentalOrderDTO.
//     * This helper method converts database entities into data transfer objects
//     * for external consumption (e.g., by the frontend).
//     *
//     * @param rentalOrder The RentalOrder entity to map.
//     * @return The corresponding RentalOrderDTO.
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
//        // Format BigDecimal fields to 2 decimal places for DTO
//        dto.setTotalCost(rentalOrder.getTotalCost() != null ? rentalOrder.getTotalCost().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
//        dto.setStatus(rentalOrder.getStatus());
//        dto.setDamageReport(rentalOrder.getDamageReport());
//        dto.setLateFee(rentalOrder.getLateFee() != null ? rentalOrder.getLateFee().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO);
//        dto.setFeedback(rentalOrder.getFeedback());
//        dto.setDeliveryOption(rentalOrder.getDeliveryOption()); // Map the new delivery option
//
//        // Ensure order items are loaded, handling potential lazy fetching
//        List<RentalOrderItem> items = rentalOrder.getRentalOrderItems();
//        // If not eagerly loaded, fetch from repository
//        if (items == null || items.isEmpty()) {
//            items = rentalOrderItemRepo.findByRentalOrder(rentalOrder);
//        }
//
//        // Map order items to nested DTOs
//        dto.setOrderItems(items.stream()
//                .map(item -> new RentalOrderDTO.OrderItemDTO(
//                        item.getProduct().getId(),
//                        item.getQuantity(),
//                        item.getRentalPrice() != null ? item.getRentalPrice().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO // Format rental price
//                ))
//                .collect(Collectors.toList()));
//
//        return dto;
//    }
//}