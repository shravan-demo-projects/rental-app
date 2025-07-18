//package com.rental.serviceimpl;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.DriverNotAvailableException;
//import com.rental.globalexception.InsufficientStockException;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import jakarta.persistence.criteria.Predicate;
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
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.temporal.ChronoUnit;
//import java.util.ArrayList;
//import java.util.Comparator;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.Optional;
//import java.util.Set;
//import java.util.stream.Collectors;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    @Autowired
//    private WeeklyRateRepository weeklyRateRepo;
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
//    private StoreLocationRepository storeLocationRepo;
//
//    @Autowired
//    private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//
//    @Autowired
//    private EmailService emailService;
//
//    @Autowired
//    private CostManagementRepository costManagementRepo;
//
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//
//    @Override
//    @Transactional
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
//        if (request.getUserId() == null) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "User ID is required to initiate a rental order. Please log in.");
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
//        }
//
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//
//        if (cartItems.isEmpty()) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//       
//        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/New_York"));
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//            request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
//                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
//            }
//        }
//        BigDecimal totalCost = BigDecimal.ZERO;       
//
//        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
//
//        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        for (CartItem item : cartItems) {
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//            totalCost = totalCost.add(itemPrice);
//        }
//       
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        totalCost = totalCost.add(securityDeposit);
//     
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Delivery address ID is required for home delivery.");
//                return ResponseEntity.badRequest().body(errorResponse);
//            }
//            DeliveryAddress deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//
//            BigDecimal currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
//            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                 Map<String, Object> errorResponse = new HashMap<>();
//                 errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
//                 return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//            totalCost = totalCost.add(currentDeliveryCharge);
//        }
//        Map<String, Object> response = new HashMap<>();
//        response.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
//        response.put("securityDeposit", securityDeposit); // MODIFIED: No scale for Integer
//        response.put("message", "Cart validated. Proceed to payment.");
//        response.put("userId", user.getId());
//        response.put("rentalDate", request.getRentalDate().toString());
//        response.put("returnDate", request.getReturnDate().toString());
//        response.put("deliveryOption", request.getDeliveryOption().name());
//        response.put("deliveryAddressId", request.getDeliveryAddressId());
//
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//        Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
//        LocalDate rentalDate, LocalDate returnDate, DeliveryOption deliveryOption, Long deliveryAddressId
//    ) {
//        if (userId == null) {
//            throw new RuntimeException("User ID is required to create an order after payment. Please log in.");
//        }
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//
//        if (cartItems.isEmpty()) {
//            throw new RuntimeException("Cart is empty. Cannot create an order after payment.");
//        }
//        BigDecimal calculatedTotalCost = BigDecimal.ZERO;
//
//        long rentalDays = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
//
//        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() + ". Manual intervention/refund required.");
//            }
//
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//            calculatedTotalCost = calculatedTotalCost.add(itemPrice);
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        calculatedTotalCost = calculatedTotalCost.add(securityDeposit); 
//
//        DeliveryAddress deliveryAddress = null;
//        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//            if (deliveryAddressId == null) {
//                throw new RuntimeException("Delivery address ID is required for home delivery.");
//            }
//            deliveryAddress = deliveryAddressRepo.findById(deliveryAddressId)
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + deliveryAddressId));
//            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//                throw new RuntimeException("Selected delivery address is outside the delivery range.");
//            }
//
//            BigDecimal currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
//            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                 throw new RuntimeException("Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
//            }
//
//            calculatedTotalCost = calculatedTotalCost.add(currentDeliveryCharge);
//        }
//        if (amountPaid.compareTo(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP)) != 0) {
//            System.err.println("Amount paid mismatch! Expected: " + calculatedTotalCost.setScale(2, RoundingMode.HALF_UP) + ", Received: " + amountPaid);
//            throw new RuntimeException("Payment amount mismatch. Please contact support.");
//        }
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setDeliveryAddress(deliveryAddress);
//        order.setRentalDate(rentalDate);
//        order.setReturnDate(returnDate);
//        order.setTotalCost(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP));
//        order.setDeliveryOption(deliveryOption);
//        order.setStripeSessionId(stripeSessionId);
//        order.setStripePaymentIntentId(stripePaymentIntentId);
//        order.setRentalStatus(RentalStatus.PAYMENT_SUCCESSFUL);
//        order.setSecurityDeposit(securityDeposit); 
//
//        rentalOrderRepo.save(order);
//
//        List<Map<String, Object>> emailOrderItems = new ArrayList<>();
//
//        for (CartItem item : cartItems) {
//            Product product = productRepo.findById(item.getProduct().getId())
//                    .orElseThrow(() -> new RuntimeException("Product not found."));
//
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//
//            RentalOrderItem orderItem = new RentalOrderItem();
//            orderItem.setRentalOrder(order);
//            orderItem.setProduct(product);
//            orderItem.setQuantity(item.getQuantity());
//
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//
//            orderItem.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//            rentalOrderItemRepo.save(orderItem);
//
//            Map<String, Object> itemDetails = new HashMap<>();
//            itemDetails.put("productName", product.getName());
//            itemDetails.put("quantity", item.getQuantity());
//            itemDetails.put("rentalPrice", weeklyRentalRate.setScale(2, RoundingMode.HALF_UP));
//            itemDetails.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
//            emailOrderItems.add(itemDetails);
//        }
//        cartItemRepo.deleteByUser(order.getUser());
//
//        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            try {
//                assignAvailableDriverAutomatically(order);
//                order.setRentalStatus(RentalStatus.CONFIRMED);
//            } catch (DriverNotAvailableException e) {
//                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//                System.err.println("No driver assigned automatically for order " + order.getId() + ": " + e.getMessage());
//            }
//        } else {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        try {
//            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailOrderItems);
//        } catch (Exception e) {
//            System.err.println("Failed to send order confirmation email for order " + order.getId() + ": " + e.getMessage());
//        }
//        Map<String, Object> result = new HashMap<>();
//        result.put("orderId", order.getId());
//        result.put("status", order.getRentalStatus().name());
//        result.put("securityDeposit", securityDeposit);
//        return result;
//    }
//    private void assignAvailableDriverAutomatically(RentalOrder order) {
//        LocalDate rentalDate = order.getRentalDate();
//        LocalDate returnDate = order.getReturnDate();
//
//        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(rentalDate, returnDate);
//
//        if (availableDrivers.isEmpty()) {
//            throw new DriverNotAvailableException("No available drivers found for the period: " + rentalDate + " to " + returnDate);
//        }
//        Driver assignedDriver = availableDrivers.get(0);
//        order.setDriver(assignedDriver);
//        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
//    }
//    @Override
//    @Transactional
//    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
//            return ResponseEntity.badRequest().body("Driver assignment is only applicable for HOME_DELIVERY orders.");
//        }
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(order.getRentalDate(), order.getReturnDate());
//        if (!availableDrivers.contains(driver)) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
//                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
//        }
//
//        order.setDriver(driver);
//        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Driver " + driver.getFirstName() + " (ID: " + driverId + ") assigned to order " + orderId + " successfully.");
//    }
//    @Override
//    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .map(this::mapEntityToDto)
//                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK))
//                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
//    }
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
//    @Override
//    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate) {
//        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
//        Pageable pageable = PageRequest.of(page, size, sort);
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//            if (status != null && !status.isEmpty()) {
//                predicates.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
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
//        Page<RentalOrder> rentalOrderPage = rentalOrderRepo.findAll(spec, pageable);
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
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        try {
//            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
//            order.setRentalStatus(status);
//            rentalOrderRepo.save(order);
//            return ResponseEntity.ok("Rental order status updated to " + newStatus);
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body("Invalid status: " + newStatus + ". Valid statuses are: " +
//                    java.util.Arrays.toString(RentalStatus.values()));
//        }
//    }
//    @Override
//    @Transactional
//    public ResponseEntity<String> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (order.getRentalStatus() == RentalStatus.RETURNED) {
//            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
//        }
//        order.setActualReturnDate(LocalDate.now(java.time.ZoneId.of("America/New_York")));
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        order.setRentalStatus(RentalStatus.RETURNED);
//        rentalOrderRepo.save(order);
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
//            productRepo.save(product);
//        }
//        String responseMessage = "Rental order " + orderId + " returned successfully.";
//        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
//            responseMessage += " A late fee of $" + lateFee.setScale(2, RoundingMode.HALF_UP) + " has been applied.";
//        }
//        return ResponseEntity.ok(responseMessage);
//    }
//    @Override
//    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        if (damageReport != null) {
//            order.setDamageReport(damageReport);
//        }
//        if (lateFee != null) {
//            order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (feedback != null) {
//            order.setFeedback(feedback);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Rental order details updated successfully for order " + orderId + ".");
//    }
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) {
//            return BigDecimal.ZERO;
//        }
//        long weeksLate = (long) Math.ceil((double) daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) {
//            weeksLate = 1; // If less than a full week late, still charge for a week's worth of late fees
//        }
//        long originalRentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//        long originalRentalWeeks = (long) Math.ceil((double) originalRentalDays / 7.0);
//        BigDecimal baseWeeklyRentalRate = calculateWeeklyRentalRate(originalRentalWeeks);
//
//
//        BigDecimal totalBaseCostPerWeek = BigDecimal.ZERO;
//        for (RentalOrderItem item : rentalOrderItemRepo.findByRentalOrder(order)) {
//            totalBaseCostPerWeek = totalBaseCostPerWeek.add(
//                baseWeeklyRentalRate.multiply(BigDecimal.valueOf(item.getQuantity()))
//            );
//        }
//        return totalBaseCostPerWeek.multiply(BigDecimal.valueOf(weeksLate))
//                   .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
//                   .setScale(2, RoundingMode.HALF_UP);
//    }
//    private RentalOrderDTO mapEntityToDto(RentalOrder rentalOrder) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(rentalOrder.getId());
//        dto.setUserId(rentalOrder.getUser() != null ? rentalOrder.getUser().getId() : null);
//        dto.setDeliveryAddressId(rentalOrder.getDeliveryAddress() != null ? rentalOrder.getDeliveryAddress().getId() : null);
//        dto.setDriverId(rentalOrder.getDriver() != null ? rentalOrder.getDriver().getId() : null);
//        dto.setRentalDate(rentalOrder.getRentalDate());
//        dto.setReturnDate(rentalOrder.getReturnDate());
//        dto.setActualReturnDate(rentalOrder.getActualReturnDate());
//        dto.setDeliveryOption(rentalOrder.getDeliveryOption());
//        dto.setTotalCost(rentalOrder.getTotalCost());
//        dto.setDeliveryStatus(rentalOrder.getRentalStatus());
//        dto.setDamageReport(rentalOrder.getDamageReport());
//        dto.setLateFee(rentalOrder.getLateFee());
//        dto.setFeedback(rentalOrder.getFeedback());
//        dto.setSecurityDeposit(rentalOrder.getSecurityDeposit());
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
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            return BigDecimal.ZERO;
//        }
//        Optional<StoreLocation> nearestStore = storeLocations.stream()
//            .min(Comparator.comparingDouble(store ->
//                calculateDistance(store.getLatitude(), store.getLongitude(), deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//            ));
//
//        if (nearestStore.isEmpty()) {
//            return BigDecimal.valueOf(-1);
//        }
//
//        double distance = calculateDistance(
//            nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
//            deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//    }
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//
//        double a = Math.pow(Math.sin(dLat / 2), 2) +
//                   Math.cos(rLat1) * Math.cos(rLat2) *
//                   Math.pow(Math.sin(dLon / 2), 2);
//
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//
//        return EARTH_RADIUS_MILES * c;
//    }
//    private BigDecimal calculateWeeklyRentalRate(long rentalWeeks) {
//        return weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .map(WeeklyRate::getRate)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//    }
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> productCategories = cartItems.stream()
//                .map(item -> item.getProduct().getCategory())
//                .collect(Collectors.toSet());
//
//        BigDecimal totalSecurityDeposit = BigDecimal.ZERO;
//        List<CostManagement> costConfigurations = costManagementRepo.findByCategoryIn(productCategories);
//        if (costConfigurations.isEmpty()) {
//            System.out.println("Warning: No security deposit configuration found for any product categories. Defaulting to 0.");
//            return BigDecimal.ZERO;
//        }
//        for (String category : productCategories) {
//            Optional<CostManagement> config = costConfigurations.stream()
//                .filter(c -> c.getCategory().equalsIgnoreCase(category))
//                .findFirst();
//
//            BigDecimal categoryDeposit = config.map(CostManagement::getSecurityDeposit).orElse(BigDecimal.ZERO);
//            totalSecurityDeposit = totalSecurityDeposit.add(categoryDeposit);
//        }
//        return totalSecurityDeposit;
//    }
//}


//=======================================================NEW======================
//
//package com.rental.serviceimpl;
//
//import com.rental.dto.RentalOrderDTO;
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.DriverNotAvailableException;
//import com.rental.globalexception.InsufficientStockException;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import jakarta.persistence.criteria.Predicate;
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
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.time.temporal.ChronoUnit;
//import java.util.ArrayList;
//import java.util.Collections;
//import java.util.Comparator;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.Optional;
//import java.util.Set;
//import java.util.stream.Collectors;
//import java.util.TreeSet;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    @Autowired
//    private WeeklyRateRepository weeklyRateRepo;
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
//    private StoreLocationRepository storeLocationRepo;
//
//    @Autowired
//    private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//
//    @Autowired
//    private EmailService emailService;
//
//    @Autowired
//    private CostManagementRepository costManagementRepo;
//
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    
//    
// // Inside RentalServiceImpl
//
////    @Override
////    @Transactional
////    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
////        if (request.getUserId() == null) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "User ID is required to initiate a rental order. Please log in.");
////            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
////        }
////
////        User user = userRepo.findById(request.getUserId())
////                .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
////
////        List<CartItem> cartItems = cartItemRepo.findByUser(user);
////
////        if (cartItems.isEmpty()) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////
////        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/New_York"));
////        if (request.getRentalDate() == null || request.getReturnDate() == null ||
////                request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////
////        // Validate rental times
////        if (request.getRentalStartTime() == null || request.getRentalEndTime() == null ||
////            request.getRentalStartTime().isAfter(request.getRentalEndTime())) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Invalid rental times. Rental start time must be before rental end time.");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////
////        for (CartItem item : cartItems) {
////            Product product = item.getProduct();
////            if (product.getAvailableQuantity() < item.getQuantity()) {
////                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
////                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
////            }
////        }
////
////        // --- Calculation Logic Start ---
////        BigDecimal subtotalRentalCost = BigDecimal.ZERO;
////        BigDecimal totalSecurityDeposit = BigDecimal.ZERO; // New variable to sum security deposits
////        BigDecimal currentDeliveryCharge = BigDecimal.ZERO;
////
////        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
////        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
////
////        // Calculate base weekly rate for the entire rental duration
////        BigDecimal applicableWeeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
////
////        List<Map<String, Object>> rentalItemDetails = new ArrayList<>(); // To store details for each item
////
////        for (CartItem item : cartItems) {
////            Product product = item.getProduct();
////            BigDecimal itemRentalCost = applicableWeeklyRentalRate
////                    .multiply(BigDecimal.valueOf(item.getQuantity()))
////                    .setScale(2, RoundingMode.HALF_UP); // Scale here for individual item price
////
////            subtotalRentalCost = subtotalRentalCost.add(itemRentalCost);
////
////            // Add item details for response
////            Map<String, Object> itemDetail = new HashMap<>();
////            itemDetail.put("productId", product.getId());
////            itemDetail.put("productName", product.getName());
////            itemDetail.put("quantity", item.getQuantity());
////            itemDetail.put("unitWeeklyRate", applicableWeeklyRentalRate.setScale(2, RoundingMode.HALF_UP)); // Rate per unit per week
////            itemDetail.put("totalItemRentalCost", itemRentalCost); // Total cost for this item based on quantity and rental weeks
////            rentalItemDetails.add(itemDetail);
////        }
////
////        // Calculate total security deposit for all items
////        totalSecurityDeposit = calculateSecurityDepositForCart(cartItems).setScale(2, RoundingMode.HALF_UP);
////
////        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
////            if (request.getDeliveryAddressId() == null) {
////                Map<String, Object> errorResponse = new HashMap<>();
////                errorResponse.put("error", "Delivery address ID is required for home delivery.");
////                return ResponseEntity.badRequest().body(errorResponse);
////            }
////            DeliveryAddress deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
////                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
////
////            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
////                Map<String, Object> errorResponse = new HashMap<>();
////                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
////                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
////            }
////
////            currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress).setScale(2, RoundingMode.HALF_UP);
////            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
////                Map<String, Object> errorResponse = new HashMap<>();
////                errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
////                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
////            }
////        }
////
////        // Calculate overall total cost
////        BigDecimal overallTotalCost = subtotalRentalCost
////                .add(totalSecurityDeposit)
////                .add(currentDeliveryCharge)
////                .setScale(2, RoundingMode.HALF_UP);
////        // --- Calculation Logic End ---
////
////
////        Map<String, Object> response = new HashMap<>();
////        response.put("message", "Cart validated. Proceed to payment.");
////        response.put("userId", user.getId());
////        response.put("rentalDate", request.getRentalDate().toString());
////        response.put("returnDate", request.getReturnDate().toString());
////        response.put("rentalStartTime", request.getRentalStartTime().toString());
////        response.put("rentalEndTime", request.getRentalEndTime().toString());
////        response.put("deliveryOption", request.getDeliveryOption().name());
////        response.put("deliveryAddressId", request.getDeliveryAddressId());
////
////        // --- Detailed Cost Breakdown for User ---
////        response.put("summary", "Order Cost Breakdown");
////        response.put("rentalPeriodDays", rentalDays);
////        response.put("rentalPeriodWeeks", rentalWeeks); // This is helpful if weekly rates apply
////        response.put("subtotalRentalCost", subtotalRentalCost); // Renamed for clarity
////        response.put("securityDeposit", totalSecurityDeposit); // Renamed for clarity
////        response.put("deliveryCharge", currentDeliveryCharge);
////        response.put("estimatedTotalAmount", overallTotalCost); // Renamed for clarity
////        response.put("itemRentalDetails", rentalItemDetails); // Details per item
////
////        return new ResponseEntity<>(response, HttpStatus.OK);
////    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
//        if (request.getUserId() == null) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "User ID is required to initiate a rental order. Please log in.");
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
//        }
//
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//
//        if (cartItems.isEmpty()) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//
//        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/New_York"));
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//                request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        // Validate rental times
//        if (request.getRentalStartTime() == null || request.getRentalEndTime() == null ||
//            request.getRentalStartTime().isAfter(request.getRentalEndTime())) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid rental times. Rental start time must be before rental end time.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
//                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
//            }
//        }
//        BigDecimal totalCost = BigDecimal.ZERO;
//
//        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
//
//        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        BigDecimal itemPrice=BigDecimal.ZERO;
//        
//        for (CartItem item : cartItems) {
//           itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//            totalCost = totalCost.add(itemPrice);
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        totalCost = totalCost.add(securityDeposit);
//        
//        BigDecimal currentDeliveryCharge=BigDecimal.ZERO;
//        
//        DeliveryAddress deliveryAddress =null;
//
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Delivery address ID is required for home delivery.");
//                return ResponseEntity.badRequest().body(errorResponse);
//            }
//             deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//
//            currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
//            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                Map<String, Object> errorResponse = new HashMap<>();
//                errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//            totalCost = totalCost.add(currentDeliveryCharge);
//        }
//        
//        Map<String, Object> deliveryAddressDetails = new HashMap<>();
//        deliveryAddressDetails.put("street", deliveryAddress.getStreet());
//        deliveryAddressDetails.put("city", deliveryAddress.getCity());
//        deliveryAddressDetails.put("state", deliveryAddress.getState());
//        deliveryAddressDetails.put("zipCode", deliveryAddress.getZipCode());
//        
//        List<WeeklyRate> weeklyRates = weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .sorted(Comparator.comparingInt(WeeklyRate::getWeek))
//                .collect(Collectors.toList());
//
//       List<Map<String, Object>> weeklyRateBreakdown = weeklyRates.stream()
//                                                       .map(rate -> {
//       Map<String, Object> rateMap = new HashMap<>();
//                                     rateMap.put("weekNumber", rate.getWeek());
//                                     rateMap.put("rate", rate.getRate().setScale(2, RoundingMode.HALF_UP));
//                                     return rateMap;
//                                                  })
//                                     .collect(Collectors.toList());
//       
//        Map<String, Object> response = new HashMap<>();
//        response.put("securityDeposit", securityDeposit);
//        response.put("deliveryCharge",currentDeliveryCharge);
//        response.put("rentalDate", request.getRentalDate().toString());
//        response.put("returnDate", request.getReturnDate().toString());
//        response.put("rentalStartTime", request.getRentalStartTime().toString());
//        response.put("rentalEndTime", request.getRentalEndTime().toString());
//        response.put("weeklyRateBreakdown", weeklyRateBreakdown);
//        response.put("rentalWeeks", rentalWeeks);
//        response.put("totalweeklyRentalRate",itemPrice);
//        response.put("deliveryOption", request.getDeliveryOption().name());
//        response.put("deliveryAddress", deliveryAddressDetails);
//        response.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
//        response.put("message", "Proceed to payment");
//
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//    
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
//            LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime, // Added times
//            DeliveryOption deliveryOption, Long deliveryAddressId
//    ) {
//        if (userId == null) {
//            throw new RuntimeException("User ID is required to create an order after payment. Please log in.");
//        }
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//
//        if (cartItems.isEmpty()) {
//            throw new RuntimeException("Cart is empty. Cannot create an order after payment.");
//        }
//        BigDecimal calculatedTotalCost = BigDecimal.ZERO;
//
//        long rentalDays = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
//
//        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        for (CartItem item : cartItems) {
//            Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() + ". Manual intervention/refund required.");
//            }
//
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//            calculatedTotalCost = calculatedTotalCost.add(itemPrice);
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        calculatedTotalCost = calculatedTotalCost.add(securityDeposit);
//
//        DeliveryAddress deliveryAddress = null;
//        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//            if (deliveryAddressId == null) {
//                throw new RuntimeException("Delivery address ID is required for home delivery.");
//            }
//            deliveryAddress = deliveryAddressRepo.findById(deliveryAddressId)
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + deliveryAddressId));
//            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
//                throw new RuntimeException("Selected delivery address is outside the delivery range.");
//            }
//
//            BigDecimal currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
//            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new RuntimeException("Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
//            }
//
//            calculatedTotalCost = calculatedTotalCost.add(currentDeliveryCharge);
//        }
//        if (amountPaid.compareTo(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP)) != 0) {
//            System.err.println("Amount paid mismatch! Expected: " + calculatedTotalCost.setScale(2, RoundingMode.HALF_UP) + ", Received: " + amountPaid);
//            throw new RuntimeException("Payment amount mismatch. Please contact support.");
//        }
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setDeliveryAddress(deliveryAddress);
//        order.setRentalDate(rentalDate);
//        order.setReturnDate(returnDate);
//        order.setRentalStartTime(rentalStartTime);
//        order.setRentalEndTime(rentalEndTime);
//        order.setTotalCost(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP));
//        order.setDeliveryOption(deliveryOption);
//        order.setStripeSessionId(stripeSessionId);
//        order.setStripePaymentIntentId(stripePaymentIntentId);
//        order.setRentalStatus(RentalStatus.PAYMENT_SUCCESSFUL);
//        order.setSecurityDeposit(securityDeposit);
//
//        rentalOrderRepo.save(order);
//
//        List<Map<String, Object>> emailOrderItems = new ArrayList<>();
//
//        for (CartItem item : cartItems) {
//            Product product = productRepo.findById(item.getProduct().getId())
//                    .orElseThrow(() -> new RuntimeException("Product not found."));
//
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//
//            RentalOrderItem orderItem = new RentalOrderItem();
//            orderItem.setRentalOrder(order);
//            orderItem.setProduct(product);
//            orderItem.setQuantity(item.getQuantity());
//
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//
//            orderItem.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//            rentalOrderItemRepo.save(orderItem);
//
//            Map<String, Object> itemDetails = new HashMap<>();
//            itemDetails.put("productName", product.getName());
//            itemDetails.put("quantity", item.getQuantity());
//            itemDetails.put("rentalPrice", weeklyRentalRate.setScale(2, RoundingMode.HALF_UP));
//            itemDetails.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
//            emailOrderItems.add(itemDetails);
//        }
//        cartItemRepo.deleteByUser(order.getUser());
//
//        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            try {
//                assignAvailableDriverAutomatically(order, order.getRentalDate(), order.getReturnDate(), order.getRentalStartTime(), order.getRentalEndTime());
//                order.setRentalStatus(RentalStatus.CONFIRMED);
//            } catch (DriverNotAvailableException e) {
//                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//                System.err.println("No driver assigned automatically for order " + order.getId() + ": " + e.getMessage());
//            }
//        } else {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        try {
//            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailOrderItems);
//        } catch (Exception e) {
//            System.err.println("Failed to send order confirmation email for order " + order.getId() + ": " + e.getMessage());
//        }
//        Map<String, Object> result = new HashMap<>();
//        result.put("orderId", order.getId());
//        result.put("status", order.getRentalStatus().name());
//        result.put("securityDeposit", securityDeposit);
//        return result;
//    }
//
//    private void assignAvailableDriverAutomatically(RentalOrder order, LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime) {
//       
//        List<Driver> candidateDrivers = driverRepo.findAvailableDriversForPeriod(rentalDate, returnDate);
//
//        for (LocalDate date = rentalDate; !date.isAfter(returnDate); date = date.plusDays(1)) {
//            final LocalDate currentDate = date;
//            candidateDrivers = candidateDrivers.stream()
//                    .filter(driver -> isDriverAvailableAtTime(driver, currentDate, rentalStartTime, rentalEndTime))
//                    .collect(Collectors.toList());
//            if (candidateDrivers.isEmpty()) {
//                throw new DriverNotAvailableException("No available drivers found for the period with required time slots: " + rentalDate + " " + rentalStartTime + " to " + returnDate + " " + rentalEndTime);
//            }
//        }
//
//        if (candidateDrivers.isEmpty()) {
//            throw new DriverNotAvailableException("No available drivers found for the period with required time slots: " + rentalDate + " " + rentalStartTime + " to " + returnDate + " " + rentalEndTime);
//        }
//        Driver assignedDriver = candidateDrivers.get(0);
//        order.setDriver(assignedDriver);
//        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
//            return ResponseEntity.badRequest().body("Driver assignment is only applicable for HOME_DELIVERY orders.");
//        }
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//
//        LocalDate rentalDate = order.getRentalDate();
//        LocalDate returnDate = order.getReturnDate();
//        LocalTime rentalStartTime = order.getRentalStartTime();
//        LocalTime rentalEndTime = order.getRentalEndTime();
//
//        boolean driverTrulyAvailable = true;
//        for (LocalDate date = rentalDate; !date.isAfter(returnDate); date = date.plusDays(1)) {
//            if (!isDriverAvailableAtTime(driver, date, rentalStartTime, rentalEndTime)) {
//                driverTrulyAvailable = false;
//                break;
//            }
//        }
//
//        if (!driverTrulyAvailable) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
//                    order.getRentalDate() + " " + order.getRentalStartTime() + " to " + order.getReturnDate() + " " + order.getRentalEndTime() + ") with the specified time slots.");
//        }
//
//        order.setDriver(driver);
//        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Driver " + driver.getFirstName() + " (ID: " + driverId + ") assigned to order " + orderId + " successfully.");
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime requiredStartTime, LocalTime requiredEndTime) {
//        boolean hasGeneralAvailability = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> (!date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())) &&
//                                (requiredStartTime.isAfter(av.getStartTime()) || requiredStartTime.equals(av.getStartTime())) &&
//                                (requiredEndTime.isBefore(av.getEndTime()) || requiredEndTime.equals(av.getEndTime()))
//                );
//
//        if (!hasGeneralAvailability) {
//            return false;
//        }
//        boolean hasUnavailabilityOverlap = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo()) &&
//                        (
//                            (un.getUnavailableFromTime() == null && un.getUnavailableToTime() == null) ||
//                            (
//                                (requiredStartTime.isBefore(un.getUnavailableToTime()) || requiredStartTime.equals(un.getUnavailableToTime())) &&
//                                (requiredEndTime.isAfter(un.getUnavailableFromTime()) || requiredEndTime.equals(un.getUnavailableFromTime()))
//                            )
//                        )
//                );
//
//        return !hasUnavailabilityOverlap;
//    }
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate date) {
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//
//        Set<LocalTime> availableTimes = new TreeSet<>();
//        LocalTime startOfDay = LocalTime.MIDNIGHT;
//        LocalTime endOfDay = LocalTime.MAX.truncatedTo(ChronoUnit.MINUTES);
//
//        for (LocalTime time = startOfDay; time.isBefore(endOfDay); time = time.plusMinutes(30)) {
//            availableTimes.add(time);
//        }
//        Set<LocalTime> filteredByAvailability = new TreeSet<>();
//        for (DriverAvailability av : driver.getDriverAvailabilities()) {
//            if (!date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())) {
//                LocalTime currentBlockStart = av.getStartTime();
//                while (currentBlockStart.isBefore(av.getEndTime()) || currentBlockStart.equals(av.getEndTime())) {
//                    if (availableTimes.contains(currentBlockStart)) {
//                        filteredByAvailability.add(currentBlockStart);
//                    }
//                    currentBlockStart = currentBlockStart.plusMinutes(30);
//                }
//            }
//        }
//        if (filteredByAvailability.isEmpty()) {
//            return ResponseBuilder.build(HttpStatus.OK, "No general availability found for this date.", Collections.emptyList());
//        }
//        for (DriverUnavailability un : driver.getDriverUnavailabilities()) {
//            if (!date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo())) {
//                if (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null) {
//                    return ResponseBuilder.build(HttpStatus.OK, "Driver is unavailable all day on " + date, Collections.emptyList());
//                } else {
//                    LocalTime currentBlockStart = un.getUnavailableFromTime().truncatedTo(ChronoUnit.MINUTES);
//                    LocalTime unavailableEnd = un.getUnavailableToTime().truncatedTo(ChronoUnit.MINUTES);
//                    while (currentBlockStart.isBefore(unavailableEnd) || currentBlockStart.equals(unavailableEnd)) {
//                        filteredByAvailability.remove(currentBlockStart);
//                        currentBlockStart = currentBlockStart.plusMinutes(30);
//                    }
//                }
//            }
//        }
//        List<Map<String, LocalTime>> consolidatedSlots = new ArrayList<>();
//        if (filteredByAvailability.isEmpty()) {
//            return ResponseBuilder.build(HttpStatus.OK, "No available slots found for this date.", Collections.emptyList());
//        }
//
//        List<LocalTime> sortedAvailableTimes = new ArrayList<>(filteredByAvailability);
//        LocalTime currentRangeStart = sortedAvailableTimes.get(0);
//        LocalTime currentRangeEnd = sortedAvailableTimes.get(0).plusMinutes(30);
//
//        for (int i = 1; i < sortedAvailableTimes.size(); i++) {
//            LocalTime nextSlot = sortedAvailableTimes.get(i);
//            if (nextSlot.equals(currentRangeEnd)) {
//                currentRangeEnd = nextSlot.plusMinutes(30);
//            } else {
//                Map<String, LocalTime> range = new HashMap<>();
//                range.put("startTime", currentRangeStart);
//                range.put("endTime", currentRangeEnd);
//                consolidatedSlots.add(range);
//
//                currentRangeStart = nextSlot;
//                currentRangeEnd = nextSlot.plusMinutes(30);
//            }
//        }
//        Map<String, LocalTime> lastRange = new HashMap<>();
//        lastRange.put("startTime", currentRangeStart);
//        lastRange.put("endTime", currentRangeEnd);
//        consolidatedSlots.add(lastRange);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Available time slots retrieved for driver on " + date, consolidatedSlots);
//    }
//
//
//    @Override
//    public ResponseEntity<RentalOrderDTO> getRentalOrderById(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .map(this::mapEntityToDto)
//                .map(dto -> new ResponseEntity<>(dto, HttpStatus.OK))
//                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
//    }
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
//    @Override
//    public ResponseEntity<Map<String, Object>> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate) {
//        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
//        Pageable pageable = PageRequest.of(page, size, sort);
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//            if (status != null && !status.isEmpty()) {
//                predicates.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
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
//        Page<RentalOrder> rentalOrderPage = rentalOrderRepo.findAll(spec, pageable);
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
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        try {
//            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
//            order.setRentalStatus(status);
//            rentalOrderRepo.save(order);
//            return ResponseEntity.ok("Rental order status updated to " + newStatus);
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest().body("Invalid status: " + newStatus + ". Valid statuses are: " +
//                    java.util.Arrays.toString(RentalStatus.values()));
//        }
//    }
//    @Override
//    @Transactional
//    public ResponseEntity<String> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (order.getRentalStatus() == RentalStatus.RETURNED) {
//            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
//        }
//        order.setActualReturnDate(LocalDate.now(java.time.ZoneId.of("America/New_York")));
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        order.setRentalStatus(RentalStatus.RETURNED);
//        rentalOrderRepo.save(order);
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            Product product = item.getProduct();
//            product.setAvailableQuantity(product.getAvailableQuantity() + item.getQuantity());
//            productRepo.save(product);
//        }
//        String responseMessage = "Rental order " + orderId + " returned successfully.";
//        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
//            responseMessage += " A late fee of $" + lateFee.setScale(2, RoundingMode.HALF_UP) + " has been applied.";
//        }
//        return ResponseEntity.ok(responseMessage);
//    }
//    @Override
//    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        if (damageReport != null) {
//            order.setDamageReport(damageReport);
//        }
//        if (lateFee != null) {
//            order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (feedback != null) {
//            order.setFeedback(feedback);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Rental order details updated successfully for order " + orderId + ".");
//    }
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) {
//            return BigDecimal.ZERO;
//        }
//        long weeksLate = (long) Math.ceil((double) daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) {
//            weeksLate = 1; // If less than a full week late, still charge for a week's worth of late fees
//        }
//        long originalRentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//        long originalRentalWeeks = (long) Math.ceil((double) originalRentalDays / 7.0);
//        BigDecimal baseWeeklyRentalRate = calculateWeeklyRentalRate(originalRentalWeeks);
//
//
//        BigDecimal totalBaseCostPerWeek = BigDecimal.ZERO;
//        for (RentalOrderItem item : rentalOrderItemRepo.findByRentalOrder(order)) {
//            totalBaseCostPerWeek = totalBaseCostPerWeek.add(
//                    baseWeeklyRentalRate.multiply(BigDecimal.valueOf(item.getQuantity()))
//            );
//        }
//        return totalBaseCostPerWeek.multiply(BigDecimal.valueOf(weeksLate))
//                .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
//                .setScale(2, RoundingMode.HALF_UP);
//    }
//    private RentalOrderDTO mapEntityToDto(RentalOrder rentalOrder) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(rentalOrder.getId());
//        dto.setUserId(rentalOrder.getUser() != null ? rentalOrder.getUser().getId() : null);
//        dto.setDeliveryAddressId(rentalOrder.getDeliveryAddress() != null ? rentalOrder.getDeliveryAddress().getId() : null);
//        dto.setDriverId(rentalOrder.getDriver() != null ? rentalOrder.getDriver().getId() : null);
//        dto.setRentalDate(rentalOrder.getRentalDate());
//        dto.setReturnDate(rentalOrder.getReturnDate());
//        dto.setRentalStartTime(rentalOrder.getRentalStartTime()); 
//        dto.setRentalEndTime(rentalOrder.getRentalEndTime()); 
//        dto.setActualReturnDate(rentalOrder.getActualReturnDate());
//        dto.setDeliveryOption(rentalOrder.getDeliveryOption());
//        dto.setTotalCost(rentalOrder.getTotalCost());
//        dto.setDeliveryStatus(rentalOrder.getRentalStatus());
//        dto.setDamageReport(rentalOrder.getDamageReport());
//        dto.setLateFee(rentalOrder.getLateFee());
//        dto.setFeedback(rentalOrder.getFeedback());
//        dto.setSecurityDeposit(rentalOrder.getSecurityDeposit());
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
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            return BigDecimal.ZERO;
//        }
//        Optional<StoreLocation> nearestStore = storeLocations.stream()
//                .min(Comparator.comparingDouble(store ->
//                        calculateDistance(store.getLatitude(), store.getLongitude(), deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//                ));
//
//        if (nearestStore.isEmpty()) {
//            return BigDecimal.valueOf(-1);
//        }
//
//        double distance = calculateDistance(
//                nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
//                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//    }
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//
//        double a = Math.pow(Math.sin(dLat / 2), 2) +
//                Math.cos(rLat1) * Math.cos(rLat2) *
//                Math.pow(Math.sin(dLon / 2), 2);
//
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//
//        return EARTH_RADIUS_MILES * c;
//    }
//    private BigDecimal calculateWeeklyRentalRate(long rentalWeeks) {
//        return weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .map(WeeklyRate::getRate)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//    }
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> productCategories = cartItems.stream()
//                .map(item -> item.getProduct().getCategory())
//                .collect(Collectors.toSet());
//
//        BigDecimal totalSecurityDeposit = BigDecimal.ZERO;
//        List<CostManagement> costConfigurations = costManagementRepo.findByCategoryIn(productCategories);
//        if (costConfigurations.isEmpty()) {
//            System.out.println("Warning: No security deposit configuration found for any product categories. Defaulting to 0.");
//            return BigDecimal.ZERO;
//        }
//        for (String category : productCategories) {
//            Optional<CostManagement> config = costConfigurations.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(category))
//                    .findFirst();
//
//            BigDecimal categoryDeposit = config.map(CostManagement::getSecurityDeposit).orElse(BigDecimal.ZERO);
//            totalSecurityDeposit = totalSecurityDeposit.add(categoryDeposit);
//        }
//        return totalSecurityDeposit;
//    }
//}


//================================NEW=============================


package com.rental.serviceimpl;

import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.entity.*;
import com.rental.enums.DeliveryOption;
import com.rental.enums.RentalStatus;
import com.rental.globalexception.DriverNotAvailableException;
import com.rental.globalexception.InsufficientStockException;
import com.rental.repository.*;
import com.rental.service.DeliveryAddressService;
import com.rental.service.EmailService;
import com.rental.service.RentalService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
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
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RentalServiceImpl implements RentalService {

    @Autowired
    private WeeklyRateRepository weeklyRateRepo;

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
    private StoreLocationRepository storeLocationRepo;

    @Autowired
    private DeliveryDistanceRateRepository deliveryDistanceRateRepo;

    @Autowired
    private EmailService emailService;

    @Autowired
    private CostManagementRepository costManagementRepo;

    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
    private static final double EARTH_RADIUS_MILES = 3958.8;

    @Override
    @Transactional
    public ResponseEntity<Map<String, Object>> initiateRentalOrder(RentalOrderRequest request) {
        if (request.getUserId() == null) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "User ID is required to initiate a rental order. Please log in.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        }

        User user = userRepo.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);

        if (cartItems.isEmpty()) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Cart is empty. Cannot initiate an order.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/New_York"));
        if (request.getRentalDate() == null || request.getReturnDate() == null ||
                request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        // Validate rental times
        if (request.getRentalStartTime() == null || request.getRentalEndTime() == null ||
                request.getRentalStartTime().isAfter(request.getRentalEndTime())) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid rental times. Rental start time must be before rental end time.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            if (product.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
            }
        }
        BigDecimal totalCost = BigDecimal.ZERO;

        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);

        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);

        BigDecimal itemPrice = BigDecimal.ZERO;
        
//        int quantity=0;
//
//        for (CartItem item : cartItems) {
//        	
//        	quantity+=item.getQuantity();
//        	
//            itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(quantity));
//            totalCost = totalCost.add(itemPrice);
//        }

        int quantity = 0;

        for (CartItem item : cartItems) {
            int itemQty = item.getQuantity();
            quantity += itemQty;

            BigDecimal productTotal = weeklyRentalRate.multiply(BigDecimal.valueOf(itemQty));
            itemPrice = itemPrice.add(productTotal);
        }

        totalCost = totalCost.add(itemPrice);

        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        totalCost = totalCost.add(securityDeposit);

        BigDecimal currentDeliveryCharge = BigDecimal.ZERO;

        DeliveryAddress deliveryAddress = null;

        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            if (request.getDeliveryAddressId() == null) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Delivery address ID is required for home delivery.");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));

            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }

            currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }
            totalCost = totalCost.add(currentDeliveryCharge);
        }

        Map<String, Object> deliveryAddressDetails = new HashMap<>();
        if (deliveryAddress != null) {
            deliveryAddressDetails.put("street", deliveryAddress.getStreet());
            deliveryAddressDetails.put("city", deliveryAddress.getCity());
            deliveryAddressDetails.put("state", deliveryAddress.getState());
            deliveryAddressDetails.put("zipCode", deliveryAddress.getZipCode());
        }

        List<WeeklyRate> weeklyRates = weeklyRateRepo.findAll().stream()
                .filter(rate -> rate.getWeek() <= rentalWeeks)
                .sorted(Comparator.comparingInt(WeeklyRate::getWeek))
                .collect(Collectors.toList());

        List<Map<String, Object>> weeklyRateBreakdown = weeklyRates.stream()
                .map(rate -> {
                    Map<String, Object> rateMap = new HashMap<>();
                    rateMap.put("weekNumber", rate.getWeek());
                    rateMap.put("rate", rate.getRate().setScale(2, RoundingMode.HALF_UP));
                    return rateMap;
                })
                .collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        response.put("deliveryCharge", currentDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
        response.put("rentalDate", request.getRentalDate().toString());
        response.put("returnDate", request.getReturnDate().toString());
        response.put("rentalStartTime", request.getRentalStartTime().toString());
        response.put("rentalEndTime", request.getRentalEndTime().toString());
        response.put("weeklyRateBreakdown", weeklyRateBreakdown);
        response.put("rentalWeeks", rentalWeeks);
        response.put("totalweeklyRentalRate", itemPrice.setScale(2, RoundingMode.HALF_UP));
        response.put("Quantity",quantity);
        response.put("deliveryOption", request.getDeliveryOption().name());
        response.put("deliveryAddress", deliveryAddressDetails);
        response.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
        response.put("message", "Proceed to payment");

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @Override
    @Transactional
    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
            LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime,
            DeliveryOption deliveryOption, Long deliveryAddressId
    ) {
        if (userId == null) {
            throw new RuntimeException("User ID is required to create an order after payment. Please log in.");
        }

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);

        if (cartItems.isEmpty()) {
            throw new RuntimeException("Cart is empty. Cannot create an order after payment.");
        }
        BigDecimal calculatedTotalCost = BigDecimal.ZERO;

        long rentalDays = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);

        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);

        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            if (product.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() + ". Manual intervention/refund required.");
            }

            BigDecimal itemPrice = weeklyRentalRate
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            calculatedTotalCost = calculatedTotalCost.add(itemPrice);
        }

        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        calculatedTotalCost = calculatedTotalCost.add(securityDeposit);

        DeliveryAddress deliveryAddress = null;
        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            if (deliveryAddressId == null) {
                throw new RuntimeException("Delivery address ID is required for home delivery.");
            }
            deliveryAddress = deliveryAddressRepo.findById(deliveryAddressId)
                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + deliveryAddressId));
            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
                throw new RuntimeException("Selected delivery address is outside the delivery range.");
            }

            BigDecimal currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
            }

            calculatedTotalCost = calculatedTotalCost.add(currentDeliveryCharge);
        }
        if (amountPaid.compareTo(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP)) != 0) {
            System.err.println("Amount paid mismatch! Expected: " + calculatedTotalCost.setScale(2, RoundingMode.HALF_UP) + ", Received: " + amountPaid);
            throw new RuntimeException("Payment amount mismatch. Please contact support.");
        }
        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setDeliveryAddress(deliveryAddress);
        order.setRentalDate(rentalDate);
        order.setReturnDate(returnDate);
        order.setRentalStartTime(rentalStartTime);
        order.setRentalEndTime(rentalEndTime);
        order.setTotalCost(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP));
        order.setDeliveryOption(deliveryOption);
        order.setStripeSessionId(stripeSessionId);
        order.setStripePaymentIntentId(stripePaymentIntentId);
        order.setSecurityDeposit(securityDeposit);

        // *** AUTOMATIC DRIVER ASSIGNMENT POST-PAYMENT ***
        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            try {
                // Find and assign *a* driver who is available for the exact final times
                Driver assignedDriver = findAndAssignDriverForOrder(order.getRentalDate(), order.getReturnDate(),
                        order.getRentalStartTime(), order.getRentalEndTime());
                order.setDriver(assignedDriver);
                order.setRentalStatus(RentalStatus.CONFIRMED);
                System.out.println("Automated Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
            } catch (DriverNotAvailableException e) {
                order.setRentalStatus(RentalStatus.PENDING_DISPATCH); // No driver found
                System.err.println("No driver assigned automatically for order " + order.getId() + ": " + e.getMessage());
            }
        } else {
            // For SELF_PICKUP, no driver needed
            order.setRentalStatus(RentalStatus.CONFIRMED);
        }

        rentalOrderRepo.save(order);

        List<Map<String, Object>> emailOrderItems = new ArrayList<>();

        for (CartItem item : cartItems) {
            Product product = productRepo.findById(item.getProduct().getId())
                    .orElseThrow(() -> new RuntimeException("Product not found."));

            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
            productRepo.save(product);

            RentalOrderItem orderItem = new RentalOrderItem();
            orderItem.setRentalOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(item.getQuantity());

            BigDecimal itemPrice = weeklyRentalRate
                    .multiply(BigDecimal.valueOf(item.getQuantity()));

            orderItem.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
            rentalOrderItemRepo.save(orderItem);

            Map<String, Object> itemDetails = new HashMap<>();
            itemDetails.put("productName", product.getName());
            itemDetails.put("quantity", item.getQuantity());
            itemDetails.put("rentalPrice", weeklyRentalRate.setScale(2, RoundingMode.HALF_UP));
            itemDetails.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
            emailOrderItems.add(itemDetails);
        }
        cartItemRepo.deleteByUser(order.getUser());

        try {
            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailOrderItems);
        } catch (Exception e) {
            System.err.println("Failed to send order confirmation email for order " + order.getId() + ": " + e.getMessage());
        }
        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("status", order.getRentalStatus().name());
        result.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null); // Return assigned driver ID
        return result;
    }

    /**
     * Finds and returns a driver who is available for the *entire specified rental period and time slots*.
     * Throws DriverNotAvailableException if no such driver is found.
     */
    private Driver findAndAssignDriverForOrder(LocalDate rentalDate, LocalDate returnDate,
                                               LocalTime rentalStartTime, LocalTime rentalEndTime) {
        List<Driver> allDrivers = driverRepo.findAll();
        List<Driver> eligibleDrivers = new ArrayList<>();

        for (Driver driver : allDrivers) {
            boolean driverTrulyAvailableForPeriod = true;
            for (LocalDate date = rentalDate; !date.isAfter(returnDate); date = date.plusDays(1)) {
                if (!isDriverAvailableAtTime(driver, date, rentalStartTime, rentalEndTime)) {
                    driverTrulyAvailableForPeriod = false;
                    break;
                }
            }
            if (driverTrulyAvailableForPeriod) {
                eligibleDrivers.add(driver);
            }
        }

        if (eligibleDrivers.isEmpty()) {
            throw new DriverNotAvailableException("No drivers found available for the entire rental period (" +
                    rentalDate + " " + rentalStartTime + " to " + returnDate + " " + rentalEndTime + ").");
        }

        // Simple selection: pick the first eligible driver.
        // In a real application, you might add more sophisticated logic here (e.g., closest, least busy).
        return eligibleDrivers.get(0);
    }


    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime requiredStartTime, LocalTime requiredEndTime) {
        boolean hasGeneralAvailability = driver.getDriverAvailabilities().stream()
                .anyMatch(av -> (!date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())) &&
                                (requiredStartTime.isAfter(av.getStartTime()) || requiredStartTime.equals(av.getStartTime())) &&
                                (requiredEndTime.isBefore(av.getEndTime()) || requiredEndTime.equals(av.getEndTime()))
                );

        if (!hasGeneralAvailability) {
            return false;
        }
        boolean hasUnavailabilityOverlap = driver.getDriverUnavailabilities().stream()
                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo()) &&
                        (
                            (un.getUnavailableFromTime() == null && un.getUnavailableToTime() == null) ||
                            (
                                (requiredStartTime.isBefore(un.getUnavailableToTime()) || requiredStartTime.equals(un.getUnavailableToTime())) &&
                                (requiredEndTime.isAfter(un.getUnavailableFromTime()) || requiredEndTime.equals(un.getUnavailableFromTime()))
                            )
                        )
                );

        return !hasUnavailabilityOverlap;
    }

    @Override // NEW method for consolidated availability across all drivers
    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
        }

        List<Driver> allDrivers = driverRepo.findAll();
        Map<String, Set<LocalTime>> allDriversAvailableSlotsByDate = new HashMap<>();

        // Initialize map with empty TreeSets for all dates in range
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            allDriversAvailableSlotsByDate.put(date.toString(), new TreeSet<>());
        }

        // Iterate through each driver to gather their individual 30-min slots
        for (Driver driver : allDrivers) {
            for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
                Set<LocalTime> driverAvailableSlotsForDay = new TreeSet<>();
                LocalTime startOfDay = LocalTime.MIDNIGHT;
                LocalTime endOfDay = LocalTime.MAX.truncatedTo(ChronoUnit.MINUTES);

                // Start with all potential 30-min slots for the day
                for (LocalTime time = startOfDay; !time.isAfter(endOfDay); time = time.plusMinutes(30)) {
                    driverAvailableSlotsForDay.add(time);
                }

                // Filter by driver's general availability for the date
                Set<LocalTime> filteredByAvailability = new TreeSet<>();
                for (DriverAvailability av : driver.getDriverAvailabilities()) {
                    if (!date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())) {
                        LocalTime currentBlockStart = av.getStartTime();
                        while (currentBlockStart.isBefore(av.getEndTime()) || currentBlockStart.equals(av.getEndTime())) {
                            if (driverAvailableSlotsForDay.contains(currentBlockStart)) {
                                filteredByAvailability.add(currentBlockStart);
                            }
                            currentBlockStart = currentBlockStart.plusMinutes(30);
                        }
                    }
                }

                // If no general availability, no need to check unavailabilities for this driver on this day
                if (filteredByAvailability.isEmpty()) {
                    continue; // Skip to next driver or next date
                }

                // Filter by driver's unavailabilities for the date
                for (DriverUnavailability un : driver.getDriverUnavailabilities()) {
                    if (!date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo())) {
                        if (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null) {
                            // Driver is unavailable all day
                            filteredByAvailability.clear();
                            break;
                        } else {
                            LocalTime currentBlockStart = un.getUnavailableFromTime().truncatedTo(ChronoUnit.MINUTES);
                            LocalTime unavailableEnd = un.getUnavailableToTime().truncatedTo(ChronoUnit.MINUTES);
                            while (currentBlockStart.isBefore(unavailableEnd) || currentBlockStart.equals(unavailableEnd)) {
                                filteredByAvailability.remove(currentBlockStart);
                                currentBlockStart = currentBlockStart.plusMinutes(30);
                            }
                        }
                    }
                }
                // Add this driver's remaining available slots to the consolidated map for the date
                allDriversAvailableSlotsByDate.get(date.toString()).addAll(filteredByAvailability);
            }
        }

        // Now, consolidate the 30-min slots into continuous ranges for each date
        Map<String, List<Map<String, LocalTime>>> finalConsolidatedSlots = new HashMap<>();
        for (Map.Entry<String, Set<LocalTime>> entry : allDriversAvailableSlotsByDate.entrySet()) {
            String dateString = entry.getKey();
            Set<LocalTime> availableSlotsForDate = entry.getValue();

            List<Map<String, LocalTime>> consolidatedSlotsForDay = new ArrayList<>();
            if (!availableSlotsForDate.isEmpty()) {
                List<LocalTime> sortedAvailableTimes = new ArrayList<>(availableSlotsForDate);
                Collections.sort(sortedAvailableTimes);

                LocalTime currentRangeStart = sortedAvailableTimes.get(0);
                LocalTime currentRangeEnd = sortedAvailableTimes.get(0).plusMinutes(30);

                for (int i = 1; i < sortedAvailableTimes.size(); i++) {
                    LocalTime nextSlot = sortedAvailableTimes.get(i);
                    if (nextSlot.equals(currentRangeEnd)) {
                        currentRangeEnd = nextSlot.plusMinutes(30);
                    } else {
                        Map<String, LocalTime> range = new HashMap<>();
                        range.put("startTime", currentRangeStart);
                        range.put("endTime", currentRangeEnd);
                        consolidatedSlotsForDay.add(range);

                        currentRangeStart = nextSlot;
                        currentRangeEnd = nextSlot.plusMinutes(30);
                    }
                }
                Map<String, LocalTime> lastRange = new HashMap<>();
                lastRange.put("startTime", currentRangeStart);
                lastRange.put("endTime", currentRangeEnd);
                consolidatedSlotsForDay.add(lastRange);
            }
            finalConsolidatedSlots.put(dateString, consolidatedSlotsForDay);
        }

        if (finalConsolidatedSlots.values().stream().allMatch(List::isEmpty)) {
            return ResponseBuilder.build(HttpStatus.OK, "No consolidated available slots found for the specified date range.", Collections.emptyMap());
        }

        return ResponseBuilder.build(HttpStatus.OK, "Consolidated available time slots retrieved for selected dates.", finalConsolidatedSlots);
    }


    @Override // Existing method, possibly for admin or specific driver queries
    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate) {
        Driver driver = driverRepo.findById(driverId)
                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));

        Map<String, List<Map<String, LocalTime>>> availableSlotsByDate = new HashMap<>();

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            Set<LocalTime> potentialSlotsForDay = new TreeSet<>();
            LocalTime startOfDay = LocalTime.MIDNIGHT;
            LocalTime endOfDay = LocalTime.MAX.truncatedTo(ChronoUnit.MINUTES);

            for (LocalTime time = startOfDay; !time.isAfter(endOfDay); time = time.plusMinutes(30)) {
                potentialSlotsForDay.add(time);
            }

            Set<LocalTime> filteredByAvailability = new TreeSet<>();
            for (DriverAvailability av : driver.getDriverAvailabilities()) {
                if (!date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())) {
                    LocalTime currentBlockStart = av.getStartTime();
                    while (currentBlockStart.isBefore(av.getEndTime()) || currentBlockStart.equals(av.getEndTime())) {
                        if (potentialSlotsForDay.contains(currentBlockStart)) {
                            filteredByAvailability.add(currentBlockStart);
                        }
                        currentBlockStart = currentBlockStart.plusMinutes(30);
                    }
                }
            }

            if (filteredByAvailability.isEmpty()) {
                availableSlotsByDate.put(date.toString(), Collections.emptyList());
                continue;
            }

            for (DriverUnavailability un : driver.getDriverUnavailabilities()) {
                if (!date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo())) {
                    if (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null) {
                        filteredByAvailability.clear();
                        break;
                    } else {
                        LocalTime currentBlockStart = un.getUnavailableFromTime().truncatedTo(ChronoUnit.MINUTES);
                        LocalTime unavailableEnd = un.getUnavailableToTime().truncatedTo(ChronoUnit.MINUTES);
                        while (currentBlockStart.isBefore(unavailableEnd) || currentBlockStart.equals(unavailableEnd)) {
                            filteredByAvailability.remove(currentBlockStart);
                            currentBlockStart = currentBlockStart.plusMinutes(30);
                        }
                    }
                }
            }

            List<Map<String, LocalTime>> consolidatedSlots = new ArrayList<>();
            if (!filteredByAvailability.isEmpty()) {
                List<LocalTime> sortedAvailableTimes = new ArrayList<>(filteredByAvailability);
                Collections.sort(sortedAvailableTimes);

                LocalTime currentRangeStart = sortedAvailableTimes.get(0);
                LocalTime currentRangeEnd = sortedAvailableTimes.get(0).plusMinutes(30);

                for (int i = 1; i < sortedAvailableTimes.size(); i++) {
                    LocalTime nextSlot = sortedAvailableTimes.get(i);
                    if (nextSlot.equals(currentRangeEnd)) {
                        currentRangeEnd = nextSlot.plusMinutes(30);
                    } else {
                        Map<String, LocalTime> range = new HashMap<>();
                        range.put("startTime", currentRangeStart);
                        range.put("endTime", currentRangeEnd);
                        consolidatedSlots.add(range);

                        currentRangeStart = nextSlot;
                        currentRangeEnd = nextSlot.plusMinutes(30);
                    }
                }
                Map<String, LocalTime> lastRange = new HashMap<>();
                lastRange.put("startTime", currentRangeStart);
                lastRange.put("endTime", currentRangeEnd);
                consolidatedSlots.add(lastRange);
            }
            availableSlotsByDate.put(date.toString(), consolidatedSlots);
        }

        if (availableSlotsByDate.values().stream().allMatch(List::isEmpty)) {
            return ResponseBuilder.build(HttpStatus.OK, "No available slots found for the specified date range for this driver.", Collections.emptyMap());
        }

        return ResponseBuilder.build(HttpStatus.OK, "Available time slots retrieved for driver on selected dates.", availableSlotsByDate);
    }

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

        LocalDate rentalDate = order.getRentalDate();
        LocalDate returnDate = order.getReturnDate();
        LocalTime rentalStartTime = order.getRentalStartTime();
        LocalTime rentalEndTime = order.getRentalEndTime();

        boolean driverTrulyAvailable = true;
        for (LocalDate date = rentalDate; !date.isAfter(returnDate); date = date.plusDays(1)) {
            if (!isDriverAvailableAtTime(driver, date, rentalStartTime, rentalEndTime)) {
                driverTrulyAvailable = false;
                break;
            }
        }

        if (!driverTrulyAvailable) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
                    order.getRentalDate() + " " + order.getRentalStartTime() + " to " + order.getReturnDate() + " " + order.getRentalEndTime() + ") with the specified time slots.");
        }

        order.setDriver(driver);
        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
            order.setRentalStatus(RentalStatus.CONFIRMED);
        }
        rentalOrderRepo.save(order);
        return ResponseEntity.ok("Driver " + driver.getFirstName() + " (ID: " + driverId + ") assigned to order " + orderId + " successfully.");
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
            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate) {
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isEmpty()) {
                predicates.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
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
    @Override
    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
        try {
            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
            order.setRentalStatus(status);
            rentalOrderRepo.save(order);
            return ResponseEntity.ok("Rental order status updated to " + newStatus);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid status: " + newStatus + ". Valid statuses are: " +
                    java.util.Arrays.toString(RentalStatus.values()));
        }
    }
    @Override
    @Transactional
    public ResponseEntity<String> returnRentalOrder(Long orderId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));

        if (order.getRentalStatus() == RentalStatus.RETURNED) {
            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
        }
        order.setActualReturnDate(LocalDate.now(java.time.ZoneId.of("America/New_York")));
        BigDecimal lateFee = calculateLateFee(order);
        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
        order.setRentalStatus(RentalStatus.RETURNED);
        rentalOrderRepo.save(order);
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
    private BigDecimal calculateLateFee(RentalOrder order) {
        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
            return BigDecimal.ZERO;
        }
        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
        if (daysLate <= 0) {
            return BigDecimal.ZERO;
        }
        long weeksLate = (long) Math.ceil((double) daysLate / 7.0);
        if (weeksLate == 0 && daysLate > 0) {
            weeksLate = 1; // If less than a full week late, still charge for a week's worth of late fees
        }
        long originalRentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
        long originalRentalWeeks = (long) Math.ceil((double) originalRentalDays / 7.0);
        BigDecimal baseWeeklyRentalRate = calculateWeeklyRentalRate(originalRentalWeeks);


        BigDecimal totalBaseCostPerWeek = BigDecimal.ZERO;
        for (RentalOrderItem item : rentalOrderItemRepo.findByRentalOrder(order)) {
            totalBaseCostPerWeek = totalBaseCostPerWeek.add(
                    baseWeeklyRentalRate.multiply(BigDecimal.valueOf(item.getQuantity()))
            );
        }
        return totalBaseCostPerWeek.multiply(BigDecimal.valueOf(weeksLate))
                .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
                .setScale(2, RoundingMode.HALF_UP);
    }
    private RentalOrderDTO mapEntityToDto(RentalOrder rentalOrder) {
        RentalOrderDTO dto = new RentalOrderDTO();
        dto.setId(rentalOrder.getId());
        dto.setUserId(rentalOrder.getUser() != null ? rentalOrder.getUser().getId() : null);
        dto.setDeliveryAddressId(rentalOrder.getDeliveryAddress() != null ? rentalOrder.getDeliveryAddress().getId() : null);
        dto.setDriverId(rentalOrder.getDriver() != null ? rentalOrder.getDriver().getId() : null);
        dto.setRentalDate(rentalOrder.getRentalDate());
        dto.setReturnDate(rentalOrder.getReturnDate());
        dto.setRentalStartTime(rentalOrder.getRentalStartTime());
        dto.setRentalEndTime(rentalOrder.getRentalEndTime());
        dto.setActualReturnDate(rentalOrder.getActualReturnDate());
        dto.setDeliveryOption(rentalOrder.getDeliveryOption());
        dto.setTotalCost(rentalOrder.getTotalCost());
        dto.setDeliveryStatus(rentalOrder.getRentalStatus());
        dto.setDamageReport(rentalOrder.getDamageReport());
        dto.setLateFee(rentalOrder.getLateFee());
        dto.setFeedback(rentalOrder.getFeedback());
        dto.setSecurityDeposit(rentalOrder.getSecurityDeposit());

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
    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
        if (storeLocations.isEmpty()) {
            return BigDecimal.ZERO;
        }
        Optional<StoreLocation> nearestStore = storeLocations.stream()
                .min(Comparator.comparingDouble(store ->
                        calculateDistance(store.getLatitude(), store.getLongitude(), deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
                ));

        if (nearestStore.isEmpty()) {
            return BigDecimal.valueOf(-1);
        }

        double distance = calculateDistance(
                nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
        );

        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
                .filter(rate -> distance <= rate.getMaxMiles())
                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));

        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
    }
    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
        double rLat1 = Math.toRadians(lat1);
        double rLon1 = Math.toRadians(lon1);
        double rLat2 = Math.toRadians(lat2.doubleValue());
        double rLon2 = Math.toRadians(lon2.doubleValue());

        double dLat = rLat2 - rLat1;
        double dLon = rLon2 - rLon1;

        double a = Math.pow(Math.sin(dLat / 2), 2) +
                Math.cos(rLat1) * Math.cos(rLat2) *
                Math.pow(Math.sin(dLon / 2), 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_MILES * c;
    }
    private BigDecimal calculateWeeklyRentalRate(long rentalWeeks) {
        return weeklyRateRepo.findAll().stream()
                .filter(rate -> rate.getWeek() <= rentalWeeks)
                .map(WeeklyRate::getRate)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
        Set<String> productCategories = cartItems.stream()
                .map(item -> item.getProduct().getCategory())
                .collect(Collectors.toSet());

        BigDecimal totalSecurityDeposit = BigDecimal.ZERO;
        List<CostManagement> costConfigurations = costManagementRepo.findByCategoryIn(productCategories);
        if (costConfigurations.isEmpty()) {
            System.out.println("Warning: No security deposit configuration found for any product categories. Defaulting to 0.");
            return BigDecimal.ZERO;
        }
        for (String category : productCategories) {
            Optional<CostManagement> config = costConfigurations.stream()
                    .filter(c -> c.getCategory().equalsIgnoreCase(category))
                    .findFirst();

            BigDecimal categoryDeposit = config.map(CostManagement::getSecurityDeposit).orElse(BigDecimal.ZERO);
            totalSecurityDeposit = totalSecurityDeposit.add(categoryDeposit);
        }
        return totalSecurityDeposit;
    }
}
