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
//import java.util.stream.Collectors;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//	@Autowired
//	private WeeklyRateRepository weeklyRateRepo;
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
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    
////    private BigDecimal currentDeliveryCharge = BigDecimal.ZERO;
//    
////    private BigDecimal weeklyRentalRate=BigDecimal.ZERO;
//    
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
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//            request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(LocalDate.now())) {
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
//
//        BigDecimal totalCost = BigDecimal.ZERO;
//        
//        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7);
//        
//        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        for (CartItem item : cartItems) {
//            BigDecimal itemPrice = weeklyRentalRate
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//            totalCost = totalCost.add(itemPrice);
//        }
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
//            
//          BigDecimal currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
//            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) { 
//                 Map<String, Object> errorResponse = new HashMap<>();
//                 errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
//                 return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//            totalCost = totalCost.add(currentDeliveryCharge); 
//            
//        }
//        
//        Map<String, Object> response = new HashMap<>();
//        response.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
//        response.put("message", "Cart validated. Proceed to payment.");
//        response.put("userId", user.getId()); 
//        response.put("rentalDate", request.getRentalDate().toString()); 
//        response.put("returnDate", request.getReturnDate().toString());
//        response.put("deliveryOption", request.getDeliveryOption().name());
//        response.put("deliveryAddressId", request.getDeliveryAddressId());
//
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//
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
//
//        BigDecimal calculatedTotalCost = BigDecimal.ZERO;
//        
//        long rentalDays = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7);
//
//        for (CartItem item : cartItems) {
//             Product product = item.getProduct();
//            if (product.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() + ". Manual intervention/refund required.");
//            }
//            
//                BigDecimal itemWeeklyRate = calculateWeeklyRentalRate(rentalWeeks)
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//                calculatedTotalCost = calculatedTotalCost.add(itemWeeklyRate);
//            
//        }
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
//                 Map<String, Object> errorResponse = new HashMap<>();
//                 errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
//                 return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
//            }
//        
//            calculatedTotalCost = calculatedTotalCost.add(currentDeliveryCharge);
//        }
//
//        if (amountPaid.compareTo(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP)) != 0) {
//            System.err.println("Amount paid mismatch! Expected: " + calculatedTotalCost + ", Received: " + amountPaid);
//            throw new RuntimeException("Payment amount mismatch. Please contact support.");
//        }
//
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
//
//        rentalOrderRepo.save(order);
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
//            long itemRentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//            long itemRentalWeeks = (long) Math.ceil((double) itemRentalDays / 7);
//            
////            BigDecimal itemPrice = weeklyRentalRate
////                    .multiply(BigDecimal.valueOf(item.getQuantity()))
////                    .multiply(BigDecimal.valueOf(itemRentalWeeks));
//            
//            
//            BigDecimal itemPrice = calculateWeeklyRentalRate(rentalWeeks)
//                    .multiply(BigDecimal.valueOf(item.getQuantity()));
//            
//            orderItem.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//            rentalOrderItemRepo.save(orderItem);
//            
//            
//            
//        }
//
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
//        
//        Map<String, Object> result = new HashMap<>();
//        result.put("orderId", order.getId());
//        result.put("status", order.getRentalStatus().name());
//        return result;
//    }
//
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
//    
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
//            String status, Long userId, Long driverId, LocalDate rentalDate, LocalDate returnDate) {
//
//        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
//        Pageable pageable = PageRequest.of(page, size, sort);
//
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//
//            if (status != null && !status.isEmpty()) {
//                predicates.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase()))); // Use rentalStatus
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
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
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
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (order.getRentalStatus() == RentalStatus.RETURNED) {
//            return ResponseEntity.badRequest().body("Order " + orderId + " has already been returned.");
//        }
//
//        order.setActualReturnDate(LocalDate.now());
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        order.setRentalStatus(RentalStatus.RETURNED); 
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
//            responseMessage += " A late fee of $" + lateFee.setScale(2, RoundingMode.HALF_UP) + " has been applied.";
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
//        long weeksLate = (long) Math.ceil((double) daysLate / 7);
//        
////        BigDecimal baseWeeklyCostPerItem = weeklyRentalRate;
//        
//        BigDecimal baseWeeklyCostPerItem =calculateWeeklyRentalRate(weeksLate);
//
//        BigDecimal totalBaseWeeklyCost = BigDecimal.ZERO;
//        for (RentalOrderItem item : rentalOrderItemRepo.findByRentalOrder(order)) {
//            totalBaseWeeklyCost = totalBaseWeeklyCost.add(
//                baseWeeklyCostPerItem.multiply(BigDecimal.valueOf(item.getQuantity()))
//            );
//        }
//        
//        return totalBaseWeeklyCost.multiply(BigDecimal.valueOf(weeksLate)).multiply(LATE_FEE_PER_DAY_PERCENTAGE).setScale(2, RoundingMode.HALF_UP);
//    }
//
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
//    
//    
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//      
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            return BigDecimal.ZERO; 
//        }
//
//        Optional<StoreLocation> nearestDeliverableStore = storeLocations.stream()
//            .filter(store -> deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude()))
//            .min(Comparator.comparingDouble(store ->
//                calculateDistance(store.getLatitude(), store.getLongitude(), deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//            ));
//
//        if (nearestDeliverableStore.isEmpty()) {
//            return BigDecimal.valueOf(-1);
//        }
//
//        double distance = calculateDistance(
//            nearestDeliverableStore.get().getLatitude(), nearestDeliverableStore.get().getLongitude(),
//            deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//    }
//
//    private double calculateDistance(Double double1, Double double2, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(double1.doubleValue());
//        double rLon1 = Math.toRadians(double2.doubleValue());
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
//    
//    private BigDecimal calculateWeeklyRentalRate(long rentalWeeks) {
//        return weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .map(WeeklyRate::getRate)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//    }
//
//
//}
//
//



//==========================


//
//=======================

package com.rental.serviceimpl;

import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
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
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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

        // Changed for USA application - Eastern Time Zone
        LocalDate today = LocalDate.now(java.time.ZoneId.of("America/New_York"));
        if (request.getRentalDate() == null || request.getReturnDate() == null ||
            request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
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

        for (CartItem item : cartItems) {
            BigDecimal itemPrice = weeklyRentalRate
                    .multiply(BigDecimal.valueOf(item.getQuantity()));
            totalCost = totalCost.add(itemPrice);
        }
        
        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        totalCost = totalCost.add(securityDeposit);
     

        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            if (request.getDeliveryAddressId() == null) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Delivery address ID is required for home delivery.");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            DeliveryAddress deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));

            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }

            BigDecimal currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                 Map<String, Object> errorResponse = new HashMap<>();
                 errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
                 return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
            }
            totalCost = totalCost.add(currentDeliveryCharge);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
        response.put("securityDeposit", securityDeposit); // MODIFIED: No scale for Integer
        response.put("message", "Cart validated. Proceed to payment.");
        response.put("userId", user.getId());
        response.put("rentalDate", request.getRentalDate().toString());
        response.put("returnDate", request.getReturnDate().toString());
        response.put("deliveryOption", request.getDeliveryOption().name());
        response.put("deliveryAddressId", request.getDeliveryAddressId());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    @Override
    @Transactional
    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
        Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
        LocalDate rentalDate, LocalDate returnDate, DeliveryOption deliveryOption, Long deliveryAddressId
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
        order.setTotalCost(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP));
        order.setDeliveryOption(deliveryOption);
        order.setStripeSessionId(stripeSessionId);
        order.setStripePaymentIntentId(stripePaymentIntentId);
        order.setRentalStatus(RentalStatus.PAYMENT_SUCCESSFUL);
        order.setSecurityDeposit(securityDeposit); 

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

        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            try {
                assignAvailableDriverAutomatically(order);
                order.setRentalStatus(RentalStatus.CONFIRMED);
            } catch (DriverNotAvailableException e) {
                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
                System.err.println("No driver assigned automatically for order " + order.getId() + ": " + e.getMessage());
            }
        } else {
            order.setRentalStatus(RentalStatus.CONFIRMED);
        }
        rentalOrderRepo.save(order);

        try {
            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailOrderItems);
        } catch (Exception e) {
            System.err.println("Failed to send order confirmation email for order " + order.getId() + ": " + e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("status", order.getRentalStatus().name());
        result.put("securityDeposit", securityDeposit);
        return result;
    }

    private void assignAvailableDriverAutomatically(RentalOrder order) {
        LocalDate rentalDate = order.getRentalDate();
        LocalDate returnDate = order.getReturnDate();

        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(rentalDate, returnDate);

        if (availableDrivers.isEmpty()) {
            throw new DriverNotAvailableException("No available drivers found for the period: " + rentalDate + " to " + returnDate);
        }
        Driver assignedDriver = availableDrivers.get(0);
        order.setDriver(assignedDriver);
        System.out.println("Automated: Driver " + assignedDriver.getFirstName() + " (ID: " + assignedDriver.getId() + ") assigned to order " + order.getId() + " successfully.");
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

        List<Driver> availableDrivers = driverRepo.findAvailableDriversForPeriod(order.getRentalDate(), order.getReturnDate());
        if (!availableDrivers.contains(driver)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
                    order.getRentalDate() + " to " + order.getReturnDate() + ").");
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

        // Changed for USA application - Eastern Time Zone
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
    
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> productCategories = cartItems.stream()
//                .map(item -> item.getProduct().getCategory())
//                .collect(Collectors.toSet());
//
//        BigDecimal totalSecurityDeposit =BigDecimal.ZERO;
//
//        List<CostManagement> costConfigurations = costManagementRepo.findByCategoryIn(productCategories);
//
//        if (costConfigurations.isEmpty() && !productCategories.isEmpty()) {
//            throw new RuntimeException("No security deposit configuration found for any product categories in the cart.");
//        }
//
//        for (String category : productCategories) {
//            Optional<CostManagement> config = costConfigurations.stream()
//                .filter(c -> c.getCategory().equalsIgnoreCase(category))
//                .findFirst();
//            
//            if (config.isPresent()) {
//                if (config.get().getSecurityDeposit() != null) {
//                    totalSecurityDeposit = totalSecurityDeposit.add(config.get().getSecurityDeposit());
//                }
//            } else {
//                System.out.println("Warning: No security deposit configured for category: " + category + ". Assuming 0.");
//            }
//        }
//        
//        return totalSecurityDeposit;
//    }
    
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