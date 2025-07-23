//
//package com.rental.serviceimpl;'
//
//import com.rental.dto.RentalOrderDTO;
//
//import com.rental.dto.RentalOrderRequest;
//import com.rental.dto.ResponseBuilder;
//import com.rental.dto.SuccessResponse;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.DriverNotAvailableException;
//import com.rental.globalexception.InsufficientStockException;
//import com.rental.globalexception.InvalidDeliverySlotConfigException;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import jakarta.persistence.criteria.Predicate;
//
//import org.hibernate.Hibernate;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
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
//import jakarta.validation.Valid; // Ensure this import is present if using @Valid
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.time.format.DateTimeFormatter;
//import java.time.format.DateTimeParseException;
//import java.time.temporal.ChronoUnit;
//import java.util.*;
//import java.util.regex.Matcher;
//import java.util.regex.Pattern;
//import java.util.stream.Collectors;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    private static final Logger log = LoggerFactory.getLogger(RentalServiceImpl.class);
//
//    @Autowired
//    private DriverAvailabilityRepository driverAvailabilityRepo;
//
//    @Autowired
//    private DriverUnavailabilityRepository driverUnavailabilityRepo;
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
//    @Autowired
//    private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//
//    private DeliverySlotConfig getDeliverySlotConfig() {
//        List<DeliverySlotConfig> configs = deliverySlotConfigRepo.findAll();
//        if (configs.isEmpty()) {
//            log.error("No DeliverySlotConfig found in the database. Please configure delivery slots.");
//            throw new InvalidDeliverySlotConfigException("Delivery slot configuration not found. Please contact support.");
//        }
//        return configs.get(0); 
//    }
//
////    @Override
////    @Transactional
////    public ResponseEntity<Map<String, Object>> initiateRentalOrder(@Valid RentalOrderRequest request) { 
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
////        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")); // Changed to Asia/Kolkata for Hyderabad location
////        if (request.getRentalDate() == null || request.getReturnDate() == null ||
////                request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////        DeliverySlotConfig deliveryConfig = getDeliverySlotConfig();
////        LocalTime serviceStartTime = deliveryConfig.getDeliveryServicesStartTime();
////        LocalTime serviceEndTime = deliveryConfig.getDeliveryServicesEndTime();
////        int slotIntervalMinutes = deliveryConfig.getSlotInterval();
////
////        if (request.getRentalStartTime() == null || request.getRentalEndTime() == null ||
////            request.getRentalStartTime().isAfter(request.getRentalEndTime())) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Invalid rental times. Rental start time must be before rental end time.");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////        if (request.getRentalStartTime().isBefore(serviceStartTime) || request.getRentalEndTime().isAfter(serviceEndTime)) {
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Requested rental times (" + request.getRentalStartTime() + " - " + request.getRentalEndTime() +
////                    ") are outside the delivery service hours (" + serviceStartTime + " - " + serviceEndTime + ").");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////        long durationMinutes = ChronoUnit.MINUTES.between(request.getRentalStartTime(), request.getRentalEndTime());
////        if (durationMinutes <= 0 || durationMinutes % slotIntervalMinutes != 0) { // Added durationMinutes <= 0 check
////            Map<String, Object> errorResponse = new HashMap<>();
////            errorResponse.put("error", "Rental duration must be positive and in multiples of " + slotIntervalMinutes + " minutes. Requested duration is " + durationMinutes + " minutes.");
////            return ResponseEntity.badRequest().body(errorResponse);
////        }
////        for (CartItem item : cartItems) {
////            Product product = item.getProduct();
////            if (product.getAvailableQuantity() < item.getQuantity()) {
////                throw new InsufficientStockException("Insufficient stock for product: " + product.getName() +
////                        ". Available: " + product.getAvailableQuantity() + ", Requested: " + item.getQuantity());
////            }
////        }
////        BigDecimal totalCost = BigDecimal.ZERO;
////
////        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
////        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
////
////        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
////
////        BigDecimal itemPrice = BigDecimal.ZERO;
////
////        int quantity = 0;
////
////        for (CartItem item : cartItems) {
////            int itemQty = item.getQuantity();
////            quantity += itemQty;
////
////            BigDecimal productTotal = weeklyRentalRate.multiply(BigDecimal.valueOf(itemQty));
////            itemPrice = itemPrice.add(productTotal);
////        }
////
////        totalCost = totalCost.add(itemPrice);
////
////        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
////        totalCost = totalCost.add(securityDeposit);
////
////        BigDecimal currentDeliveryCharge = BigDecimal.ZERO;
////
////        DeliveryAddress deliveryAddress = null;
////
////        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
////            if (request.getDeliveryAddressId() == null) {
////                Map<String, Object> errorResponse = new HashMap<>();
////                errorResponse.put("error", "Delivery address ID is required for home delivery.");
////                return ResponseEntity.badRequest().body(errorResponse);
////            }
////            deliveryAddress = deliveryAddressRepo.findById(request.getDeliveryAddressId())
////                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
////
////            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
////                Map<String, Object> errorResponse = new HashMap<>();
////                errorResponse.put("error", "Selected delivery address is outside the delivery range.");
////                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
////            }
////
////            currentDeliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
////            if (currentDeliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
////                Map<String, Object> errorResponse = new HashMap<>();
////                errorResponse.put("error", "Could not determine delivery charge for the address. It might be outside all defined delivery rate ranges.");
////                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
////            }
////            totalCost = totalCost.add(currentDeliveryCharge);
////        }
////
////        Map<String, Object> deliveryAddressDetails = new HashMap<>();
////        if (deliveryAddress != null) {
////            deliveryAddressDetails.put("street", deliveryAddress.getStreet());
////            deliveryAddressDetails.put("city", deliveryAddress.getCity());
////            deliveryAddressDetails.put("state", deliveryAddress.getState());
////            deliveryAddressDetails.put("zipCode", deliveryAddress.getZipCode());
////        }
////
////        List<WeeklyRate> weeklyRates = weeklyRateRepo.findAll().stream()
////                .filter(rate -> rate.getWeek() <= rentalWeeks)
////                .sorted(Comparator.comparingInt(WeeklyRate::getWeek))
////                .collect(Collectors.toList());
////
////        List<Map<String, Object>> weeklyRateBreakdown = weeklyRates.stream()
////                .map(rate -> {
////                    Map<String, Object> rateMap = new HashMap<>();
////                    rateMap.put("weekNumber", rate.getWeek());
////                    rateMap.put("rate", rate.getRate().setScale(2, RoundingMode.HALF_UP));
////                    return rateMap;
////                })
////                .collect(Collectors.toList());
////
////        Map<String, Object> response = new HashMap<>();
////        response.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
////        response.put("deliveryCharge", currentDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
////        response.put("rentalDate", request.getRentalDate().toString());
////        response.put("returnDate", request.getReturnDate().toString());
////        response.put("rentalStartTime", request.getRentalStartTime().toString());
////        response.put("rentalEndTime", request.getRentalEndTime().toString());
////        response.put("weeklyRateBreakdown", weeklyRateBreakdown);
////        response.put("rentalWeeks", rentalWeeks);
////        response.put("totalweeklyRentalRate", itemPrice.setScale(2, RoundingMode.HALF_UP));
////        response.put("Quantity", quantity);
////        response.put("deliveryOption", request.getDeliveryOption().name());
////        response.put("deliveryAddress", deliveryAddressDetails);
////        response.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
////        response.put("message", "Proceed to payment");
////
////        return new ResponseEntity<>(response, HttpStatus.OK);
////    }
//
//    
//    
//
//    // Regex pattern to extract times (HH:MM) from a slot label like "09:00 - 11:00" or "09:00 am - 11:00 am"
//    private static final Pattern SLOT_LABEL_PATTERN = Pattern.compile("(\\d{2}:\\d{2})\\s*(?:am|pm)?\\s*-\\s*(\\d{2}:\\d{2})\\s*(?:am|pm)?");
//    private static final DateTimeFormatter TIME_FORMATTER_HHMM = DateTimeFormatter.ofPattern("HH:mm");
//
//
//    @Override
//    @Transactional
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(@Valid RentalOrderRequest request) {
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
//        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//                request.getRentalDate().isAfter(request.getReturnDate()) || request.getRentalDate().isBefore(today)) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid rental dates. Rental date must be today or in the future and before the return date.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        DeliverySlotConfig deliveryConfig = getDeliverySlotConfig();
//        LocalTime serviceStartTime = deliveryConfig.getDeliveryServicesStartTime();
//        LocalTime serviceEndTime = deliveryConfig.getDeliveryServicesEndTime();
//        int slotIntervalMinutes = deliveryConfig.getSlotInterval();
//
//        // --- NEW LOGIC: Parse deliveryTimeSlotLabel ---
//        LocalTime rentalStartTime;
//        LocalTime rentalEndTime;
//        try {
//            LocalTime[] parsedTimes = parseSlotLabel(request.getDeliveryTimeSlotLabel());
//            rentalStartTime = parsedTimes[0];
//            rentalEndTime = parsedTimes[1];
//        } catch (IllegalArgumentException e) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid delivery time slot label format: " + e.getMessage());
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        // --- Existing time validations, now using parsed times ---
//        if (rentalStartTime.isAfter(rentalEndTime)) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Invalid rental times. Rental start time must be before rental end time, as parsed from delivery slot.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//        if (rentalStartTime.isBefore(serviceStartTime) || rentalEndTime.isAfter(serviceEndTime)) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Requested rental times (" + rentalStartTime.format(TIME_FORMATTER_HHMM) + " - " + rentalEndTime.format(TIME_FORMATTER_HHMM) +
//                    ") are outside the delivery service hours (" + serviceStartTime.format(TIME_FORMATTER_HHMM) + " - " + serviceEndTime.format(TIME_FORMATTER_HHMM) + ").");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//
//        long durationMinutes = ChronoUnit.MINUTES.between(rentalStartTime, rentalEndTime);
//        if (durationMinutes <= 0 || durationMinutes % slotIntervalMinutes != 0) {
//            Map<String, Object> errorResponse = new HashMap<>();
//            errorResponse.put("error", "Rental duration must be positive and in multiples of " + slotIntervalMinutes + " minutes. Requested duration is " + durationMinutes + " minutes.");
//            return ResponseEntity.badRequest().body(errorResponse);
//        }
//        // --- End NEW LOGIC for time parsing and validation ---
//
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
//        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil((double) rentalDays / 7.0);
//        BigDecimal weeklyRentalRate = calculateWeeklyRentalRate(rentalWeeks);
//        BigDecimal itemPrice = BigDecimal.ZERO;
//        int quantity = 0;
//
//        for (CartItem item : cartItems) {
//            int itemQty = item.getQuantity();
//            quantity += itemQty;
//            BigDecimal productTotal = weeklyRentalRate.multiply(BigDecimal.valueOf(itemQty));
//            itemPrice = itemPrice.add(productTotal);
//        }
//        totalCost = totalCost.add(itemPrice);
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        totalCost = totalCost.add(securityDeposit);
//
//        BigDecimal currentDeliveryCharge = BigDecimal.ZERO;
//        DeliveryAddress deliveryAddress = null;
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
//        if (deliveryAddress != null) {
//            deliveryAddressDetails.put("street", deliveryAddress.getStreet());
//            deliveryAddressDetails.put("city", deliveryAddress.getCity());
//            deliveryAddressDetails.put("state", deliveryAddress.getState());
//            deliveryAddressDetails.put("zipCode", deliveryAddress.getZipCode());
//        }
//
//        List<WeeklyRate> weeklyRates = weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .sorted(Comparator.comparingInt(WeeklyRate::getWeek))
//                .collect(Collectors.toList());
//
//        List<Map<String, Object>> weeklyRateBreakdown = weeklyRates.stream()
//                .map(rate -> {
//                    Map<String, Object> rateMap = new HashMap<>();
//                    rateMap.put("weekNumber", rate.getWeek());
//                    rateMap.put("rate", rate.getRate().setScale(2, RoundingMode.HALF_UP));
//                    return rateMap;
//                })
//                .collect(Collectors.toList());
//
//        Map<String, Object> response = new HashMap<>();
//        response.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        response.put("deliveryCharge", currentDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
//        response.put("rentalDate", request.getRentalDate().toString());
//        response.put("returnDate", request.getReturnDate().toString());
//        // --- Changed: Return deliveryTimeSlotLabel instead of separate start/end times ---
//        response.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
//        // --- End Change ---
//        response.put("weeklyRateBreakdown", weeklyRateBreakdown);
//        response.put("rentalWeeks", rentalWeeks);
//        response.put("totalweeklyRentalRate", itemPrice.setScale(2, RoundingMode.HALF_UP));
//        response.put("Quantity", quantity);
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
//            LocalDate rentalDate, LocalDate returnDate, LocalTime rentalStartTime, LocalTime rentalEndTime,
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
//        DeliverySlotConfig deliveryConfig = getDeliverySlotConfig();
//        LocalTime serviceStartTime = deliveryConfig.getDeliveryServicesStartTime();
//        LocalTime serviceEndTime = deliveryConfig.getDeliveryServicesEndTime();
//        int slotIntervalMinutes = deliveryConfig.getSlotInterval();
//
//        if (rentalStartTime.isBefore(serviceStartTime) || rentalEndTime.isAfter(serviceEndTime)) {
//            throw new RuntimeException("Requested rental times (" + rentalStartTime + " - " + rentalEndTime +
//                    ") are outside the delivery service hours (" + serviceStartTime + " - " + serviceEndTime + ").");
//        }
//
//        long durationMinutes = ChronoUnit.MINUTES.between(rentalStartTime, rentalEndTime);
//        if (durationMinutes <= 0 || durationMinutes % slotIntervalMinutes != 0) {
//            throw new RuntimeException("Rental duration must be positive and in multiples of " + slotIntervalMinutes + " minutes. Requested duration is " + durationMinutes + " minutes.");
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
//        order.setSecurityDeposit(securityDeposit);
//
//        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            try {
//                Driver assignedDriver = findAndAssignDriverForOrder(order.getRentalDate(), order.getReturnDate(),
//                        order.getRentalStartTime(), order.getRentalEndTime());
//                order.setDriver(assignedDriver);
//                order.setRentalStatus(RentalStatus.CONFIRMED);
//                log.info("Automated Driver {} (ID: {}) assigned to order {} successfully.", assignedDriver.getFirstName(), assignedDriver.getId(), order.getId());
//            } catch (DriverNotAvailableException e) {
//                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//                log.warn("No driver assigned automatically for order {}: {}", order.getId(), e.getMessage());
//            }
//        } else {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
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
//        try {
//            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailOrderItems);
//        } catch (Exception e) {
//            log.error("Failed to send order confirmation email for order {}: {}", order.getId(), e.getMessage());
//        }
//        Map<String, Object> result = new HashMap<>();
//        result.put("orderId", order.getId());
//        result.put("status", order.getRentalStatus().name());
//        result.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null); // Return assigned driver ID
//        return result;
//    }
//
//    private Driver findAndAssignDriverForOrder(LocalDate rentalDate, LocalDate returnDate,
//                                               LocalTime rentalStartTime, LocalTime rentalEndTime) {
//        List<Driver> allDrivers = driverRepo.findAll();
//        for (Driver driver : allDrivers) {
//            Hibernate.initialize(driver.getDriverAvailabilities());
//            Hibernate.initialize(driver.getDriverUnavailabilities());
//        }
//
//        List<Driver> eligibleDrivers = new ArrayList<>();
//
//        for (Driver driver : allDrivers) {
//            boolean driverTrulyAvailableForPeriod = true;
//            for (LocalDate date = rentalDate; !date.isAfter(returnDate); date = date.plusDays(1)) {
//                final LocalDate currentDateInLoop = date;
//                if (!isDriverAvailableAtTime(driver, currentDateInLoop, rentalStartTime, rentalEndTime)) {
//                    driverTrulyAvailableForPeriod = false;
//                    break;
//                }
//            }
//            if (driverTrulyAvailableForPeriod) {
//                eligibleDrivers.add(driver);
//            }
//        }
//
//        if (eligibleDrivers.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers found available for the entire rental period (" +
//                    rentalDate + " " + rentalStartTime + " to " + returnDate + " " + rentalEndTime + ").");
//        }
//        return eligibleDrivers.get(0);
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasGeneralAvailability = driver.getDriverAvailabilities().stream()
//            .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())
//                    && (from.equals(av.getStartTime()) || from.isAfter(av.getStartTime()))
//                    && (to.equals(av.getEndTime()) || to.isBefore(av.getEndTime())));
//
//        if (!hasGeneralAvailability) {
//            log.debug("Driver {} not available on {} from {} to {} due to general availability.", driver.getId(), date, from, to);
//            return false;
//        }
//
//        boolean hasUnavailabilityOverlap = driver.getDriverUnavailabilities().stream()
//            .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo()) &&
//                    (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null || // Full day unavailability
//                     !(to.isBefore(un.getUnavailableFromTime()) || from.isAfter(un.getUnavailableToTime())))); // Check for overlap
//
//        if (hasUnavailabilityOverlap) {
//            log.debug("Driver {} not available on {} from {} to {} due to unavailability overlap.", driver.getId(), date, from, to);
//        }
//
//        return !hasUnavailabilityOverlap;
//    }
//    @Override
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
//        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
//        }
//
//        log.info("Fetching consolidated available time slots from {} to {}", startDate, endDate);
//
//        List<Driver> allDrivers = driverRepo.findAll();
//        for (Driver driver : allDrivers) {
//            Hibernate.initialize(driver.getDriverAvailabilities());
//            Hibernate.initialize(driver.getDriverUnavailabilities());
//        }
//
//        DeliverySlotConfig deliveryConfig = getDeliverySlotConfig();
//        LocalTime serviceStartTime = deliveryConfig.getDeliveryServicesStartTime();
//        LocalTime serviceEndTime = deliveryConfig.getDeliveryServicesEndTime();
//        int slotIntervalMinutes = deliveryConfig.getSlotInterval();
//
//
//        log.info("Total drivers found: {}", allDrivers.size());
//        Map<String, Set<LocalTime>> consolidatedTimePointsByDate = new HashMap<>();
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            consolidatedTimePointsByDate.put(date.toString(), new TreeSet<>());
//        }
//
//        for (Driver driver : allDrivers) {
//            log.debug("Processing driver ID: {}", driver.getId());
//            for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//                final LocalDate currentDateForLambda = date;
//                Set<LocalTime> driverPotentialSlotsForDay = new TreeSet<>();
//                LocalTime current = serviceStartTime;
//                while (!current.plusMinutes(slotIntervalMinutes).isAfter(serviceEndTime)) {
//                    LocalTime slotFrom = current;
//                    LocalTime slotTo = current.plusMinutes(slotIntervalMinutes);
//                    if (isDriverAvailableAtTime(driver, currentDateForLambda, slotFrom, slotTo)) {
//                        driverPotentialSlotsForDay.add(slotFrom);
//                    }
//                    current = slotTo;
//                }
//                consolidatedTimePointsByDate.get(currentDateForLambda.toString()).addAll(driverPotentialSlotsForDay);
//            }
//        }
//
//        Map<String, List<Map<String, LocalTime>>> finalConsolidatedSlots = new HashMap<>();
//
//        for (Map.Entry<String, Set<LocalTime>> entry : consolidatedTimePointsByDate.entrySet()) {
//            String dateString = entry.getKey();
//            Set<LocalTime> availableStartTimes = entry.getValue();
//
//            List<Map<String, LocalTime>> dailyConsolidatedSlots = new ArrayList<>();
//            if (!availableStartTimes.isEmpty()) {
//                List<LocalTime> sortedStartTimes = new ArrayList<>(availableStartTimes);
//                Collections.sort(sortedStartTimes);
//                List<LocalTime[]> mergedIntervals = new ArrayList<>();
//                if (!sortedStartTimes.isEmpty()) {
//                    LocalTime currentIntervalStart = sortedStartTimes.get(0);
//                    LocalTime currentIntervalEnd = sortedStartTimes.get(0).plusMinutes(slotIntervalMinutes);
//
//                    for (int i = 1; i < sortedStartTimes.size(); i++) {
//                        LocalTime nextSlotStart = sortedStartTimes.get(i);
//                        if (nextSlotStart.equals(currentIntervalEnd)) {
//                            currentIntervalEnd = nextSlotStart.plusMinutes(slotIntervalMinutes);
//                        } else {
//                            mergedIntervals.add(new LocalTime[]{currentIntervalStart, currentIntervalEnd});
//                            currentIntervalStart = nextSlotStart;
//                            currentIntervalEnd = nextSlotStart.plusMinutes(slotIntervalMinutes);
//                        }
//                    }
//                    mergedIntervals.add(new LocalTime[]{currentIntervalStart, currentIntervalEnd});
//                }
//                for (LocalTime[] mergedInterval : mergedIntervals) {
//                    LocalTime currentChunkStart = mergedInterval[0];
//                    LocalTime intervalEnd = mergedInterval[1];
//
//                    while (currentChunkStart.isBefore(intervalEnd)) {
//                        LocalTime chunkEnd = currentChunkStart.plusMinutes(slotIntervalMinutes);
//                        if (chunkEnd.isAfter(intervalEnd)) {
//                            chunkEnd = intervalEnd;
//                        }
//                        if (currentChunkStart.isBefore(chunkEnd)) { 
//                            Map<String, LocalTime> slotMap = new HashMap<>();
//                            slotMap.put("startTime", currentChunkStart);
//                            slotMap.put("endTime", chunkEnd);
//                            dailyConsolidatedSlots.add(slotMap);
//                        }
//                        currentChunkStart = chunkEnd;
//                    }
//                }
//            }
//            finalConsolidatedSlots.put(dateString, dailyConsolidatedSlots);
//        }
//
//        if (finalConsolidatedSlots.values().stream().allMatch(List::isEmpty)) {
//            log.info("No consolidated available slots found for the specified date range within configured service hours.");
//            return ResponseBuilder.build(HttpStatus.OK, "No consolidated available slots found for the specified date range.", Collections.emptyMap());
//        }
//
//        log.info("Successfully fetched consolidated available slots.");
//        return ResponseBuilder.build(HttpStatus.OK, "Consolidated available time slots retrieved for selected dates.", finalConsolidatedSlots);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate) {
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//        Hibernate.initialize(driver.getDriverAvailabilities());
//        Hibernate.initialize(driver.getDriverUnavailabilities());
//
//        DeliverySlotConfig deliveryConfig = getDeliverySlotConfig();
//        LocalTime serviceStartTime = deliveryConfig.getDeliveryServicesStartTime();
//        LocalTime serviceEndTime = deliveryConfig.getDeliveryServicesEndTime();
//        int slotIntervalMinutes = deliveryConfig.getSlotInterval();
//
//        Map<String, List<Map<String, LocalTime>>> availableSlotsByDate = new HashMap<>();
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate currentDateForLambda = date;
//            List<Map<String, LocalTime>> dailyConsolidatedSlots = new ArrayList<>();
//
//            LocalTime current = serviceStartTime;
//            while (!current.plusMinutes(slotIntervalMinutes).isAfter(serviceEndTime)) {
//                LocalTime slotFrom = current;
//                LocalTime slotTo = current.plusMinutes(slotIntervalMinutes);
//
//                if (isDriverAvailableAtTime(driver, currentDateForLambda, slotFrom, slotTo)) {
//                    Map<String, LocalTime> slotMap = new HashMap<>();
//                    slotMap.put("startTime", slotFrom);
//                    slotMap.put("endTime", slotTo);
//                    dailyConsolidatedSlots.add(slotMap);
//                }
//                current = slotTo;
//            }
//            availableSlotsByDate.put(currentDateForLambda.toString(), dailyConsolidatedSlots);
//        }
//
//        if (availableSlotsByDate.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No available slots found for the specified date range for this driver within configured service hours.", Collections.emptyMap());
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Available time slots retrieved for driver on selected dates.", availableSlotsByDate);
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
//        boolean driverTrulyAvailable = true;
//        for (LocalDate date = rentalDate; !date.isAfter(returnDate); date = date.plusDays(1)) {
//            final LocalDate currentDateInLoop = date;
//            if (!isDriverAvailableAtTime(driver, currentDateInLoop, rentalStartTime, rentalEndTime)) {
//                driverTrulyAvailable = false;
//                break;
//            }
//        }
//
//        if (!driverTrulyAvailable) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Selected driver " + driver.getFirstName() + " (ID: " + driverId + ") is not available for the rental period (" +
//                    order.getRentalDate() + " " + order.getRentalStartTime() + " to " + order.getReturnDate() + " " + order.getRentalEndTime() + ").");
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
//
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
//        order.setActualReturnDate(LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"))); // Changed to Asia/Kolkata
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
//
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
//
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) {
//            return BigDecimal.ZERO;
//        }
//        
//        long originalRentalDays = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//        long originalRentalWeeks = (long) Math.ceil((double) originalRentalDays / 7.0);
//
//        BigDecimal totalBaseCostForItems = BigDecimal.ZERO;
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            totalBaseCostForItems = totalBaseCostForItems.add(item.getRentalPrice());
//        }
//
//        BigDecimal effectiveWeeklyItemCost = BigDecimal.ZERO;
//        if (originalRentalWeeks > 0) {
//            effectiveWeeklyItemCost = totalBaseCostForItems.divide(BigDecimal.valueOf(originalRentalWeeks), 2, RoundingMode.HALF_UP);
//        } else if (originalRentalDays > 0) {
//            effectiveWeeklyItemCost = totalBaseCostForItems;
//        }
//
//        long weeksLate = (long) Math.ceil((double) daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) {
//            weeksLate = 1;
//        }
//        return effectiveWeeklyItemCost.multiply(BigDecimal.valueOf(weeksLate))
//                .multiply(LATE_FEE_PER_DAY_PERCENTAGE) 
//                .setScale(2, RoundingMode.HALF_UP);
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
//
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            log.warn("No store locations found. Cannot calculate delivery charge accurately. Returning zero.");
//            return BigDecimal.ZERO;
//        }
//        Optional<StoreLocation> nearestStore = storeLocations.stream()
//                .min(Comparator.comparingDouble(store ->
//                        calculateDistance(store.getLatitude(), store.getLongitude(), deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//                ));
//
//        if (nearestStore.isEmpty()) {
//            log.error("Could not find a nearest store for delivery address. Returning -1.");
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
//        if (applicableRate.isEmpty()) {
//            log.warn("No applicable delivery distance rate found for distance {}. Returning -1.", distance);
//            return BigDecimal.valueOf(-1);
//        }
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//    }
//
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
//                        Math.pow(Math.sin(dLon / 2), 2);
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
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> productCategories = cartItems.stream()
//                .map(item -> item.getProduct().getCategory())
//                .collect(Collectors.toSet());
//
//        BigDecimal totalSecurityDeposit = BigDecimal.ZERO;
//        List<CostManagement> costConfigurations = costManagementRepo.findByCategoryIn(productCategories);
//
//        if (costConfigurations.isEmpty()) {
//            log.warn("No security deposit configuration found for any product categories. Defaulting to 0.");
//            return BigDecimal.ZERO;
//        }
//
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
//
//    @Override
//    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
//        List<Map<String, Object>> allTimings = new ArrayList<>();
//        List<Driver> drivers = driverRepo.findAll(); 
//        for (Driver driver : drivers) {
//            Hibernate.initialize(driver.getDriverAvailabilities());
//            Hibernate.initialize(driver.getDriverUnavailabilities());
//        }
//
//        DeliverySlotConfig deliveryConfig = getDeliverySlotConfig();
//        LocalTime serviceStartTime = deliveryConfig.getDeliveryServicesStartTime();
//        LocalTime serviceEndTime = deliveryConfig.getDeliveryServicesEndTime();
//        int slotIntervalMinutes = deliveryConfig.getSlotInterval();
//
//        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
//            final LocalDate currentDateInLoop = date;
//
//            for (Driver driver : drivers) {
//                LocalTime current = serviceStartTime;
//                while (!current.plusMinutes(slotIntervalMinutes).isAfter(serviceEndTime)) {
//                    LocalTime slotFrom = current;
//                    LocalTime slotTo = current.plusMinutes(slotIntervalMinutes);
//
//                    if (isDriverAvailableAtTime(driver, currentDateInLoop, slotFrom, slotTo)) {
//                        Map<String, Object> slotMap = new HashMap<>();
//                        slotMap.put("date", currentDateInLoop.toString());
//                        slotMap.put("driverId", driver.getId());
//                        slotMap.put("startTime", slotFrom);
//                        slotMap.put("endTime", slotTo);
//                        allTimings.add(slotMap);
//                    }
//                    current = slotTo;
//                }
//            }
//        }
//        allTimings.sort(Comparator.comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
//                .thenComparing(m -> (LocalTime) m.get("startTime"))
//                .thenComparing(m -> (Long) m.get("driverId")));
//        return allTimings;
//    }
//    private List<LocalTime[]> subtractUnavailabilities(LocalTime availStart, LocalTime availEnd, List<DriverUnavailability> unavails) {
//        List<LocalTime[]> intervals = new ArrayList<>();
//        intervals.add(new LocalTime[]{availStart, availEnd});
//
//        List<DriverUnavailability> relevantUnavails = unavails.stream()
//                .filter(un -> un.getUnavailableFromTime() != null && un.getUnavailableToTime() != null &&
//                        !un.getUnavailableFromTime().isAfter(un.getUnavailableToTime()))
//                .sorted(Comparator.comparing(DriverUnavailability::getUnavailableFromTime))
//                .collect(Collectors.toList());
//
//        for (DriverUnavailability unavail : relevantUnavails) {
//            LocalTime uStart = unavail.getUnavailableFromTime();
//            LocalTime uEnd = unavail.getUnavailableToTime();
//
//            List<LocalTime[]> next = new ArrayList<>();
//
//            for (LocalTime[] rng : intervals) {
//                if (uEnd.isBefore(rng[0]) || uEnd.equals(rng[0]) || uStart.isAfter(rng[1]) || uStart.equals(rng[1])) {
//                    next.add(rng);
//                }
//                else {
//                    if (uStart.isAfter(rng[0])) {
//                        next.add(new LocalTime[]{rng[0], uStart});
//                    }
//                    if (uEnd.isBefore(rng[1])) {
//                        next.add(new LocalTime[]{uEnd, rng[1]});
//                    }
//                }
//            }
//            intervals = next;
//        }
//        intervals.removeIf(arr -> !arr[0].isBefore(arr[1]));
//
//        return intervals;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        List<DeliverySlotConfig> configs = deliverySlotConfigRepo.findAll();
//        if (configs.isEmpty()) {
//            throw new InvalidDeliverySlotConfigException("Delivery slot configuration not found.");
//        }
//
//        DeliverySlotConfig config = configs.get(0);
//        int interval = config.getSlotInterval();
//        LocalTime slotStart = config.getDeliveryServicesStartTime();
//        LocalTime slotEnd = config.getDeliveryServicesEndTime();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        List<Driver> allDrivers = driverRepo.findAll();
//        for (Driver driver : allDrivers) {
//            Hibernate.initialize(driver.getDriverAvailabilities());
//            Hibernate.initialize(driver.getDriverUnavailabilities());
//        }
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            List<Map<String, LocalTime>> slotList = new ArrayList<>();
//            LocalTime current = slotStart;
//
//            while (!current.plusMinutes(interval).isAfter(slotEnd)) {
//                final LocalTime slotFrom = current;
//                final LocalTime slotTo = current.plusMinutes(interval);
//
//                boolean isAvailable = allDrivers.stream().anyMatch(driver ->
//                    isDriverAvailableAtTime(driver, loopDate, slotFrom, slotTo)
//                );
//
//                if (isAvailable) {
//                    Map<String, LocalTime> map = new HashMap<>();
//                    map.put("startTime", slotFrom);
//                    map.put("endTime", slotTo);
//                    slotList.add(map);
//                }
//
//                current = slotTo;
//            }
//
//            result.put(loopDate.toString(), slotList);
//        }
//
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots available in selected range.", Collections.emptyMap());
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Available delivery slots fetched successfully", result);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateDeliverySlotConfig(LocalTime startTime, LocalTime endTime, Integer slotInterval) {
//        if (startTime == null || endTime == null || slotInterval == null || startTime.isAfter(endTime) || slotInterval <= 0) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid delivery slot configuration parameters. Start time, end time, and slot interval must be provided. Start time must be before end time, and slot interval must be positive.", null);
//        }
//
//        List<DeliverySlotConfig> configs = deliverySlotConfigRepo.findAll();
//        DeliverySlotConfig config;
//        if (configs.isEmpty()) {
//            config = new DeliverySlotConfig();
//            log.info("Creating new DeliverySlotConfig as none found.");
//        } else {
//            config = configs.get(0);
//            log.info("Updating existing DeliverySlotConfig (ID: {}).", config.getId());
//        }
//
//        config.setDeliveryServicesStartTime(startTime);
//        config.setDeliveryServicesEndTime(endTime);
//        config.setSlotInterval(slotInterval);
//        deliverySlotConfigRepo.save(config);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration updated successfully.", null);
//    }
//    private LocalTime[] parseSlotLabel(String slotLabel) {
//        Matcher matcher = SLOT_LABEL_PATTERN.matcher(slotLabel);
//        if (matcher.matches() && matcher.groupCount() == 2) {
//            try {
//                LocalTime startTime = LocalTime.parse(matcher.group(1), TIME_FORMATTER_HHMM);
//                LocalTime endTime = LocalTime.parse(matcher.group(2), TIME_FORMATTER_HHMM);
//                return new LocalTime[]{startTime, endTime};
//            } catch (DateTimeParseException e) {
//                throw new IllegalArgumentException("Could not parse times from slot label: " + slotLabel, e);
//            }
//        }
//        throw new IllegalArgumentException("Slot label does not match expected format 'HH:MM - HH:MM': " + slotLabel);
//    }
//}
//
//
//
////--==============================================Keep this For Future=====================
///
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
//import com.rental.globalexception.InvalidDeliverySlotConfigException;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import com.rental.util.SlotLabelUtil;
//import jakarta.persistence.criteria.Predicate;
//import jakarta.validation.Valid;
//import org.hibernate.Hibernate;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.domain.*;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.*;
//import java.time.temporal.ChronoUnit;
//import java.util.*;
//import java.util.stream.Collectors;
//
///**
// * FULLY COMPIlABLE RentalServiceImpl
// * - No Map.of() (to avoid type inference problems)
// * - All helper/private methods are present
// * - Lambdas use effectively-final locals
// */
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    private static final Logger log = LoggerFactory.getLogger(RentalServiceImpl.class);
//
//    // ===================== Repositories & Services ===================== //
//    @Autowired private WeeklyRateRepository weeklyRateRepo;
//    @Autowired private CartItemRepository cartItemRepo;
//    @Autowired private UserRepository userRepo;
//    @Autowired private ProductRepository productRepo;
//    @Autowired private RentalOrderRepository rentalOrderRepo;
//    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;
//    @Autowired private DeliveryAddressRepository deliveryAddressRepo;
//    @Autowired private DeliveryAddressService deliveryAddressService;
//    @Autowired private DriverRepository driverRepo;
//    @Autowired private StoreLocationRepository storeLocationRepo;
//    @Autowired private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//    @Autowired private EmailService emailService;
//    @Autowired private CostManagementRepository costManagementRepo;
//    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    // ===================== Constants ===================== //
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");
//
//    // ===================== Public API Methods ===================== //
//
//    @Override
//    @Transactional
//    public ResponseEntity<Map<String, Object>> initiateRentalOrder(@Valid RentalOrderRequest request) {
//        log.info("Initiating rental order for user {}", request.getUserId());
//
//        if (request.getUserId() == null) {
//            Map<String, Object> err = new HashMap<>();
//            err.put("error", "User ID is required to initiate a rental order. Please log in.");
//            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
//        }
//
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + request.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            Map<String, Object> err = new HashMap<>();
//            err.put("error", "Cart is empty. Cannot initiate an order.");
//            return ResponseEntity.badRequest().body(err);
//        }
//
//        LocalDate today = LocalDate.now(ZONE_ID);
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//                request.getRentalDate().isAfter(request.getReturnDate()) ||
//                request.getRentalDate().isBefore(today)) {
//            Map<String, Object> err = new HashMap<>();
//            err.put("error", "Invalid rental dates. Rental date must be today/future and before return date.");
//            return ResponseEntity.badRequest().body(err);
//        }
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int intervalMin        = cfg.getSlotInterval();
//
//        LocalTime[] times;
//        try {
//            times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
//        } catch (IllegalArgumentException e) {
//            Map<String, Object> err = new HashMap<>();
//            err.put("error", e.getMessage());
//            return ResponseEntity.badRequest().body(err);
//        }
//        LocalTime rentalStart = times[0];
//        LocalTime rentalEnd   = times[1];
//
//        if (rentalStart.isBefore(serviceStart) || rentalEnd.isAfter(serviceEnd)) {
//            Map<String, Object> err = new HashMap<>();
//            err.put("error", "Slot outside service hours (" + serviceStart + "-" + serviceEnd + ").");
//            return ResponseEntity.badRequest().body(err);
//        }
//
//        long duration = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
//        if (duration <= 0 || duration % intervalMin != 0) {
//            Map<String, Object> err = new HashMap<>();
//            err.put("error", "Duration must be positive and multiple of " + intervalMin + " mins.");
//            return ResponseEntity.badRequest().body(err);
//        }
//
//        // Validate stock
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
//            }
//        }
//
//        long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);
//        BigDecimal weeklyRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        int quantity = 0;
//        BigDecimal itemsCost = BigDecimal.ZERO;
//        for (CartItem item : cartItems) {
//            quantity += item.getQuantity();
//            itemsCost = itemsCost.add(weeklyRate.multiply(BigDecimal.valueOf(item.getQuantity())));
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        BigDecimal deliveryCharge  = BigDecimal.ZERO;
//        DeliveryAddress address    = null;
//
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                Map<String, Object> err = new HashMap<>();
//                err.put("error", "Delivery address ID required for HOME_DELIVERY.");
//                return ResponseEntity.badRequest().body(err);
//            }
//            address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                Map<String, Object> err = new HashMap<>();
//                err.put("error", "Selected delivery address is outside delivery range.");
//                return ResponseEntity.badRequest().body(err);
//            }
//            deliveryCharge = calculateDeliveryChargeForAddress(address);
//            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                Map<String, Object> err = new HashMap<>();
//                err.put("error", "Could not determine delivery charge for address.");
//                return ResponseEntity.badRequest().body(err);
//            }
//        }
//
//        BigDecimal totalCost = itemsCost.add(securityDeposit).add(deliveryCharge);
//
//        Map<String, Object> addrMap = new HashMap<>();
//        if (address != null) {
//            addrMap.put("street", address.getStreet());
//            addrMap.put("city", address.getCity());
//            addrMap.put("state", address.getState());
//            addrMap.put("zipCode", address.getZipCode());
//        }
//
//        List<WeeklyRate> weeklyRates = weeklyRateRepo.findAll().stream()
//                .filter(r -> r.getWeek() <= rentalWeeks)
//                .sorted(Comparator.comparingInt(WeeklyRate::getWeek))
//                .collect(Collectors.toList());
//
//        List<Map<String, Object>> weeklyBreakdown = new ArrayList<>();
//        for (WeeklyRate r : weeklyRates) {
//            Map<String, Object> m = new HashMap<>();
//            m.put("weekNumber", r.getWeek());
//            m.put("rate", r.getRate().setScale(2, RoundingMode.HALF_UP));
//            weeklyBreakdown.add(m);
//        }
//
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        resp.put("deliveryCharge", deliveryCharge.setScale(2, RoundingMode.HALF_UP));
//        resp.put("rentalDate", request.getRentalDate().toString());
//        resp.put("returnDate", request.getReturnDate().toString());
//        resp.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
//        resp.put("weeklyRateBreakdown", weeklyBreakdown);
//        resp.put("rentalWeeks", rentalWeeks);
//        resp.put("totalweeklyRentalRate", itemsCost.setScale(2, RoundingMode.HALF_UP));
//        resp.put("Quantity", quantity);
//        resp.put("deliveryOption", request.getDeliveryOption().name());
//        resp.put("deliveryAddress", addrMap);
//        resp.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
//        resp.put("message", "Proceed to payment");
//
//        log.info("Initiate order success for user {}", request.getUserId());
//        return new ResponseEntity<>(resp, HttpStatus.OK);
//    }
//
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId, BigDecimal amountPaid, String stripeSessionId, String stripePaymentIntentId,
//            LocalDate rentalDate, LocalDate returnDate, String deliveryTimeSlotLabel,
//            DeliveryOption deliveryOption, Long deliveryAddressId) {
//
//        if (userId == null) throw new RuntimeException("User ID required.");
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) throw new RuntimeException("Cart is empty.");
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime[] times = SlotLabelUtil.parseSlotLabel(deliveryTimeSlotLabel);
//        LocalTime rentalStart = times[0];
//        LocalTime rentalEnd   = times[1];
//
//        if (rentalStart.isBefore(cfg.getDeliveryServicesStartTime()) || rentalEnd.isAfter(cfg.getDeliveryServicesEndTime())) {
//            throw new RuntimeException("Slot outside service hours.");
//        }
//        long dur = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
//        if (dur <= 0 || dur % cfg.getSlotInterval() != 0) {
//            throw new RuntimeException("Duration not aligned with slot interval.");
//        }
//
//        BigDecimal calcTotal = BigDecimal.ZERO;
//        long days = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
//        long weeks = (long) Math.ceil(days / 7.0);
//        BigDecimal weeklyRate = calculateWeeklyRentalRate(weeks);
//
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
//            }
//            calcTotal = calcTotal.add(weeklyRate.multiply(BigDecimal.valueOf(item.getQuantity())));
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        calcTotal = calcTotal.add(securityDeposit);
//
//        DeliveryAddress address = null;
//        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//            if (deliveryAddressId == null) throw new RuntimeException("Delivery address ID required.");
//            address = deliveryAddressRepo.findById(deliveryAddressId)
//                    .orElseThrow(() -> new RuntimeException("Delivery address not found."));
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                throw new RuntimeException("Address outside delivery range.");
//            }
//            BigDecimal charge = calculateDeliveryChargeForAddress(address);
//            if (charge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new RuntimeException("No delivery charge for address.");
//            }
//            calcTotal = calcTotal.add(charge);
//        }
//
//        if (amountPaid.compareTo(calcTotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
//            throw new RuntimeException("Payment amount mismatch.");
//        }
//
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setDeliveryAddress(address);
//        order.setRentalDate(rentalDate);
//        order.setReturnDate(returnDate);
//        order.setDeliveryTimeSlotLabel(deliveryTimeSlotLabel);
//        order.setTotalCost(calcTotal.setScale(2, RoundingMode.HALF_UP));
//        order.setDeliveryOption(deliveryOption);
//        order.setStripeSessionId(stripeSessionId);
//        order.setStripePaymentIntentId(stripePaymentIntentId);
//        order.setSecurityDeposit(securityDeposit);
//
//        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//            try {
//                Driver assigned = findAndAssignDriverForOrder(rentalDate, returnDate, rentalStart, rentalEnd);
//                order.setDriver(assigned);
//                order.setRentalStatus(RentalStatus.CONFIRMED);
//                log.info("Driver {} assigned to order.", assigned.getId());
//            } catch (DriverNotAvailableException e) {
//                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//                log.warn("No driver auto-assigned: {}", e.getMessage());
//            }
//        } else {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//
//        rentalOrderRepo.save(order);
//
//        List<Map<String, Object>> emailItems = new ArrayList<>();
//        for (CartItem item : cartItems) {
//            Product product = productRepo.findById(item.getProduct().getId())
//                    .orElseThrow(() -> new RuntimeException("Product not found."));
//
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//
//            RentalOrderItem roi = new RentalOrderItem();
//            roi.setRentalOrder(order);
//            roi.setProduct(product);
//            roi.setQuantity(item.getQuantity());
//            BigDecimal itemPrice = weeklyRate.multiply(BigDecimal.valueOf(item.getQuantity()));
//            roi.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//            rentalOrderItemRepo.save(roi);
//
//            Map<String, Object> itemMap = new HashMap<>();
//            itemMap.put("productName", product.getName());
//            itemMap.put("quantity", item.getQuantity());
//            itemMap.put("rentalPrice", weeklyRate.setScale(2, RoundingMode.HALF_UP));
//            itemMap.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
//            emailItems.add(itemMap);
//        }
//        cartItemRepo.deleteByUser(order.getUser());
//
//        try {
//            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailItems);
//        } catch (Exception e) {
//            log.error("Failed to send confirmation email: {}", e.getMessage());
//        }
//
//        Map<String, Object> result = new HashMap<>();
//        result.put("orderId", order.getId());
//        result.put("status", order.getRentalStatus().name());
//        result.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null);
//        return result;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
//        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
//        }
//
//        log.info("Fetching consolidated slots from {} to {}", startDate, endDate);
//
//        List<Driver> drivers = driverRepo.findAll();
//        for (Driver d : drivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int interval           = cfg.getSlotInterval();
//
//        Map<String, Set<LocalTime>> pointsByDate = new HashMap<>();
//        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//            pointsByDate.put(d.toString(), new TreeSet<>());
//        }
//
//        for (Driver driver : drivers) {
//            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//                final LocalDate loopDate = d; // effectively final for lambda
//                Set<LocalTime> possible = new TreeSet<>();
//                LocalTime current = serviceStart;
//                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                    LocalTime s = current;
//                    LocalTime e = current.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, loopDate, s, e)) {
//                        possible.add(s);
//                    }
//                    current = e;
//                }
//                pointsByDate.get(loopDate.toString()).addAll(possible);
//            }
//        }
//
//        Map<String, List<Map<String, LocalTime>>> finalMap = new HashMap<>();
//        for (Map.Entry<String, Set<LocalTime>> entry : pointsByDate.entrySet()) {
//            List<Map<String, LocalTime>> list = new ArrayList<>();
//            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
//            if (!sorted.isEmpty()) {
//                List<LocalTime[]> merged = new ArrayList<>();
//                LocalTime cs = sorted.get(0);
//                LocalTime ce = cs.plusMinutes(interval);
//                for (int i = 1; i < sorted.size(); i++) {
//                    LocalTime ns = sorted.get(i);
//                    if (ns.equals(ce)) {
//                        ce = ns.plusMinutes(interval);
//                    } else {
//                        merged.add(new LocalTime[]{cs, ce});
//                        cs = ns;
//                        ce = ns.plusMinutes(interval);
//                    }
//                }
//                merged.add(new LocalTime[]{cs, ce});
//
//                for (LocalTime[] m : merged) {
//                    LocalTime start = m[0];
//                    while (start.isBefore(m[1])) {
//                        LocalTime end = start.plusMinutes(interval);
//                        if (end.isAfter(m[1])) end = m[1];
//                        if (start.isBefore(end)) {
//                            Map<String, LocalTime> map = new HashMap<>();
//                            map.put("startTime", start);
//                            map.put("endTime", end);
//                            list.add(map);
//                        }
//                        start = end;
//                    }
//                }
//            }
//            finalMap.put(entry.getKey(), list);
//        }
//
//        if (finalMap.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots found.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Consolidated available time slots retrieved.", finalMap);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate) {
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//        Hibernate.initialize(driver.getDriverAvailabilities());
//        Hibernate.initialize(driver.getDriverUnavailabilities());
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int interval           = cfg.getSlotInterval();
//
//        Map<String, List<Map<String, LocalTime>>> result = new HashMap<>();
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            List<Map<String, LocalTime>> slots = new ArrayList<>();
//            LocalTime cur = serviceStart;
//            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
//                LocalTime s = cur;
//                LocalTime e = cur.plusMinutes(interval);
//                if (isDriverAvailableAtTime(driver, date, s, e)) {
//                    Map<String, LocalTime> map = new HashMap<>();
//                    map.put("startTime", s);
//                    map.put("endTime", e);
//                    slots.add(map);
//                }
//                cur = e;
//            }
//            result.put(date.toString(), slots);
//        }
//
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots in range for driver.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Driver time slots retrieved.", result);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//
//        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
//            return ResponseEntity.badRequest().body("Driver assignment only for HOME_DELIVERY orders.");
//        }
//
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new RuntimeException("Driver not found with ID: " + driverId));
//
//        LocalTime[] times = SlotLabelUtil.parseSlotLabel(order.getDeliveryTimeSlotLabel());
//        LocalTime start = times[0], end = times[1];
//
//        boolean available = true;
//        for (LocalDate d = order.getRentalDate(); !d.isAfter(order.getReturnDate()); d = d.plusDays(1)) {
//            if (!isDriverAvailableAtTime(driver, d, start, end)) {
//                available = false;
//                break;
//            }
//        }
//        if (!available) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Driver " + driver.getFirstName() + " (ID: " + driverId + ") not available for period.");
//        }
//
//        order.setDriver(driver);
//        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Driver " + driver.getFirstName() + " assigned to order " + orderId + ".");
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
//        List<RentalOrderDTO> dtos = rentalOrderRepo.findByUser(user).stream()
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
//        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sortBy));
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            if (status != null && !status.isEmpty()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            if (userId != null)   preds.add(cb.equal(root.get("user").get("id"), userId));
//            if (driverId != null) preds.add(cb.equal(root.get("driver").get("id"), driverId));
//            if (rentalDate != null) preds.add(cb.greaterThanOrEqualTo(root.get("rentalDate"), rentalDate));
//            if (returnDate != null) preds.add(cb.lessThanOrEqualTo(root.get("returnDate"), returnDate));
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//
//        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
//        resp.put("currentPage", pageRes.getNumber());
//        resp.put("totalItems", pageRes.getTotalElements());
//        resp.put("totalPages", pageRes.getTotalPages());
//
//        return new ResponseEntity<>(resp, HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<String> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        try {
//            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
//            order.setRentalStatus(status);
//            rentalOrderRepo.save(order);
//            return ResponseEntity.ok("Status updated to " + newStatus);
//        } catch (IllegalArgumentException e) {
//            return ResponseEntity.badRequest()
//                    .body("Invalid status: " + newStatus + ". Valid values: " + Arrays.toString(RentalStatus.values()));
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
//            return ResponseEntity.badRequest().body("Order already returned.");
//        }
//        order.setActualReturnDate(LocalDate.now(ZONE_ID));
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        order.setRentalStatus(RentalStatus.RETURNED);
//        rentalOrderRepo.save(order);
//
//        List<RentalOrderItem> orderItems = rentalOrderItemRepo.findByRentalOrder(order);
//        for (RentalOrderItem item : orderItems) {
//            Product p = item.getProduct();
//            p.setAvailableQuantity(p.getAvailableQuantity() + item.getQuantity());
//            productRepo.save(p);
//        }
//
//        String msg = "Order " + orderId + " returned successfully.";
//        if (lateFee.compareTo(BigDecimal.ZERO) > 0) {
//            msg += " Late fee: $" + lateFee.setScale(2, RoundingMode.HALF_UP);
//        }
//        return ResponseEntity.ok(msg);
//    }
//
//    @Override
//    public ResponseEntity<String> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RuntimeException("Rental order not found with ID: " + orderId));
//        if (damageReport != null) order.setDamageReport(damageReport);
//        if (lateFee != null) order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        if (feedback != null) order.setFeedback(feedback);
//        rentalOrderRepo.save(order);
//        return ResponseEntity.ok("Order " + orderId + " details updated.");
//    }
//
//    @Override
//    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
//        List<Map<String, Object>> timings = new ArrayList<>();
//        List<Driver> drivers = driverRepo.findAll();
//        for (Driver d : drivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime start = cfg.getDeliveryServicesStartTime();
//        LocalTime end   = cfg.getDeliveryServicesEndTime();
//        int interval    = cfg.getSlotInterval();
//
//        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
//            final LocalDate loopDate = date; // effectively final
//            for (Driver driver : drivers) {
//                LocalTime cur = start;
//                while (!cur.plusMinutes(interval).isAfter(end)) {
//                    LocalTime s = cur;
//                    LocalTime e = cur.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, loopDate, s, e)) {
//                        Map<String, Object> map = new HashMap<>();
//                        map.put("date", loopDate.toString());
//                        map.put("driverId", driver.getId());
//                        map.put("startTime", s);
//                        map.put("endTime", e);
//                        timings.add(map);
//                    }
//                    cur = e;
//                }
//            }
//        }
//        timings.sort(Comparator.comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
//                .thenComparing(m -> (LocalTime) m.get("startTime"))
//                .thenComparing(m -> (Long) m.get("driverId")));
//        return timings;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        int interval = cfg.getSlotInterval();
//        LocalTime slotStart = cfg.getDeliveryServicesStartTime();
//        LocalTime slotEnd   = cfg.getDeliveryServicesEndTime();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        List<Driver> drivers = driverRepo.findAll();
//        for (Driver d : drivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            List<Map<String, LocalTime>> slotList = new ArrayList<>();
//            LocalTime cur = slotStart;
//            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
//                LocalTime s = cur;
//                LocalTime e = cur.plusMinutes(interval);
//                boolean available = false;
//                for (Driver dr : drivers) {
//                    if (isDriverAvailableAtTime(dr, date, s, e)) {
//                        available = true;
//                        break;
//                    }
//                }
//                if (available) {
//                    Map<String, LocalTime> map = new HashMap<>();
//                    map.put("startTime", s);
//                    map.put("endTime", e);
//                    slotList.add(map);
//                }
//                cur = e;
//            }
//            result.put(date.toString(), slotList);
//        }
//
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots available in selected range.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Available delivery slots fetched successfully", result);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateDeliverySlotConfig(LocalTime startTime, LocalTime endTime, Integer slotInterval) {
//        if (startTime == null || endTime == null || slotInterval == null || startTime.isAfter(endTime) || slotInterval <= 0) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Invalid delivery slot configuration parameters.", null);
//        }
//
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst().orElse(new DeliverySlotConfig());
//        cfg.setDeliveryServicesStartTime(startTime);
//        cfg.setDeliveryServicesEndTime(endTime);
//        cfg.setSlotInterval(slotInterval);
//        deliverySlotConfigRepo.save(cfg);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration updated successfully.", null);
//    }
//
//    // ===================== Private Helpers ===================== //
//
//    private DeliverySlotConfig getDeliverySlotConfig() {
//        return deliverySlotConfigRepo.findAll().stream()
//                .findFirst()
//                .orElseThrow(() -> {
//                    log.error("No DeliverySlotConfig found.");
//                    return new InvalidDeliverySlotConfigException("Delivery slot configuration not found.");
//                });
//    }
//
//    private Driver findAndAssignDriverForOrder(LocalDate rentalDate, LocalDate returnDate,
//                                                LocalTime start, LocalTime end) {
//        List<Driver> drivers = driverRepo.findAll();
//        for (Driver d : drivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        List<Driver> eligible = new ArrayList<>();
//        for (Driver d : drivers) {
//            boolean availableAllDays = true;
//            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
//                if (!isDriverAvailableAtTime(d, day, start, end)) {
//                    availableAllDays = false;
//                    break;
//                }
//            }
//            if (availableAllDays) {
//                eligible.add(d);
//            }
//        }
//        if (eligible.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available for full period.");
//        }
//        return eligible.get(0); // choose first or implement better strategy
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasGeneral = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())
//                        && !from.isBefore(av.getStartTime()) && !to.isAfter(av.getEndTime()));
//        if (!hasGeneral) return false;
//
//        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo()) &&
//                        (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null ||
//                                !(to.isBefore(un.getUnavailableFromTime()) || from.isAfter(un.getUnavailableToTime()))));
//        return !hasUnavailOverlap;
//    }
//
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) return BigDecimal.ZERO;
//
//        long origDays  = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//        long origWeeks = (long) Math.ceil(origDays / 7.0);
//
//        BigDecimal totalBaseCost = rentalOrderItemRepo.findByRentalOrder(order).stream()
//                .map(RentalOrderItem::getRentalPrice)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        BigDecimal weeklyCost = origWeeks > 0
//                ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
//                : totalBaseCost;
//
//        long weeksLate = (long) Math.ceil(daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;
//
//        return weeklyCost.multiply(BigDecimal.valueOf(weeksLate))
//                .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
//                .setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private BigDecimal calculateWeeklyRentalRate(long rentalWeeks) {
//        return weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .map(WeeklyRate::getRate)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//    }
//
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> categories = cartItems.stream()
//                .map(i -> i.getProduct().getCategory())
//                .collect(Collectors.toSet());
//        BigDecimal total = BigDecimal.ZERO;
//        List<CostManagement> configs = costManagementRepo.findByCategoryIn(categories);
//        if (configs.isEmpty()) {
//            log.warn("No security deposit config found. Defaulting to 0.");
//            return BigDecimal.ZERO;
//        }
//        for (String cat : categories) {
//            BigDecimal dep = configs.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(cat))
//                    .map(CostManagement::getSecurityDeposit)
//                    .findFirst().orElse(BigDecimal.ZERO);
//            total = total.add(dep);
//        }
//        return total;
//    }
//
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            log.warn("No store locations found. Cannot calculate delivery charge accurately. Returning zero.");
//            return BigDecimal.ZERO;
//        }
//        Optional<StoreLocation> nearestStore = storeLocations.stream()
//                .min(Comparator.comparingDouble(store ->
//                        calculateDistance(store.getLatitude(), store.getLongitude(),
//                                deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//                ));
//        if (nearestStore.isEmpty()) {
//            log.error("Could not find a nearest store for delivery address. Returning -1.");
//            return BigDecimal.valueOf(-1);
//        }
//        double distance = calculateDistance(
//                nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
//                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//        if (applicableRate.isEmpty()) {
//            log.warn("No applicable delivery distance rate found for distance {}. Returning -1.", distance);
//            return BigDecimal.valueOf(-1);
//        }
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//    }
//
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//        double a = Math.pow(Math.sin(dLat / 2), 2) +
//                Math.cos(rLat1) * Math.cos(rLat2) *
//                        Math.pow(Math.sin(dLon / 2), 2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        return EARTH_RADIUS_MILES * c;
//    }
//
//    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(ro.getId());
//        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setDeliveryAddressId(ro.getDeliveryAddress() != null ? ro.getDeliveryAddress().getId() : null);
//        dto.setDriverId(ro.getDriver() != null ? ro.getDriver().getId() : null);
//        dto.setRentalDate(ro.getRentalDate());
//        dto.setReturnDate(ro.getReturnDate());
//        dto.setDeliveryTimeSlotLabel(ro.getDeliveryTimeSlotLabel());
//        dto.setActualReturnDate(ro.getActualReturnDate());
//        dto.setDeliveryOption(ro.getDeliveryOption());
//        dto.setTotalCost(ro.getTotalCost());
//        dto.setDeliveryStatus(ro.getRentalStatus());
//        dto.setDamageReport(ro.getDamageReport());
//        dto.setLateFee(ro.getLateFee());
//        dto.setFeedback(ro.getFeedback());
//        dto.setSecurityDeposit(ro.getSecurityDeposit());
//
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(ro);
//        dto.setOrderItems(items.stream()
//                .map(i -> new RentalOrderDTO.OrderItemDTO(
//                        i.getProduct().getId(),
//                        i.getQuantity(),
//                        i.getRentalPrice()))
//                .collect(Collectors.toList()));
//        return dto;
//    }
//}

//============================1st priority==================

//
//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import com.rental.util.SlotLabelUtil;
//import jakarta.persistence.criteria.Predicate;
//import jakarta.validation.Valid;
//import org.hibernate.Hibernate;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.domain.*;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.*;
//import java.time.temporal.ChronoUnit;
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//public class RentalServiceImpl implements RentalService {
//
//    private static final Logger log = LoggerFactory.getLogger(RentalServiceImpl.class);
//
//    @Autowired private WeeklyRateConfigRepository weeklyRateRepo;
//    @Autowired private CartItemRepository cartItemRepo;
//    @Autowired private UserRepository userRepo;
//    @Autowired private ProductRepository productRepo;
//    @Autowired private RentalOrderRepository rentalOrderRepo;
//    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;
//    @Autowired private DeliveryAddressRepository deliveryAddressRepo;
//    @Autowired private DeliveryAddressService deliveryAddressService;
//    @Autowired private DriverRepository driverRepo;
//    @Autowired private StoreLocationRepository storeLocationRepo;
//    @Autowired private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//    @Autowired private EmailService emailService;
//    @Autowired private CostManagementRepository costManagementRepo;
//    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");
//
//    /* ===================== PUBLIC METHODS ===================== */
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request) {
//        log.info("Initiating rental order for user {}", request.getUserId());
//
//        if (request.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
//
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + request.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//        }
//
//        LocalDate today = LocalDate.now(ZONE_ID);
//        if (request.getRentalDate() == null || request.getReturnDate() == null ||
//                request.getRentalDate().isAfter(request.getReturnDate()) ||
//                request.getRentalDate().isBefore(today)) {
//            throw new InvalidDateRangeException("Invalid rental dates. Rental date must be today/future and before return date.");
//        }
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int intervalMin        = cfg.getSlotInterval();
//
//        LocalTime[] times;
//        try {
//            times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
//        } catch (IllegalArgumentException e) {
//            throw new InvalidSlotLabelException(e.getMessage());
//        }
//        LocalTime rentalStart = times[0];
//        LocalTime rentalEnd   = times[1];
//
//        if (rentalStart.isBefore(serviceStart) || rentalEnd.isAfter(serviceEnd)) {
//            throw new SlotOutOfServiceHoursException("Slot outside service hours (" + serviceStart + "-" + serviceEnd + ").");
//        }
//        long duration = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
//        if (duration <= 0 || duration % intervalMin != 0) {
//            throw new InvalidSlotDurationException("Duration must be positive and multiple of " + intervalMin + " mins.");
//        }
//
//        // stock validation
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
//            }
//        }
//
//        long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);
//        BigDecimal weeklyRate = calculateWeeklyRentalRate(rentalWeeks);
//
//        int quantity = 0;
//        BigDecimal itemsCost = BigDecimal.ZERO;
//        for (CartItem item : cartItems) {
//            quantity += item.getQuantity();
//            itemsCost = itemsCost.add(weeklyRate.multiply(BigDecimal.valueOf(item.getQuantity())));
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        BigDecimal deliveryCharge  = BigDecimal.ZERO;
//        DeliveryAddress address    = null;
//
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                throw new InvalidRequestException("Delivery address ID required for HOME_DELIVERY.");
//            }
//            address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                throw new OutOfDeliveryRangeException("Selected delivery address is outside delivery range.");
//            }
//            deliveryCharge = calculateDeliveryChargeForAddress(address);
//            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new DeliveryChargeNotFoundException("Could not determine delivery charge for address.");
//            }
//        }
//
//        BigDecimal totalCost = itemsCost.add(securityDeposit).add(deliveryCharge);
//
//        Map<String, Object> addrMap = new HashMap<>();
//        if (address != null) {
//            addrMap.put("street", address.getStreet());
//            addrMap.put("city", address.getCity());
//            addrMap.put("state", address.getState());
//            addrMap.put("zipCode", address.getZipCode());
//        }
//
//        List<WeeklyRate> weeklyRates = weeklyRateRepo.findAll().stream()
//                .filter(r -> r.getWeek() <= rentalWeeks)
//                .sorted(Comparator.comparingInt(WeeklyRate::getWeek))
//                .collect(Collectors.toList());
//
//        List<Map<String, Object>> weeklyBreakdown = new ArrayList<>();
//        for (WeeklyRate r : weeklyRates) {
//            Map<String, Object> m = new HashMap<>();
//            m.put("weekNumber", r.getWeek());
//            m.put("rate", r.getRate().setScale(2, RoundingMode.HALF_UP));
//            weeklyBreakdown.add(m);
//        }
//
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        resp.put("deliveryCharge", deliveryCharge.setScale(2, RoundingMode.HALF_UP));
//        resp.put("rentalDate", request.getRentalDate().toString());
//        resp.put("returnDate", request.getReturnDate().toString());
//        resp.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
//        resp.put("weeklyRateBreakdown", weeklyBreakdown);
//        resp.put("rentalWeeks", rentalWeeks);
//        resp.put("totalweeklyRentalRate", itemsCost.setScale(2, RoundingMode.HALF_UP));
//        resp.put("Quantity", quantity);
//        resp.put("deliveryOption", request.getDeliveryOption().name());
//        resp.put("deliveryAddress", addrMap);
//        resp.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
//        resp.put("message", "Proceed to payment");
//
//        return ResponseBuilder.build(HttpStatus.OK, "Initiate order success", resp);
//    }
//
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(Long userId, BigDecimal amountPaid, String stripeSessionId,
//                                                                       String stripePaymentIntentId, LocalDate rentalDate,
//                                                                       LocalDate returnDate, String deliveryTimeSlotLabel,
//                                                                       DeliveryOption deliveryOption, Long deliveryAddressId) {
//        if (userId == null) throw new UnauthorizedException("User ID required.");
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty.");
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime[] times = SlotLabelUtil.parseSlotLabel(deliveryTimeSlotLabel);
//        LocalTime rentalStart = times[0];
//        LocalTime rentalEnd   = times[1];
//
//        if (rentalStart.isBefore(cfg.getDeliveryServicesStartTime()) || rentalEnd.isAfter(cfg.getDeliveryServicesEndTime())) {
//            throw new SlotOutOfServiceHoursException("Slot outside service hours.");
//        }
//        long dur = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
//        if (dur <= 0 || dur % cfg.getSlotInterval() != 0) {
//            throw new InvalidSlotDurationException("Duration not aligned with slot interval.");
//        }
//
//        BigDecimal calcTotal = BigDecimal.ZERO;
//        long days = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
//        long weeks = (long) Math.ceil(days / 7.0);
//        BigDecimal weeklyRate = calculateWeeklyRentalRate(weeks);
//
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
//            }
//            calcTotal = calcTotal.add(weeklyRate.multiply(BigDecimal.valueOf(item.getQuantity())));
//        }
//
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        calcTotal = calcTotal.add(securityDeposit);
//
//        DeliveryAddress address = null;
//        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//            if (deliveryAddressId == null) throw new InvalidRequestException("Delivery address ID required.");
//            address = deliveryAddressRepo.findById(deliveryAddressId)
//                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found."));
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                throw new OutOfDeliveryRangeException("Address outside delivery range.");
//            }
//            BigDecimal charge = calculateDeliveryChargeForAddress(address);
//            if (charge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new DeliveryChargeNotFoundException("No delivery charge for address.");
//            }
//            calcTotal = calcTotal.add(charge);
//        }
//
//        if (amountPaid.compareTo(calcTotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
//            throw new PaymentAmountMismatchException("Payment amount mismatch.");
//        }
//
//        RentalOrder order = new RentalOrder();
//        order.setUser(user);
//        order.setDeliveryAddress(address);
//        order.setRentalDate(rentalDate);
//        order.setReturnDate(returnDate);
//        order.setDeliveryTimeSlotLabel(deliveryTimeSlotLabel);
//        order.setTotalCost(calcTotal.setScale(2, RoundingMode.HALF_UP));
//        order.setDeliveryOption(deliveryOption);
//        order.setStripeSessionId(stripeSessionId);
//        order.setStripePaymentIntentId(stripePaymentIntentId);
//        order.setSecurityDeposit(securityDeposit);
//
//        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//            try {
//                Driver assigned = findAndAssignDriverForOrder(rentalDate, returnDate, rentalStart, rentalEnd);
//                order.setDriver(assigned);
//                order.setRentalStatus(RentalStatus.CONFIRMED);
//                log.info("Driver {} assigned to order.", assigned.getId());
//            } catch (DriverNotAvailableException e) {
//                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//                log.warn("No driver auto-assigned: {}", e.getMessage());
//            }
//        } else {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//
//        rentalOrderRepo.save(order);
//
//        List<Map<String, Object>> emailItems = new ArrayList<>();
//        for (CartItem item : cartItems) {
//            Product product = productRepo.findById(item.getProduct().getId())
//                    .orElseThrow(() -> new ProductNotFoundException("Product not found."));
//
//            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//            productRepo.save(product);
//
//            RentalOrderItem roi = new RentalOrderItem();
//            roi.setRentalOrder(order);
//            roi.setProduct(product);
//            roi.setQuantity(item.getQuantity());
//            BigDecimal itemPrice = weeklyRate.multiply(BigDecimal.valueOf(item.getQuantity()));
//            roi.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//            rentalOrderItemRepo.save(roi);
//
//            Map<String, Object> itemMap = new HashMap<>();
//            itemMap.put("productName", product.getName());
//            itemMap.put("quantity", item.getQuantity());
//            itemMap.put("rentalPrice", weeklyRate.setScale(2, RoundingMode.HALF_UP));
//            itemMap.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
//            emailItems.add(itemMap);
//        }
//        cartItemRepo.deleteByUser(order.getUser());
//
//        try {
//            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailItems);
//        } catch (Exception e) {
//            log.error("Failed to send confirmation email: {}", e.getMessage());
//        }
//
//        Map<String, Object> result = new HashMap<>();
//        result.put("orderId", order.getId());
//        result.put("status", order.getRentalStatus().name());
//        result.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null);
//        return result;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
//        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
//        }
//
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int interval           = cfg.getSlotInterval();
//
//        Map<String, Set<LocalTime>> pointsByDate = new HashMap<>();
//        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//            pointsByDate.put(d.toString(), new TreeSet<>());
//        }
//
//        for (Driver driver : drivers) {
//            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//                final LocalDate loopDate = d; // <-- effectively final
//                Set<LocalTime> possible = new TreeSet<>();
//                LocalTime current = serviceStart;
//                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                    LocalTime s = current;
//                    LocalTime e = current.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, loopDate, s, e)) {
//                        possible.add(s);
//                    }
//                    current = e;
//                }
//                pointsByDate.get(loopDate.toString()).addAll(possible);
//            }
//        }
//
//        Map<String, List<Map<String, LocalTime>>> finalMap = new HashMap<>();
//        for (Map.Entry<String, Set<LocalTime>> entry : pointsByDate.entrySet()) {
//            List<Map<String, LocalTime>> list = new ArrayList<>();
//            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
//            if (!sorted.isEmpty()) {
//                List<LocalTime[]> merged = new ArrayList<>();
//                LocalTime cs = sorted.get(0);
//                LocalTime ce = cs.plusMinutes(interval);
//                for (int i = 1; i < sorted.size(); i++) {
//                    LocalTime ns = sorted.get(i);
//                    if (ns.equals(ce)) {
//                        ce = ns.plusMinutes(interval);
//                    } else {
//                        merged.add(new LocalTime[]{cs, ce});
//                        cs = ns;
//                        ce = ns.plusMinutes(interval);
//                    }
//                }
//                merged.add(new LocalTime[]{cs, ce});
//
//                for (LocalTime[] m : merged) {
//                    LocalTime start = m[0];
//                    while (start.isBefore(m[1])) {
//                        LocalTime end = start.plusMinutes(interval);
//                        if (end.isAfter(m[1])) end = m[1];
//                        if (start.isBefore(end)) {
//                            Map<String, LocalTime> map = new HashMap<>();
//                            map.put("startTime", start);
//                            map.put("endTime", end);
//                            list.add(map);
//                        }
//                        start = end;
//                    }
//                }
//            }
//            finalMap.put(entry.getKey(), list);
//        }
//
//        if (finalMap.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots found.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Consolidated available time slots retrieved.", finalMap);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate) {
//        Driver driver = rentalDriver(driverId);
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int interval           = cfg.getSlotInterval();
//
//        Map<String, List<Map<String, LocalTime>>> result = new HashMap<>();
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            List<Map<String, LocalTime>> slots = new ArrayList<>();
//            LocalTime cur = serviceStart;
//            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
//                LocalTime s = cur;
//                LocalTime e = cur.plusMinutes(interval);
//                if (isDriverAvailableAtTime(driver, date, s, e)) {
//                    Map<String, LocalTime> map = new HashMap<>();
//                    map.put("startTime", s);
//                    map.put("endTime", e);
//                    slots.add(map);
//                }
//                cur = e;
//            }
//            result.put(date.toString(), slots);
//        }
//
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots in range for driver.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Driver time slots retrieved.", result);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> assignDriverToOrder(Long orderId, Long driverId) {
//        RentalOrder order = rentalOrder(orderId);
//
//        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Driver assignment only for HOME_DELIVERY orders.", null);
//        }
//
//        Driver driver = rentalDriver(driverId);
//
//        LocalTime[] times = SlotLabelUtil.parseSlotLabel(order.getDeliveryTimeSlotLabel());
//        LocalTime start = times[0], end = times[1];
//
//        boolean available = true;
//        for (LocalDate d = order.getRentalDate(); !d.isAfter(order.getReturnDate()); d = d.plusDays(1)) {
//            if (!isDriverAvailableAtTime(driver, d, start, end)) {
//                available = false;
//                break;
//            }
//        }
//        if (!available) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Driver " + driver.getFirstName() + " (ID: " + driverId + ") not available for period.", null);
//        }
//
//        order.setDriver(driver);
//        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
//            order.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//        rentalOrderRepo.save(order);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver " + driver.getFirstName() + " assigned to order " + orderId + ".", null);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId) {
//        RentalOrder order = rentalOrder(orderId);
//        return ResponseBuilder.build(HttpStatus.OK, "Order fetched successfully", mapEntityToDto(order));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId) {
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
//        List<RentalOrderDTO> dtos = rentalOrderRepo.findByUser(user).stream()
//                .map(this::mapEntityToDto)
//                .collect(Collectors.toList());
//        return ResponseBuilder.build(HttpStatus.OK, "Orders fetched successfully", dtos);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(int page, int size, String sortBy, String direction,
//                                                              String status, Long userId, Long driverId,
//                                                              LocalDate rentalDate, LocalDate returnDate) {
//        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sortBy));
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            if (status != null && !status.isEmpty()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            if (userId != null)   preds.add(cb.equal(root.get("user").get("id"), userId));
//            if (driverId != null) preds.add(cb.equal(root.get("driver").get("id"), driverId));
//            if (rentalDate != null) preds.add(cb.greaterThanOrEqualTo(root.get("rentalDate"), rentalDate));
//            if (returnDate != null) preds.add(cb.lessThanOrEqualTo(root.get("returnDate"), returnDate));
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//
//        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
//        resp.put("currentPage", pageRes.getNumber());
//        resp.put("totalItems", pageRes.getTotalElements());
//        resp.put("totalPages", pageRes.getTotalPages());
//
//        return ResponseBuilder.build(HttpStatus.OK, "Orders retrieved successfully", resp);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus) {
//        RentalOrder order = rentalOrder(orderId);
//        try {
//            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
//            order.setRentalStatus(status);
//            rentalOrderRepo.save(order);
//            return ResponseBuilder.build(HttpStatus.OK, "Status updated to " + newStatus, null);
//        } catch (IllegalArgumentException e) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Invalid status: " + newStatus + ". Valid values: " + Arrays.toString(RentalStatus.values()), null);
//        }
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrder(orderId);
//
//        if (order.getRentalStatus() == RentalStatus.RETURNED) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Order already returned.", null);
//        }
//        order.setActualReturnDate(LocalDate.now(ZONE_ID));
//        BigDecimal lateFee = calculateLateFee(order);
//        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        order.setRentalStatus(RentalStatus.RETURNED);
//        rentalOrderRepo.save(order);
//
//        rentalOrderItemRepo.findByRentalOrder(order).forEach(item -> {
//            Product p = item.getProduct();
//            p.setAvailableQuantity(p.getAvailableQuantity() + item.getQuantity());
//            productRepo.save(p);
//        });
//
//        Map<String, Object> data = new HashMap<>();
//        data.put("lateFee", lateFee.setScale(2, RoundingMode.HALF_UP));
//        return ResponseBuilder.build(HttpStatus.OK, "Order returned successfully", data);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
//        RentalOrder order = rentalOrder(orderId);
//        if (damageReport != null) order.setDamageReport(damageReport);
//        if (lateFee != null)      order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
//        if (feedback != null)     order.setFeedback(feedback);
//        rentalOrderRepo.save(order);
//        return ResponseBuilder.build(HttpStatus.OK, "Order details updated", null);
//    }
//
//    @Override
//    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
//        List<Map<String, Object>> timings = new ArrayList<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime start = cfg.getDeliveryServicesStartTime();
//        LocalTime end   = cfg.getDeliveryServicesEndTime();
//        int interval    = cfg.getSlotInterval();
//
//        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
//            final LocalDate loopDate = date; // <-- effectively final
//            for (Driver driver : drivers) {
//                LocalTime cur = start;
//                while (!cur.plusMinutes(interval).isAfter(end)) {
//                    LocalTime s = cur;
//                    LocalTime e = cur.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, loopDate, s, e)) {
//                        Map<String, Object> map = new HashMap<>();
//                        map.put("date", loopDate.toString());
//                        map.put("driverId", driver.getId());
//                        map.put("startTime", s);
//                        map.put("endTime", e);
//                        timings.add(map);
//                    }
//                    cur = e;
//                }
//            }
//        }
//        timings.sort(Comparator.comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
//                .thenComparing(m -> (LocalTime) m.get("startTime"))
//                .thenComparing(m -> (Long) m.get("driverId")));
//        return timings;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        int interval = cfg.getSlotInterval();
//        LocalTime slotStart = cfg.getDeliveryServicesStartTime();
//        LocalTime slotEnd   = cfg.getDeliveryServicesEndTime();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date; // <-- add this line
//            List<Map<String, LocalTime>> slotList = new ArrayList<>();
//            LocalTime cur = slotStart;
//            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
//                LocalTime s = cur;
//                LocalTime e = cur.plusMinutes(interval);
//                boolean available = drivers.stream()
//                        .anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, s, e));
//                if (available) {
//                    Map<String, LocalTime> map = new HashMap<>();
//                    map.put("startTime", s);
//                    map.put("endTime", e);
//                    slotList.add(map);
//                }
//                cur = e;
//            }
//            result.put(loopDate.toString(), slotList);
//        }
//
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots available in selected range.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Available delivery slots fetched successfully", result);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateDeliverySlotConfig(LocalTime startTime, LocalTime endTime, Integer slotInterval) {
//        if (startTime == null || endTime == null || slotInterval == null || startTime.isAfter(endTime) || slotInterval <= 0) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid delivery slot configuration parameters.", null);
//        }
//
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst().orElse(new DeliverySlotConfig());
//        cfg.setDeliveryServicesStartTime(startTime);
//        cfg.setDeliveryServicesEndTime(endTime);
//        cfg.setSlotInterval(slotInterval);
//        deliverySlotConfigRepo.save(cfg);
//
//        Map<String, Object> data = new HashMap<>();
//        data.put("deliverySlotId", cfg.getId());
//        data.put("deliveryServicesStartTime", cfg.getDeliveryServicesStartTime());
//        data.put("deliveryServicesEndTime", cfg.getDeliveryServicesEndTime());
//        data.put("slotInterval", cfg.getSlotInterval());
//
//        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration updated successfully", data);
//    }
//
//    /* ===================== PRIVATE HELPERS ===================== */
//
//    private DeliverySlotConfig getDeliverySlotConfig() {
//        return deliverySlotConfigRepo.findAll().stream()
//                .findFirst()
//                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot configuration not found."));
//    }
//
//    private Driver findAndAssignDriverForOrder(LocalDate rentalDate, LocalDate returnDate, LocalTime start, LocalTime end) {
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        List<Driver> eligible = new ArrayList<>();
//        for (Driver d : drivers) {
//            boolean availableAllDays = true;
//            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
//                if (!isDriverAvailableAtTime(d, day, start, end)) {
//                    availableAllDays = false;
//                    break;
//                }
//            }
//            if (availableAllDays) eligible.add(d);
//        }
//        if (eligible.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available for full period.");
//        }
//        return eligible.get(0);
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasGeneral = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())
//                        && !from.isBefore(av.getStartTime()) && !to.isAfter(av.getEndTime()));
//        if (!hasGeneral) return false;
//
//        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo()) &&
//                        (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null ||
//                                !(to.isBefore(un.getUnavailableFromTime()) || from.isAfter(un.getUnavailableToTime()))));
//        return !hasUnavailOverlap;
//    }
//
//    private BigDecimal calculateLateFee(RentalOrder order) {
//        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
//        if (daysLate <= 0) return BigDecimal.ZERO;
//
//        long origDays  = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//        long origWeeks = (long) Math.ceil(origDays / 7.0);
//
//        BigDecimal totalBaseCost = rentalOrderItemRepo.findByRentalOrder(order).stream()
//                .map(RentalOrderItem::getRentalPrice)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        BigDecimal weeklyCost = origWeeks > 0
//                ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
//                : totalBaseCost;
//
//        long weeksLate = (long) Math.ceil(daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;
//
//        return weeklyCost.multiply(BigDecimal.valueOf(weeksLate))
//                .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
//                .setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private BigDecimal calculateWeeklyRentalRate(long rentalWeeks) {
//        return weeklyRateRepo.findAll().stream()
//                .filter(rate -> rate.getWeek() <= rentalWeeks)
//                .map(WeeklyRate::getRate)
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//    }
//
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> categories = cartItems.stream()
//                .map(i -> i.getProduct().getCategory())
//                .collect(Collectors.toSet());
//        BigDecimal total = BigDecimal.ZERO;
//        List<CostManagement> configs = costManagementRepo.findByCategoryIn(categories);
//        if (configs.isEmpty()) {
//            log.warn("No security deposit config found. Defaulting to 0.");
//            return BigDecimal.ZERO;
//        }
//        for (String cat : categories) {
//            BigDecimal dep = configs.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(cat))
//                    .map(CostManagement::getSecurityDeposit)
//                    .findFirst().orElse(BigDecimal.ZERO);
//            total = total.add(dep);
//        }
//        return total;
//    }
//
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            log.warn("No store locations found. Cannot calculate delivery charge accurately. Returning zero.");
//            return BigDecimal.ZERO;
//        }
//        Optional<StoreLocation> nearestStore = storeLocations.stream()
//                .min(Comparator.comparingDouble(store ->
//                        calculateDistance(store.getLatitude(), store.getLongitude(),
//                                deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//                ));
//        if (nearestStore.isEmpty()) {
//            return BigDecimal.valueOf(-1);
//        }
//        double distance = calculateDistance(
//                nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
//                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//    }
//
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//        double a = Math.pow(Math.sin(dLat / 2), 2) +
//                Math.cos(rLat1) * Math.cos(rLat2) *
//                        Math.pow(Math.sin(dLon / 2), 2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        return EARTH_RADIUS_MILES * c;
//    }
//
//    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(ro.getId());
//        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setDeliveryAddressId(ro.getDeliveryAddress() != null ? ro.getDeliveryAddress().getId() : null);
//        dto.setDriverId(ro.getDriver() != null ? ro.getDriver().getId() : null);
//        dto.setRentalDate(ro.getRentalDate());
//        dto.setReturnDate(ro.getReturnDate());
//        dto.setDeliveryTimeSlotLabel(ro.getDeliveryTimeSlotLabel());
//        dto.setActualReturnDate(ro.getActualReturnDate());
//        dto.setDeliveryOption(ro.getDeliveryOption());
//        dto.setTotalCost(ro.getTotalCost());
//        dto.setDeliveryStatus(ro.getRentalStatus());
//        dto.setDamageReport(ro.getDamageReport());
//        dto.setLateFee(ro.getLateFee());
//        dto.setFeedback(ro.getFeedback());
//        dto.setSecurityDeposit(ro.getSecurityDeposit());
//
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(ro);
//        dto.setOrderItems(items.stream()
//                .map(i -> new RentalOrderDTO.OrderItemDTO(
//                        i.getProduct().getId(),
//                        i.getQuantity(),
//                        i.getRentalPrice()))
//                .collect(Collectors.toList()));
//        return dto;
//    }
//
//    private RentalOrder rentalOrder(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RentalOrderNotFoundException("Rental order not found with ID: " + orderId));
//    }
//
//    private Driver rentalDriver(Long driverId) {
//        Driver driver = driverRepo.findById(driverId)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found with ID: " + driverId));
//        Hibernate.initialize(driver.getDriverAvailabilities());
//        Hibernate.initialize(driver.getDriverUnavailabilities());
//        return driver;
//    }
//}

package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.enums.DeliveryOption;
import com.rental.enums.RentalStatus;
import com.rental.globalexception.*;
import com.rental.repository.*;
import com.rental.service.DeliveryAddressService;
import com.rental.service.EmailService;
import com.rental.service.RentalService;
import com.rental.util.SlotLabelUtil;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RentalServiceImpl implements RentalService {

    private static final Logger log = LoggerFactory.getLogger(RentalServiceImpl.class);

    @Autowired private WeeklyRateConfigRepository weeklyRateConfigRepo;
    @Autowired private CartItemRepository cartItemRepo;
    @Autowired private UserRepository userRepo;
    @Autowired private ProductRepository productRepo;
    @Autowired private RentalOrderRepository rentalOrderRepo;
    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;
    @Autowired private DeliveryAddressRepository deliveryAddressRepo;
    @Autowired private DeliveryAddressService deliveryAddressService;
    @Autowired private DriverRepository driverRepo;
    @Autowired private StoreLocationRepository storeLocationRepo;
    @Autowired private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
    @Autowired private EmailService emailService;
    @Autowired private CostManagementRepository costManagementRepo;
    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;

    private static final BigDecimal LATE_FEE_PER_DAY_PERCENTAGE = BigDecimal.valueOf(0.10);
    private static final double EARTH_RADIUS_MILES = 3958.8;
    private static final ZoneId ZONE_ID = ZoneId.of("Asia/Kolkata");

    /* ===================== PUBLIC METHODS ===================== */

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request) {
        log.info("Initiating rental order for user {}", request.getUserId());

        if (request.getUserId() == null) {
            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
        }

        User user = userRepo.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + request.getUserId()));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) {
            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
        }

        LocalDate today = LocalDate.now(ZONE_ID);
        if (request.getRentalDate() == null || request.getReturnDate() == null ||
                request.getRentalDate().isAfter(request.getReturnDate()) ||
                request.getRentalDate().isBefore(today)) {
            throw new InvalidDateRangeException("Invalid rental dates. Rental date must be today/future and before return date.");
        }

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
        int intervalMin        = cfg.getSlotInterval();

        LocalTime[] times;
        try {
            times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
        } catch (IllegalArgumentException e) {
            throw new InvalidSlotLabelException(e.getMessage());
        }
        LocalTime rentalStart = times[0];
        LocalTime rentalEnd   = times[1];

        if (rentalStart.isBefore(serviceStart) || rentalEnd.isAfter(serviceEnd)) {
            throw new SlotOutOfServiceHoursException("Slot outside service hours (" + serviceStart + "-" + serviceEnd + ").");
        }
        long duration = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
        if (duration <= 0 || duration % intervalMin != 0) {
            throw new InvalidSlotDurationException("Duration must be positive and multiple of " + intervalMin + " mins.");
        }

        // stock validation
        for (CartItem item : cartItems) {
            Product p = item.getProduct();
            if (p.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
            }
        }

        long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found."));

        WeeklyChargeResult chargeResult = calcWeeklyCharge(rentalWeeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

        int quantity = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
        BigDecimal itemsCost = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(quantity));

        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        BigDecimal deliveryCharge  = BigDecimal.ZERO;
        DeliveryAddress address    = null;

        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            if (request.getDeliveryAddressId() == null) {
                throw new InvalidRequestException("Delivery address ID required for HOME_DELIVERY.");
            }
            address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found with ID: " + request.getDeliveryAddressId()));

            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
                throw new OutOfDeliveryRangeException("Selected delivery address is outside delivery range.");
            }
            deliveryCharge = calculateDeliveryChargeForAddress(address);
            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                throw new DeliveryChargeNotFoundException("Could not determine delivery charge for address.");
            }
        }

        BigDecimal totalCost = itemsCost.add(securityDeposit).add(deliveryCharge);

        Map<String, Object> addrMap = new HashMap<>();
        if (address != null) {
            addrMap.put("street", address.getStreet());
            addrMap.put("city", address.getCity());
            addrMap.put("state", address.getState());
            addrMap.put("zipCode", address.getZipCode());
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        resp.put("deliveryCharge", deliveryCharge.setScale(2, RoundingMode.HALF_UP));
        resp.put("rentalDate", request.getRentalDate().toString());
        resp.put("returnDate", request.getReturnDate().toString());
        resp.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
        resp.put("weeklyRateBreakdown", chargeResult.breakdown); // list of maps
        resp.put("rentalWeeks", rentalWeeks);
        resp.put("totalweeklyRentalRate", itemsCost.setScale(2, RoundingMode.HALF_UP));
        resp.put("Quantity", quantity);
        resp.put("deliveryOption", request.getDeliveryOption().name());
        resp.put("deliveryAddress", addrMap);
        resp.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
        resp.put("message", "Proceed to payment");

        return ResponseBuilder.build(HttpStatus.OK, "Initiate order success", resp);
    }

    @Override
    @Transactional
    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(Long userId, BigDecimal amountPaid, String stripeSessionId,
                                                                       String stripePaymentIntentId, LocalDate rentalDate,
                                                                       LocalDate returnDate, String deliveryTimeSlotLabel,
                                                                       DeliveryOption deliveryOption, Long deliveryAddressId) {
        if (userId == null) throw new UnauthorizedException("User ID required.");

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty.");

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime[] times = SlotLabelUtil.parseSlotLabel(deliveryTimeSlotLabel);
        LocalTime rentalStart = times[0];
        LocalTime rentalEnd   = times[1];

        if (rentalStart.isBefore(cfg.getDeliveryServicesStartTime()) || rentalEnd.isAfter(cfg.getDeliveryServicesEndTime())) {
            throw new SlotOutOfServiceHoursException("Slot outside service hours.");
        }
        long dur = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
        if (dur <= 0 || dur % cfg.getSlotInterval() != 0) {
            throw new InvalidSlotDurationException("Duration not aligned with slot interval.");
        }

        long days = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
        long weeks = (long) Math.ceil(days / 7.0);

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found."));
        WeeklyChargeResult chargeResult = calcWeeklyCharge(weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

        BigDecimal calcTotal = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            Product p = item.getProduct();
            if (p.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
            }
            calcTotal = calcTotal.add(chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        calcTotal = calcTotal.add(securityDeposit);

        DeliveryAddress address = null;
        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            if (deliveryAddressId == null) throw new InvalidRequestException("Delivery address ID required.");
            address = deliveryAddressRepo.findById(deliveryAddressId)
                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found."));
            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
                throw new OutOfDeliveryRangeException("Address outside delivery range.");
            }
            BigDecimal charge = calculateDeliveryChargeForAddress(address);
            if (charge.compareTo(BigDecimal.ZERO) < 0) {
                throw new DeliveryChargeNotFoundException("No delivery charge for address.");
            }
            calcTotal = calcTotal.add(charge);
        }

        if (amountPaid.compareTo(calcTotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
            throw new PaymentAmountMismatchException("Payment amount mismatch.");
        }

        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setDeliveryAddress(address);
        order.setRentalDate(rentalDate);
        order.setReturnDate(returnDate);
        order.setDeliveryTimeSlotLabel(deliveryTimeSlotLabel);
        order.setTotalCost(calcTotal.setScale(2, RoundingMode.HALF_UP));
        order.setDeliveryOption(deliveryOption);
        order.setStripeSessionId(stripeSessionId);
        order.setStripePaymentIntentId(stripePaymentIntentId);
        order.setSecurityDeposit(securityDeposit);

        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            try {
                Driver assigned = findAndAssignDriverForOrder(rentalDate, returnDate, rentalStart, rentalEnd);
                order.setDriver(assigned);
                order.setRentalStatus(RentalStatus.CONFIRMED);
                log.info("Driver {} assigned to order.", assigned.getId());
            } catch (DriverNotAvailableException e) {
                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
                log.warn("No driver auto-assigned: {}", e.getMessage());
            }
        } else {
            order.setRentalStatus(RentalStatus.CONFIRMED);
        }

        rentalOrderRepo.save(order);

        List<Map<String, Object>> emailItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            Product product = productRepo.findById(item.getProduct().getId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found."));

            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
            productRepo.save(product);

            RentalOrderItem roi = new RentalOrderItem();
            roi.setRentalOrder(order);
            roi.setProduct(product);
            roi.setQuantity(item.getQuantity());
            BigDecimal itemPrice = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(item.getQuantity()));
            roi.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
            rentalOrderItemRepo.save(roi);

            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("productName", product.getName());
            itemMap.put("quantity", item.getQuantity());
            itemMap.put("rentalPrice", chargeResult.totalForPeriod.setScale(2, RoundingMode.HALF_UP));
            itemMap.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
            emailItems.add(itemMap);
        }
        cartItemRepo.deleteByUser(order.getUser());

        try {
            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailItems);
        } catch (Exception e) {
            log.error("Failed to send confirmation email: {}", e.getMessage());
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("status", order.getRentalStatus().name());
        result.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null);
        return result;
    }

    @Override
    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
        }

        List<Driver> drivers = driverRepo.findAll();
        drivers.forEach(d -> {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        });

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
        int interval           = cfg.getSlotInterval();

        Map<String, Set<LocalTime>> pointsByDate = new HashMap<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            pointsByDate.put(d.toString(), new TreeSet<>());
        }

        for (Driver driver : drivers) {
            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
                final LocalDate loopDate = d; // effectively final
                Set<LocalTime> possible = new TreeSet<>();
                LocalTime current = serviceStart;
                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
                    LocalTime s = current;
                    LocalTime e = current.plusMinutes(interval);
                    if (isDriverAvailableAtTime(driver, loopDate, s, e)) {
                        possible.add(s);
                    }
                    current = e;
                }
                pointsByDate.get(loopDate.toString()).addAll(possible);
            }
        }

        Map<String, List<Map<String, LocalTime>>> finalMap = new HashMap<>();
        for (Map.Entry<String, Set<LocalTime>> entry : pointsByDate.entrySet()) {
            List<Map<String, LocalTime>> list = new ArrayList<>();
            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
            if (!sorted.isEmpty()) {
                List<LocalTime[]> merged = new ArrayList<>();
                LocalTime cs = sorted.get(0);
                LocalTime ce = cs.plusMinutes(interval);
                for (int i = 1; i < sorted.size(); i++) {
                    LocalTime ns = sorted.get(i);
                    if (ns.equals(ce)) {
                        ce = ns.plusMinutes(interval);
                    } else {
                        merged.add(new LocalTime[]{cs, ce});
                        cs = ns;
                        ce = ns.plusMinutes(interval);
                    }
                }
                merged.add(new LocalTime[]{cs, ce});

                for (LocalTime[] m : merged) {
                    LocalTime start = m[0];
                    while (start.isBefore(m[1])) {
                        LocalTime end = start.plusMinutes(interval);
                        if (end.isAfter(m[1])) end = m[1];
                        if (start.isBefore(end)) {
                            Map<String, LocalTime> map = new HashMap<>();
                            map.put("startTime", start);
                            map.put("endTime", end);
                            list.add(map);
                        }
                        start = end;
                    }
                }
            }
            finalMap.put(entry.getKey(), list);
        }

        if (finalMap.values().stream().allMatch(List::isEmpty)) {
            return ResponseBuilder.build(HttpStatus.OK, "No slots found.", Collections.emptyMap());
        }
        return ResponseBuilder.build(HttpStatus.OK, "Consolidated available time slots retrieved.", finalMap);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriverAvailableTimeSlots(Long driverId, LocalDate startDate, LocalDate endDate) {
        Driver driver = rentalDriver(driverId);

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
        int interval           = cfg.getSlotInterval();

        Map<String, List<Map<String, LocalTime>>> result = new HashMap<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            List<Map<String, LocalTime>> slots = new ArrayList<>();
            LocalTime cur = serviceStart;
            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
                LocalTime s = cur;
                LocalTime e = cur.plusMinutes(interval);
                if (isDriverAvailableAtTime(driver, date, s, e)) {
                    Map<String, LocalTime> map = new HashMap<>();
                    map.put("startTime", s);
                    map.put("endTime", e);
                    slots.add(map);
                }
                cur = e;
            }
            result.put(date.toString(), slots);
        }

        if (result.values().stream().allMatch(List::isEmpty)) {
            return ResponseBuilder.build(HttpStatus.OK, "No slots in range for driver.", Collections.emptyMap());
        }
        return ResponseBuilder.build(HttpStatus.OK, "Driver time slots retrieved.", result);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> assignDriverToOrder(Long orderId, Long driverId) {
        RentalOrder order = rentalOrder(orderId);

        if (order.getDeliveryOption() != DeliveryOption.HOME_DELIVERY) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Driver assignment only for HOME_DELIVERY orders.", null);
        }

        Driver driver = rentalDriver(driverId);

        LocalTime[] times = SlotLabelUtil.parseSlotLabel(order.getDeliveryTimeSlotLabel());
        LocalTime start = times[0], end = times[1];

        boolean available = true;
        for (LocalDate d = order.getRentalDate(); !d.isAfter(order.getReturnDate()); d = d.plusDays(1)) {
            if (!isDriverAvailableAtTime(driver, d, start, end)) {
                available = false;
                break;
            }
        }
        if (!available) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Driver " + driver.getFirstName() + " (ID: " + driverId + ") not available for period.", null);
        }

        order.setDriver(driver);
        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
            order.setRentalStatus(RentalStatus.CONFIRMED);
        }
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK, "Driver " + driver.getFirstName() + " assigned to order " + orderId + ".", null);
    }

    @Override
    public ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId) {
        RentalOrder order = rentalOrder(orderId);
        return ResponseBuilder.build(HttpStatus.OK, "Order fetched successfully", mapEntityToDto(order));
    }

    @Override
    public ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
        List<RentalOrderDTO> dtos = rentalOrderRepo.findByUser(user).stream()
                .map(this::mapEntityToDto)
                .collect(Collectors.toList());
        return ResponseBuilder.build(HttpStatus.OK, "Orders fetched successfully", dtos);
    }

    @Override
    public ResponseEntity<SuccessResponse> getAllRentalOrders(int page, int size, String sortBy, String direction,
                                                              String status, Long userId, Long driverId,
                                                              LocalDate rentalDate, LocalDate returnDate) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sortBy));
        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (status != null && !status.isEmpty()) {
                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
            }
            if (userId != null)   preds.add(cb.equal(root.get("user").get("id"), userId));
            if (driverId != null) preds.add(cb.equal(root.get("driver").get("id"), driverId));
            if (rentalDate != null) preds.add(cb.greaterThanOrEqualTo(root.get("rentalDate"), rentalDate));
            if (returnDate != null) preds.add(cb.lessThanOrEqualTo(root.get("returnDate"), returnDate));
            return cb.and(preds.toArray(new Predicate[0]));
        };

        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);
        Map<String, Object> resp = new HashMap<>();
        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
        resp.put("currentPage", pageRes.getNumber());
        resp.put("totalItems", pageRes.getTotalElements());
        resp.put("totalPages", pageRes.getTotalPages());

        return ResponseBuilder.build(HttpStatus.OK, "Orders retrieved successfully", resp);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateRentalOrderStatus(Long orderId, String newStatus) {
        RentalOrder order = rentalOrder(orderId);
        try {
            RentalStatus status = RentalStatus.valueOf(newStatus.toUpperCase());
            order.setRentalStatus(status);
            rentalOrderRepo.save(order);
            return ResponseBuilder.build(HttpStatus.OK, "Status updated to " + newStatus, null);
        } catch (IllegalArgumentException e) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Invalid status: " + newStatus + ". Valid values: " + Arrays.toString(RentalStatus.values()), null);
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> returnRentalOrder(Long orderId) {
        RentalOrder order = rentalOrder(orderId);

        if (order.getRentalStatus() == RentalStatus.RETURNED) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Order already returned.", null);
        }
        order.setActualReturnDate(LocalDate.now(ZONE_ID));
        BigDecimal lateFee = calculateLateFee(order);
        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
        order.setRentalStatus(RentalStatus.RETURNED);
        rentalOrderRepo.save(order);

        rentalOrderItemRepo.findByRentalOrder(order).forEach(item -> {
            Product p = item.getProduct();
            p.setAvailableQuantity(p.getAvailableQuantity() + item.getQuantity());
            productRepo.save(p);
        });

        Map<String, Object> data = new HashMap<>();
        data.put("lateFee", lateFee.setScale(2, RoundingMode.HALF_UP));
        return ResponseBuilder.build(HttpStatus.OK, "Order returned successfully", data);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateRentalDetails(Long orderId, String damageReport, BigDecimal lateFee, String feedback) {
        RentalOrder order = rentalOrder(orderId);
        if (damageReport != null) order.setDamageReport(damageReport);
        if (lateFee != null)      order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));
        if (feedback != null)     order.setFeedback(feedback);
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK, "Order details updated", null);
    }

    @Override
    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
        List<Map<String, Object>> timings = new ArrayList<>();
        List<Driver> drivers = driverRepo.findAll();
        drivers.forEach(d -> {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        });

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime start = cfg.getDeliveryServicesStartTime();
        LocalTime end   = cfg.getDeliveryServicesEndTime();
        int interval    = cfg.getSlotInterval();

        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            final LocalDate loopDate = date; // effectively final
            for (Driver driver : drivers) {
                LocalTime cur = start;
                while (!cur.plusMinutes(interval).isAfter(end)) {
                    LocalTime s = cur;
                    LocalTime e = cur.plusMinutes(interval);
                    if (isDriverAvailableAtTime(driver, loopDate, s, e)) {
                        Map<String, Object> map = new HashMap<>();
                        map.put("date", loopDate.toString());
                        map.put("driverId", driver.getId());
                        map.put("startTime", s);
                        map.put("endTime", e);
                        timings.add(map);
                    }
                    cur = e;
                }
            }
        }
        timings.sort(Comparator.comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
                .thenComparing(m -> (LocalTime) m.get("startTime"))
                .thenComparing(m -> (Long) m.get("driverId")));
        return timings;
    }

    @Override
    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
        DeliverySlotConfig cfg = getDeliverySlotConfig();
        int interval = cfg.getSlotInterval();
        LocalTime slotStart = cfg.getDeliveryServicesStartTime();
        LocalTime slotEnd   = cfg.getDeliveryServicesEndTime();

        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
        List<Driver> drivers = driverRepo.findAll();
        drivers.forEach(d -> {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        });

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            final LocalDate loopDate = date;
            List<Map<String, LocalTime>> slotList = new ArrayList<>();
            LocalTime cur = slotStart;
            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
                LocalTime s = cur;
                LocalTime e = cur.plusMinutes(interval);
                boolean available = drivers.stream()
                        .anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, s, e));
                if (available) {
                    Map<String, LocalTime> map = new HashMap<>();
                    map.put("startTime", s);
                    map.put("endTime", e);
                    slotList.add(map);
                }
                cur = e;
            }
            result.put(loopDate.toString(), slotList);
        }

        if (result.values().stream().allMatch(List::isEmpty)) {
            return ResponseBuilder.build(HttpStatus.OK, "No slots available in selected range.", Collections.emptyMap());
        }
        return ResponseBuilder.build(HttpStatus.OK, "Available delivery slots fetched successfully", result);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> updateDeliverySlotConfig(LocalTime startTime, LocalTime endTime, Integer slotInterval) {
        if (startTime == null || endTime == null || slotInterval == null || startTime.isAfter(endTime) || slotInterval <= 0) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid delivery slot configuration parameters.", null);
        }

        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst().orElse(new DeliverySlotConfig());
        cfg.setDeliveryServicesStartTime(startTime);
        cfg.setDeliveryServicesEndTime(endTime);
        cfg.setSlotInterval(slotInterval);
        deliverySlotConfigRepo.save(cfg);

        Map<String, Object> data = new HashMap<>();
        data.put("deliverySlotId", cfg.getId());
        data.put("deliveryServicesStartTime", cfg.getDeliveryServicesStartTime());
        data.put("deliveryServicesEndTime", cfg.getDeliveryServicesEndTime());
        data.put("slotInterval", cfg.getSlotInterval());

        return ResponseBuilder.build(HttpStatus.OK, "Delivery slot configuration updated successfully", data);
    }

    /* ===================== PRIVATE HELPERS ===================== */

    private static class WeeklyChargeResult {
        BigDecimal totalForPeriod; // sum of all weeks for ONE unit
        List<Map<String, Object>> breakdown; // week -> amount
    }

    private WeeklyChargeResult calcWeeklyCharge(long weeks, BigDecimal base, BigDecimal step) {
        if (weeks <= 0) {
            WeeklyChargeResult r = new WeeklyChargeResult();
            r.totalForPeriod = BigDecimal.ZERO;
            r.breakdown = Collections.emptyList();
            return r;
        }
        List<Map<String, Object>> list = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 1; i <= weeks; i++) {
            BigDecimal amt = base.add(step.multiply(BigDecimal.valueOf(i - 1L)));
            total = total.add(amt);
            Map<String, Object> m = new HashMap<>();
            m.put("weekNumber", i);
            m.put("rate", amt.setScale(2, RoundingMode.HALF_UP));
            list.add(m);
        }
        WeeklyChargeResult res = new WeeklyChargeResult();
        res.totalForPeriod = total;
        res.breakdown = list;
        return res;
    }

    private DeliverySlotConfig getDeliverySlotConfig() {
        return deliverySlotConfigRepo.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot configuration not found."));
    }

    private Driver findAndAssignDriverForOrder(LocalDate rentalDate, LocalDate returnDate, LocalTime start, LocalTime end) {
        List<Driver> drivers = driverRepo.findAll();
        drivers.forEach(d -> {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        });

        List<Driver> eligible = new ArrayList<>();
        for (Driver d : drivers) {
            boolean availableAllDays = true;
            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
                if (!isDriverAvailableAtTime(d, day, start, end)) {
                    availableAllDays = false;
                    break;
                }
            }
            if (availableAllDays) eligible.add(d);
        }
        if (eligible.isEmpty()) {
            throw new DriverNotAvailableException("No drivers available for full period.");
        }
        return eligible.get(0);
    }

    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
        boolean hasGeneral = driver.getDriverAvailabilities().stream()
                .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) && !date.isAfter(av.getAvailableTo())
                        && !from.isBefore(av.getStartTime()) && !to.isAfter(av.getEndTime()));
        if (!hasGeneral) return false;

        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) && !date.isAfter(un.getUnavailableTo()) &&
                        (un.getUnavailableFromTime() == null || un.getUnavailableToTime() == null ||
                                !(to.isBefore(un.getUnavailableFromTime()) || from.isAfter(un.getUnavailableToTime()))));
        return !hasUnavailOverlap;
    }

    private BigDecimal calculateLateFee(RentalOrder order) {
        if (order.getActualReturnDate() == null || order.getActualReturnDate().isBefore(order.getReturnDate())) {
            return BigDecimal.ZERO;
        }
        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
        if (daysLate <= 0) return BigDecimal.ZERO;

        long origDays  = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
        long origWeeks = (long) Math.ceil(origDays / 7.0);

        BigDecimal totalBaseCost = rentalOrderItemRepo.findByRentalOrder(order).stream()
                .map(RentalOrderItem::getRentalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal weeklyCost = origWeeks > 0
                ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
                : totalBaseCost;

        long weeksLate = (long) Math.ceil(daysLate / 7.0);
        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;

        return weeklyCost.multiply(BigDecimal.valueOf(weeksLate))
                .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
        Set<String> categories = cartItems.stream()
                .map(i -> i.getProduct().getCategory())
                .collect(Collectors.toSet());
        BigDecimal total = BigDecimal.ZERO;
        List<CostManagement> configs = costManagementRepo.findByCategoryIn(categories);
        if (configs.isEmpty()) {
            log.warn("No security deposit config found. Defaulting to 0.");
            return BigDecimal.ZERO;
        }
        for (String cat : categories) {
            BigDecimal dep = configs.stream()
                    .filter(c -> c.getCategory().equalsIgnoreCase(cat))
                    .map(CostManagement::getSecurityDeposit)
                    .findFirst().orElse(BigDecimal.ZERO);
            total = total.add(dep);
        }
        return total;
    }

    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
        if (storeLocations.isEmpty()) {
            log.warn("No store locations found. Cannot calculate delivery charge accurately. Returning zero.");
            return BigDecimal.ZERO;
        }
        Optional<StoreLocation> nearestStore = storeLocations.stream()
                .min(Comparator.comparingDouble(store ->
                        calculateDistance(store.getLatitude(), store.getLongitude(),
                                deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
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

    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
        RentalOrderDTO dto = new RentalOrderDTO();
        dto.setId(ro.getId());
        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
        dto.setDeliveryAddressId(ro.getDeliveryAddress() != null ? ro.getDeliveryAddress().getId() : null);
        dto.setDriverId(ro.getDriver() != null ? ro.getDriver().getId() : null);
        dto.setRentalDate(ro.getRentalDate());
        dto.setReturnDate(ro.getReturnDate());
        dto.setDeliveryTimeSlotLabel(ro.getDeliveryTimeSlotLabel());
        dto.setActualReturnDate(ro.getActualReturnDate());
        dto.setDeliveryOption(ro.getDeliveryOption());
        dto.setTotalCost(ro.getTotalCost());
        dto.setDeliveryStatus(ro.getRentalStatus());
        dto.setDamageReport(ro.getDamageReport());
        dto.setLateFee(ro.getLateFee());
        dto.setFeedback(ro.getFeedback());
        dto.setSecurityDeposit(ro.getSecurityDeposit());

        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(ro);
        dto.setOrderItems(items.stream()
                .map(i -> new RentalOrderDTO.OrderItemDTO(
                        i.getProduct().getId(),
                        i.getQuantity(),
                        i.getRentalPrice()))
                .collect(Collectors.toList()));
        return dto;
    }

    private RentalOrder rentalOrder(Long orderId) {
        return rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RentalOrderNotFoundException("Rental order not found with ID: " + orderId));
    }

    private Driver rentalDriver(Long driverId) {
        Driver driver = driverRepo.findById(driverId)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found with ID: " + driverId));
        Hibernate.initialize(driver.getDriverAvailabilities());
        Hibernate.initialize(driver.getDriverUnavailabilities());
        return driver;
    }
}
