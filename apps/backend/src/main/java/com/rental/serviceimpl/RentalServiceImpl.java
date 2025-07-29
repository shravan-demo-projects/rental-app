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
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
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
    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
    
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("hh:mm a");

    
    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request) {
//        log.info("Initiating rental order for user {}", request.getUserId());
//
//        if (request.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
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
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        LocalTime[] times;
//        try {
//            times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
//        } catch (IllegalArgumentException e) {
//            throw new InvalidSlotLabelException(e.getMessage());
//        }
//        LocalTime slotStart = times[0];
//        LocalTime slotEnd   = times[1];
//
//        if (slotStart.isBefore(serviceStart) || slotEnd.isAfter(serviceEnd)) {
//            throw new SlotOutOfServiceHoursException("Selected time slot is outside service hours (" + serviceStart + "-" + serviceEnd + ").");
//        }
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException("Insufficient stock for product: " + p.getName() + " (Available: " + p.getAvailableQuantity() + ", Requested: " + item.getQuantity() + ")");
//            }
//        }
//
//        long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found. Please contact support."));
//        WeeklyChargeResult chargeResult = calcWeeklyCharge(rentalWeeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//        int totalQuantity = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
//        BigDecimal itemsRentalCost = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(totalQuantity));
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        BigDecimal deliveryCharge  = BigDecimal.ZERO;
//        DeliveryAddress address = null;
//        StoreLocation selectedStore = null;
//
//        Map<String, Object> responseDetails = new HashMap<>();
//        responseDetails.put("rentalDate", request.getRentalDate().toString());
//        responseDetails.put("returnDate", request.getReturnDate().toString());
//        responseDetails.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
//        responseDetails.put("totalRentalDays", rentalDays);
//        responseDetails.put("totalRentalWeeks", rentalWeeks);
//        responseDetails.put("weeklyRateBreakdown", chargeResult.breakdown); 
//        responseDetails.put("totalItemsQuantity", totalQuantity);
//        responseDetails.put("itemsRentalCost", itemsRentalCost.setScale(2, RoundingMode.HALF_UP));
//        responseDetails.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        responseDetails.put("deliveryOption", request.getDeliveryOption().name());
//
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                throw new InvalidRequestException("Delivery address ID is required for HOME_DELIVERY.");
//            }
//            address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                throw new OutOfDeliveryRangeException("Selected delivery address is outside our service delivery range.");
//            }
//            deliveryCharge = calculateDeliveryChargeForAddress(address);
//            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new DeliveryChargeNotFoundException("Could not determine delivery charge for the selected address. Please try another address or contact support.");
//            }
//
//            BigDecimal totalAmount = itemsRentalCost.add(securityDeposit).add(deliveryCharge);
//
//            Map<String, Object> deliveryAddressMap = new HashMap<>();
//            deliveryAddressMap.put("street", address.getStreet());
//            deliveryAddressMap.put("city", address.getCity());
//            deliveryAddressMap.put("state", address.getState());
//            deliveryAddressMap.put("zipCode", address.getZipCode());
//
//            responseDetails.put("deliveryCharge", deliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("deliveryAddress", deliveryAddressMap);
//            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("nextStep", "Proceed to payment to confirm your order. You will be redirected to our secure payment gateway.");
//
//            return ResponseBuilder.build(HttpStatus.OK, "Home Delivery Order Summary", responseDetails);
//
//        } else if(request.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//        	if (request.getStoreLocationId() == null) {
//                throw new InvalidRequestException("Store Location ID is required for Store Pickup.");
//            }
//                selectedStore = storeLocationRepo.findById(request.getStoreLocationId())
//                        .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + request.getStoreLocationId()));
//
//                BigDecimal totalAmount = itemsRentalCost.add(securityDeposit);
//
//                Map<String, Object> storeInfo = new HashMap<>();
//                storeInfo.put("storeId", selectedStore.getId());
//                storeInfo.put("storeName", selectedStore.getName());
//                storeInfo.put("storeAddress", selectedStore.getAddress());
//                storeInfo.put("pickupInstructions", "Please collect your items at our \"" + selectedStore.getName() + "\" store located at \"" + selectedStore.getAddress() + "\" during your selected time slot. Payment will be collected at the store upon pickup.");
//
//                responseDetails.put("storeDetails", storeInfo);
//                responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
//                responseDetails.put("paymentMethod", "Pay at store (Cash, Card, or UPI options available at location)");
//                responseDetails.put("nextStep", "Your order details are confirmed. You will receive an email shortly. Please visit the store for pickup at the scheduled time.");
//
//                return ResponseBuilder.build(HttpStatus.OK, "Store Pickup Order Summary", responseDetails);
//            }
//         else {
//            throw new InvalidRequestException("Invalid delivery option selected.");
//        }
//    }

//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request) {
//        log.info("Initiating rental order for user {}", request.getUserId());
//
//        // 1. User & cart validations
//        if (request.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
//        User user = userRepo.findById(request.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + request.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//        }
//
//        // 2. Date validations
//        LocalDate today = LocalDate.now(ZONE_ID);
//        if (request.getRentalDate() == null
//                || request.getReturnDate() == null
//                || request.getRentalDate().isAfter(request.getReturnDate())
//                || request.getRentalDate().isBefore(today)) {
//            throw new InvalidDateRangeException(
//                    "Invalid rental dates. Rental date must be today/future and before return date.");
//        }
//
//        // 3. Slot validations
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        LocalTime[] times;
//        try {
//            times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
//        } catch (IllegalArgumentException e) {
//            throw new InvalidSlotLabelException(e.getMessage());
//        }
//        LocalTime slotStart = times[0];
//        LocalTime slotEnd   = times[1];
//        if (slotStart.isBefore(serviceStart) || slotEnd.isAfter(serviceEnd)) {
//            throw new SlotOutOfServiceHoursException(
//                    "Selected time slot is outside service hours (" + serviceStart + " - " + serviceEnd + ").");
//        }
//
//        // 4. Stock availability
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException(
//                        "Insufficient stock for product: " + p.getName() +
//                        " (Available: " + p.getAvailableQuantity() +
//                        ", Requested: " + item.getQuantity() + ")");
//            }
//        }
//
//        // 5. Compute rental duration
//        long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);
//
//        // 6. Weekly rate breakdown
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException(
//                        "Weekly rate configuration not found. Please contact support."));
//        WeeklyChargeResult chargeResult = calcWeeklyCharge(
//                rentalWeeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//        // 7. NEW: Ensure rental cost does not exceed item price
//        BigDecimal itemsRentalCost = BigDecimal.ZERO;
//        int totalQuantity = 0;
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            int qty = item.getQuantity();
//            BigDecimal rentalPerItem = chargeResult.totalForPeriod;
//            BigDecimal rentalTotal   = rentalPerItem.multiply(BigDecimal.valueOf(qty));
//            BigDecimal maxAllowed    = p.getPrice().multiply(BigDecimal.valueOf(qty));
//            if (rentalTotal.compareTo(maxAllowed) > 0) {
//                throw new InvalidRequestException(
//                        "Rental cost for product '" + p.getName() + "' (" + rentalTotal +
//                        ") exceeds its price limit (" + maxAllowed + ").");
//            }
//            itemsRentalCost = itemsRentalCost.add(rentalTotal);
//            totalQuantity  += qty;
//        }
//
//        // 8. Security deposit & delivery setup
//        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//        BigDecimal deliveryCharge  = BigDecimal.ZERO;
//        DeliveryAddress address    = null;
//        StoreLocation selectedStore= null;
//
//        // 9. Build response details
//        Map<String, Object> responseDetails = new HashMap<>();
//        responseDetails.put("rentalDate",            request.getRentalDate().toString());
//        responseDetails.put("returnDate",            request.getReturnDate().toString());
//        responseDetails.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
//        responseDetails.put("totalRentalDays",       rentalDays);
//        responseDetails.put("totalRentalWeeks",      rentalWeeks);
//        responseDetails.put("weeklyRateBreakdown",   chargeResult.breakdown);
//        responseDetails.put("totalItemsQuantity",    totalQuantity);
//        responseDetails.put("itemsRentalCost",       itemsRentalCost.setScale(2, RoundingMode.HALF_UP));
//        responseDetails.put("securityDeposit",       securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        responseDetails.put("deliveryOption",        request.getDeliveryOption().name());
//
//        // 10. Delivery option branches
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            if (request.getDeliveryAddressId() == null) {
//                throw new InvalidRequestException("Delivery address ID is required for HOME_DELIVERY.");
//            }
//            address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new AddressNotFoundException(
//                            "Delivery address not found with ID: " + request.getDeliveryAddressId()));
//
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                throw new OutOfDeliveryRangeException(
//                        "Selected delivery address is outside our service delivery range.");
//            }
//            deliveryCharge = calculateDeliveryChargeForAddress(address);
//            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new DeliveryChargeNotFoundException(
//                        "Could not determine delivery charge for the selected address. Please try another address or contact support.");
//            }
//
//            BigDecimal totalAmount = itemsRentalCost.add(securityDeposit).add(deliveryCharge);
//
//            Map<String, Object> deliveryAddressMap = new HashMap<>();
//            deliveryAddressMap.put("street",  address.getStreet());
//            deliveryAddressMap.put("city",    address.getCity());
//            deliveryAddressMap.put("state",   address.getState());
//            deliveryAddressMap.put("zipCode", address.getZipCode());
//
//            responseDetails.put("deliveryCharge",       deliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("deliveryAddress",      deliveryAddressMap);
//            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("nextStep",
//                    "Proceed to payment to confirm your order. You will be redirected to our secure payment gateway.");
//
//            return ResponseBuilder.build(HttpStatus.OK, "Home Delivery Order Summary", responseDetails);
//
//        } else if (request.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//            if (request.getStoreLocationId() == null) {
//                throw new InvalidRequestException("Store Location ID is required for Store Pickup.");
//            }
//            selectedStore = storeLocationRepo.findById(request.getStoreLocationId())
//                    .orElseThrow(() -> new StoreNotFoundException(
//                            "Store not found with ID: " + request.getStoreLocationId()));
//
//            BigDecimal totalAmount = itemsRentalCost.add(securityDeposit);
//
//            Map<String, Object> storeInfo = new HashMap<>();
//            storeInfo.put("storeId",            selectedStore.getId());
//            storeInfo.put("storeName",          selectedStore.getName());
//            storeInfo.put("storeAddress",       selectedStore.getAddress());
//            storeInfo.put("pickupInstructions",
//                    "Please collect your items at our \"" + selectedStore.getName() +
//                    "\" store located at \"" + selectedStore.getAddress() +
//                    "\" during your selected time slot. Payment will be collected at the store upon pickup.");
//
//            responseDetails.put("storeDetails",         storeInfo);
//            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("paymentMethod",        "Pay at store (Cash, Card, or UPI options available at location)");
//            responseDetails.put("nextStep",
//                    "Your order details are confirmed. You will receive an email shortly. Please visit the store for pickup at the scheduled time.");
//
//            return ResponseBuilder.build(HttpStatus.OK, "Store Pickup Order Summary", responseDetails);
//
//        } else {
//            throw new InvalidRequestException("Invalid delivery option selected.");
//        }
//    }

    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request) {
//        log.info("Initiating rental order for user {}", request.getUserId());
//
//        if (request.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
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
//        LocalTime[] times;
//        try {
//            times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
//        } catch (IllegalArgumentException e) {
//            throw new InvalidSlotLabelException(e.getMessage());
//        }
//        LocalTime slotStart = times[0];
//        LocalTime slotEnd   = times[1];
//
//        if (slotStart.isBefore(serviceStart) || slotEnd.isAfter(serviceEnd)) {
//            throw new SlotOutOfServiceHoursException(
//                "Selected time slot is outside service hours (" + serviceStart + "-" + serviceEnd + ")."
//            );
//        }
//
//        // ensure stock
//        for (CartItem item : cartItems) {
//            Product p = item.getProduct();
//            if (p.getAvailableQuantity() < item.getQuantity()) {
//                throw new InsufficientStockException(
//                    "Insufficient stock for product: " + p.getName() +
//                    " (Available: " + p.getAvailableQuantity() +
//                    ", Requested: " + item.getQuantity() + ")"
//                );
//            }
//        }
//
//        long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll()
//                .stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException(
//                    "Weekly rate configuration not found. Please contact support."
//                ));
//        WeeklyChargeResult chargeResult = calcWeeklyCharge(
//            rentalWeeks,
//            rateCfg.getBaseWeekAmount(),
//            rateCfg.getRecursiveAmount()
//        );
//
//        int totalQuantity        = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
//        BigDecimal itemsRentalCost = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(totalQuantity));
//        BigDecimal securityDeposit  = calculateSecurityDepositForCart(cartItems);
//        BigDecimal deliveryCharge   = BigDecimal.ZERO;
//        DeliveryAddress address     = null;
//        StoreLocation selectedStore = null;
//
//        // Build the common part of the summary
//        Map<String, Object> responseDetails = new HashMap<>();
//        responseDetails.put("rentalDate",             request.getRentalDate().toString());
//        responseDetails.put("returnDate",             request.getReturnDate().toString());
////        responseDetails.put("deliveryTimeSlotLabel",  request.getDeliveryTimeSlotLabel());
//        responseDetails.put("totalRentalDays",        rentalDays);
//        responseDetails.put("totalRentalWeeks",       rentalWeeks);
//        responseDetails.put("weeklyRateBreakdown",    chargeResult.breakdown);
//        responseDetails.put("totalItemsQuantity",     totalQuantity);
//        responseDetails.put("itemsRentalCost",        itemsRentalCost.setScale(2, RoundingMode.HALF_UP));
//        responseDetails.put("securityDeposit",        securityDeposit.setScale(2, RoundingMode.HALF_UP));
//        responseDetails.put("deliveryOption",         request.getDeliveryOption().name());
//
//        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//            // must have address
//            if (request.getDeliveryAddressId() == null) {
//                throw new InvalidRequestException("Delivery address ID is required for HOME_DELIVERY.");
//            }
//            address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//                    .orElseThrow(() -> new AddressNotFoundException(
//                        "Delivery address not found with ID: " + request.getDeliveryAddressId()
//                    ));
//
//            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//                throw new OutOfDeliveryRangeException(
//                    "Selected delivery address is outside our service delivery range."
//                );
//            }
//            deliveryCharge = calculateDeliveryChargeForAddress(address);
//            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//                throw new DeliveryChargeNotFoundException(
//                    "Could not determine delivery charge for the selected address. Please try another address or contact support."
//                );
//            }
//
//            BigDecimal purchaseLimit = cartItems.stream()
//                .map(ci -> ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//            BigDecimal totalAmount = itemsRentalCost
//                .add(securityDeposit)
//                .add(deliveryCharge);
//
//            if (totalAmount.compareTo(purchaseLimit) > 0) {
//            	totalAmount = purchaseLimit;
//            	responseDetails.put("note",
//                "Total (rental + deposit + delivery) exceeded item price—capped to purchase price.");
//          }
//            
//            Map<String, Object> deliveryAddressMap = new HashMap<>();
//            deliveryAddressMap.put("street",  address.getStreet());
//            deliveryAddressMap.put("city",    address.getCity());
//            deliveryAddressMap.put("state",   address.getState());
//            deliveryAddressMap.put("zipCode", address.getZipCode());
//
//            responseDetails.put("deliveryCharge",       deliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("deliveryAddress",      deliveryAddressMap);
//            responseDetails.put("deliveryTimeSlotLabel",  request.getDeliveryTimeSlotLabel());
//            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("nextStep",             "Proceed to payment to confirm your order. You will be redirected to our secure payment gateway.");
//
//            return ResponseBuilder.build(HttpStatus.OK, "Home Delivery Order Summary", responseDetails);
//
//        } else if (request.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//            if (request.getStoreLocationId() == null) {
//                throw new InvalidRequestException("Store Location ID is required for Store Pickup.");
//            }
//            selectedStore = storeLocationRepo.findById(request.getStoreLocationId())
//                    .orElseThrow(() -> new StoreNotFoundException(
//                        "Store not found with ID: " + request.getStoreLocationId()
//                    ));
//
//            BigDecimal purchaseLimit = cartItems.stream()
//                .map(ci -> ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//            
//            
//
//            BigDecimal totalAmount = itemsRentalCost.add(securityDeposit);
//            
//            
//
//            if (totalAmount.compareTo(purchaseLimit) > 0) {
//            	totalAmount = purchaseLimit;
//            	responseDetails.put("note",
//                "Total (rental + deposit) exceeded item price—capped to purchase price.");
//          }
//
//            Map<String, Object> storeInfo = new HashMap<>();
//            storeInfo.put("storeId",            selectedStore.getId());
//            storeInfo.put("storeName",          selectedStore.getName());
//            storeInfo.put("storeAddress",       selectedStore.getAddress());
//            storeInfo.put("pickupInstructions",
//                "Please collect your items at our \"" +
//                selectedStore.getName() +
//                "\" store located at \"" +
//                selectedStore.getAddress() +
//                "\" during your selected time slot. Payment will be collected at the store upon pickup."
//            );
//
//            String dayName = request.getRentalDate()
//                    .getDayOfWeek()
//                    .getDisplayName(TextStyle.FULL, Locale.ENGLISH);
//            Optional<BusinessHour> maybeHours = selectedStore.getBusinessHours().stream()
//            .filter(bh -> bh.getDay().equalsIgnoreCase(dayName))
//            .findFirst();
//
//             String pickupWindow;
//             if (maybeHours.isPresent()) {
//                  BusinessHour bh = maybeHours.get();
//                  LocalTime open = LocalTime.parse(bh.getOpenTime());
//                  LocalTime close = LocalTime.parse(bh.getCloseTime());
//                  pickupWindow = open.format(TIME_FORMATTER) + " – " + close.format(TIME_FORMATTER);
//             } else {
//                  pickupWindow = "Closed on " + dayName;
//             }
//
//            
//            
//            responseDetails.put("storeDetails",        storeInfo);
//            responseDetails.put("storeAvailableTimings", pickupWindow);
//            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
//            responseDetails.put("paymentMethod",       "Pay at store (Cash, Card, or UPI options available at location)");
//            responseDetails.put("nextStep",            "Your order details are confirmed. You will receive an email shortly. Please visit the store for pickup at the scheduled time.");
//
//            return ResponseBuilder.build(HttpStatus.OK, "Store Pickup Order Summary", responseDetails);
//        } else {
//            throw new InvalidRequestException("Invalid delivery option selected.");
//        }
//    }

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
        if (request.getRentalDate() == null
                || request.getReturnDate() == null
                || request.getRentalDate().isAfter(request.getReturnDate())
                || request.getRentalDate().isBefore(today)) {
            throw new InvalidDateRangeException(
                    "Invalid rental dates. Rental date must be today/future and before return date.");
        }

        // 3. Compute rental cost & deposit
        long rentalDays = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException(
                        "Weekly rate configuration not found. Please contact support."));
        WeeklyChargeResult chargeResult = calcWeeklyCharge(
                rentalWeeks,
                rateCfg.getBaseWeekAmount(),
                rateCfg.getRecursiveAmount()
        );

        int totalQuantity = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
        BigDecimal itemsRentalCost = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(totalQuantity));
        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);

        // Prepare common response details
        Map<String, Object> responseDetails = new HashMap<>();
        responseDetails.put("rentalDate", request.getRentalDate().toString());
        responseDetails.put("returnDate", request.getReturnDate().toString());
        responseDetails.put("totalRentalDays", rentalDays);
        responseDetails.put("totalRentalWeeks", rentalWeeks);
        responseDetails.put("weeklyRateBreakdown", chargeResult.breakdown);
        responseDetails.put("totalItemsQuantity", totalQuantity);
        responseDetails.put("itemsRentalCost", itemsRentalCost.setScale(2, RoundingMode.HALF_UP));
        responseDetails.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        responseDetails.put("deliveryOption", request.getDeliveryOption().name());

        // 4. Branch by delivery option
        if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
            // require slot label
            if (request.getDeliveryTimeSlotLabel() == null || request.getDeliveryTimeSlotLabel().isBlank()) {
                throw new InvalidRequestException("Delivery time slot label is required for HOME_DELIVERY.");
            }
            // parse & validate slot
            DeliverySlotConfig cfg = getDeliverySlotConfig();
            LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
            LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
            LocalTime[] times;
            try {
                times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
            } catch (IllegalArgumentException e) {
                throw new InvalidSlotLabelException(e.getMessage());
            }
            LocalTime slotStart = times[0];
            LocalTime slotEnd   = times[1];
            if (slotStart.isBefore(serviceStart) || slotEnd.isAfter(serviceEnd)) {
                throw new SlotOutOfServiceHoursException(
                    "Selected time slot is outside service hours (" +
                    serviceStart.format(TIME_FORMATTER) + " – " +
                    serviceEnd.format(TIME_FORMATTER) + ")."
                );
            }

            // address & charge
            if (request.getDeliveryAddressId() == null) {
                throw new InvalidRequestException("Delivery address ID is required for HOME_DELIVERY.");
            }
            DeliveryAddress address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
                    .orElseThrow(() -> new AddressNotFoundException(
                        "Delivery address not found with ID: " + request.getDeliveryAddressId()
                    ));
            if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
                throw new OutOfDeliveryRangeException(
                    "Selected delivery address is outside our service delivery range."
                );
            }
            BigDecimal deliveryCharge = calculateDeliveryChargeForAddress(address);
            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                throw new DeliveryChargeNotFoundException(
                    "Could not determine delivery charge for the selected address. Please try another address or contact support."
                );
            }

            BigDecimal purchaseLimit = cartItems.stream()
                .map(ci -> ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalAmount = itemsRentalCost.add(securityDeposit).add(deliveryCharge);
            if (totalAmount.compareTo(purchaseLimit) > 0) {
                totalAmount = purchaseLimit;
                responseDetails.put("note",
                    "Total (rental + deposit + delivery) exceeded item price—capped to purchase price.");
            }

            Map<String, Object> addrMap = new HashMap<>();
            addrMap.put("street",  address.getStreet());
            addrMap.put("city",    address.getCity());
            addrMap.put("state",   address.getState());
            addrMap.put("zipCode", address.getZipCode());
            responseDetails.put("deliveryCharge",       deliveryCharge.setScale(2, RoundingMode.HALF_UP));
            responseDetails.put("deliveryAddress",      addrMap);
            responseDetails.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
            responseDetails.put("nextStep",
                "Proceed to payment to confirm your order. You will be redirected to our secure payment gateway.");

            return ResponseBuilder.build(HttpStatus.OK,
                    "Home Delivery Order Summary",
                    responseDetails
            );

        } else if (request.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
            // require store
            if (request.getStoreLocationId() == null) {
                throw new InvalidRequestException("Store Location ID is required for STORE_PICKUP.");
            }
            StoreLocation store = storeLocationRepo.findById(request.getStoreLocationId())
                    .orElseThrow(() -> new StoreNotFoundException(
                        "Store not found with ID: " + request.getStoreLocationId()
                    ));

            BigDecimal purchaseLimit = cartItems.stream()
                .map(ci -> ci.getProduct().getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalAmount = itemsRentalCost.add(securityDeposit);
            if (totalAmount.compareTo(purchaseLimit) > 0) {
                totalAmount = purchaseLimit;
                responseDetails.put("note",
                    "Total (rental + deposit) exceeded item price—capped to purchase price.");
            }

            Map<String, Object> storeInfo = new HashMap<>();
            storeInfo.put("storeId",      store.getId());
            storeInfo.put("storeName",    store.getName());
            storeInfo.put("storeAddress", store.getAddress());
            storeInfo.put("pickupInstructions",
                "Please collect your items at our \"" + store.getName() +
                "\" store located at \"" + store.getAddress() +
                "\". Payment will be collected at the store upon pickup.");
            

            // compute store timings for the rental date
//            String dayName = request.getRentalDate()
//                    .getDayOfWeek()
//                    .getDisplayName(TextStyle.FULL, Locale.ENGLISH);
//            Optional<BusinessHour> maybe = store.getBusinessHours().stream()
//                .filter(bh -> bh.getDay().equalsIgnoreCase(dayName))
//                .findFirst();
//            String pickupWindow;
//            if (maybe.isPresent()) {
//                BusinessHour bh = maybe.get();
//                LocalTime open  = LocalTime.parse(bh.getOpenTime());
//                LocalTime close = LocalTime.parse(bh.getCloseTime());
//                pickupWindow = open.format(TIME_FORMATTER)
//                             + " – "
//                             + close.format(TIME_FORMATTER);
//            } else {
//                pickupWindow = "Closed on " + dayName;
//            }
//            
//            storeInfo.put(
//            	    "pickupInstructions",
//            	    "Please pickup the item between " + pickupWindow + "."
//            	);
            responseDetails.put("storeDetails", storeInfo);
            responseDetails.put("estimatedTotalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
            responseDetails.put("paymentMethod",
                "Pay at store (Cash, Card, or UPI options available at location)");
            responseDetails.put("nextStep",
                "Your order details are confirmed. You will receive an email shortly. Please visit the store for pickup during the above window.");

            return ResponseBuilder.build(HttpStatus.OK,
                    "Store Pickup Order Summary",
                    responseDetails
            );

        } else {
            throw new InvalidRequestException("Invalid delivery option selected.");
        }
    }

    
    @Override
    @Transactional
    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(Long userId, BigDecimal amountPaid, String stripeSessionId,
                                                                       String stripePaymentIntentId, LocalDate rentalDate,
                                                                       LocalDate returnDate, String deliveryTimeSlotLabel,
                                                                       DeliveryOption deliveryOption, Long deliveryAddressId,
                                                                       Long storeLocationId 
                                                                       ) {
        if (userId == null) throw new UnauthorizedException("User ID required.");
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty. Cannot confirm order without items.");

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime[] times = SlotLabelUtil.parseSlotLabel(deliveryTimeSlotLabel);
        LocalTime rentalSlotStart = times[0];
        LocalTime rentalSlotEnd   = times[1];

        if (rentalSlotStart.isBefore(cfg.getDeliveryServicesStartTime()) || rentalSlotEnd.isAfter(cfg.getDeliveryServicesEndTime())) {
            throw new SlotOutOfServiceHoursException("Selected time slot is outside service hours configured. Please select a valid slot.");
        }
        long rentalDays = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
        long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found. Please contact support."));
        WeeklyChargeResult chargeResult = calcWeeklyCharge(rentalWeeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

        BigDecimal calculatedTotalCost = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            Product p = item.getProduct();
            if (p.getAvailableQuantity() < item.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for product: " + p.getName() + ". Please adjust your cart or contact support.");
            }
            calculatedTotalCost = calculatedTotalCost.add(chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        calculatedTotalCost = calculatedTotalCost.add(securityDeposit);

        DeliveryAddress deliveryAddress = null;
        StoreLocation pickupStore = null;
        BigDecimal deliveryCharge = BigDecimal.ZERO;

        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            if (deliveryAddressId == null) throw new InvalidRequestException("Delivery address ID required for Home Delivery.");
            deliveryAddress = deliveryAddressRepo.findById(deliveryAddressId)
                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found."));

            if (!deliveryAddressService.isDeliverable(deliveryAddress.getLatitude(), deliveryAddress.getLongitude())) {
                throw new OutOfDeliveryRangeException("Delivery address is outside our service range.");
            }
            deliveryCharge = calculateDeliveryChargeForAddress(deliveryAddress);
            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                throw new DeliveryChargeNotFoundException("Could not determine delivery charge for address. Please re-select or contact support.");
            }
            calculatedTotalCost = calculatedTotalCost.add(deliveryCharge);
        } else if (deliveryOption == DeliveryOption.STORE_PICKUP) {
            if (storeLocationId == null) throw new InvalidRequestException("Store location ID required for Store Pickup.");
            pickupStore = storeLocationRepo.findById(storeLocationId)
                    .orElseThrow(() -> new StoreNotFoundException("Store location not found with ID: " + storeLocationId));
        }
        if (amountPaid.compareTo(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP)) != 0) {
            if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
                throw new PaymentAmountMismatchException("Payment amount mismatch. Expected: " + calculatedTotalCost.setScale(2, RoundingMode.HALF_UP) + ", Received: " + amountPaid.setScale(2, RoundingMode.HALF_UP));
            }
        }

        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setDeliveryAddress(deliveryAddress);
        order.setStoreLocation(pickupStore); 
        order.setRentalDate(rentalDate);
        order.setReturnDate(returnDate);
        order.setDeliveryTimeSlotLabel(deliveryTimeSlotLabel);
        order.setTotalCost(calculatedTotalCost.setScale(2, RoundingMode.HALF_UP));
        order.setDeliveryOption(deliveryOption);
        order.setStripeSessionId(stripeSessionId);
        order.setStripePaymentIntentId(stripePaymentIntentId);
        order.setSecurityDeposit(securityDeposit);

        Driver assignedDriver = null;
        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            try {
                assignedDriver = findAndAssignDriverForOrder(rentalDate, returnDate, rentalSlotStart, rentalSlotEnd);
                order.setDriver(assignedDriver);
                order.setRentalStatus(RentalStatus.CONFIRMED);
                log.info("Driver {} assigned to order {}.", assignedDriver.getId(), order.getId());
            } catch (DriverNotAvailableException e) {
                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
                log.warn("No driver auto-assigned for order {}: {}", order.getId(), e.getMessage());
            }
        } else { 
            order.setRentalStatus(RentalStatus.CONFIRMED); 
        }

        order = rentalOrderRepo.save(order);

        List<Map<String, Object>> emailItems = new ArrayList<>();
        for (CartItem item : cartItems) {
            Product product = productRepo.findById(item.getProduct().getId())
                    .orElseThrow(() -> new ProductNotFoundException("Product not found with ID: " + item.getProduct().getId() + " during order confirmation."));

            product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
            productRepo.save(product);

            RentalOrderItem roi = new RentalOrderItem();
            roi.setRentalOrder(order);
            roi.setProduct(product);
            roi.setQuantity(item.getQuantity());
            BigDecimal itemRentalPrice = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(item.getQuantity()));
            roi.setRentalPrice(itemRentalPrice.setScale(2, RoundingMode.HALF_UP));
            rentalOrderItemRepo.save(roi);

            Map<String, Object> itemMap = new HashMap<>();
            itemMap.put("productName", product.getName());
            itemMap.put("quantity", item.getQuantity());
            itemMap.put("rentalPricePerItem", chargeResult.totalForPeriod.setScale(2, RoundingMode.HALF_UP)); 
            itemMap.put("totalItemCost", itemRentalPrice.setScale(2, RoundingMode.HALF_UP));
            emailItems.add(itemMap);
        }
        cartItemRepo.deleteByUser(order.getUser());

        try {
            emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailItems, deliveryCharge, securityDeposit, deliveryOption, pickupStore, assignedDriver);
            log.info("Order confirmation email sent to user {} for order {}.", user.getEmail(), order.getId());

            if (assignedDriver != null) {
                emailService.sendDriverAssignmentEmail(assignedDriver.getEmail(), order, user);
                log.info("Driver assignment email sent to driver {} for order {}.", assignedDriver.getEmail(), order.getId());
            }
        } catch (Exception e) {
            log.error("Failed to send one or more confirmation/assignment emails for order {}: {}", order.getId(), e.getMessage(), e);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("orderStatus", order.getRentalStatus().name());
        result.put("securityDepositPaid", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        result.put("totalAmountConfirmed", calculatedTotalCost.setScale(2, RoundingMode.HALF_UP));
        result.put("deliveryOption", order.getDeliveryOption().name());
        result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null);
        result.put("message", "Rental order created and confirmed successfully!");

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
    private static class WeeklyChargeResult {
        BigDecimal totalForPeriod;
        List<Map<String, Object>> breakdown;     }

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

//===========================IMP================


//@Override
//@Transactional
//public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest request) {
//  log.info("Initiating rental order for user {}", request.getUserId());
//  if (request.getUserId() == null) {
//      throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//  }
//  User user = userRepo.findById(request.getUserId())
//          .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + request.getUserId()));
//  List<CartItem> cartItems = cartItemRepo.findByUser(user);
//  if (cartItems.isEmpty()) {
//      throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//  }
//  LocalDate today = LocalDate.now(ZONE_ID);
//  if (request.getRentalDate() == null || request.getReturnDate() == null ||
//          request.getRentalDate().isAfter(request.getReturnDate()) ||
//          request.getRentalDate().isBefore(today)) {
//      throw new InvalidDateRangeException("Invalid rental dates. Rental date must be today/future and before return date.");
//  }
//  DeliverySlotConfig cfg = getDeliverySlotConfig();
//  LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//  LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//  int intervalMin        = cfg.getSlotInterval();
//  LocalTime[] times;
//  try {
//      times = SlotLabelUtil.parseSlotLabel(request.getDeliveryTimeSlotLabel());
//  } catch (IllegalArgumentException e) {
//      throw new InvalidSlotLabelException(e.getMessage());
//  }
//  LocalTime rentalStart = times[0];
//  LocalTime rentalEnd   = times[1];
//
//  if (rentalStart.isBefore(serviceStart) || rentalEnd.isAfter(serviceEnd)) {
//      throw new SlotOutOfServiceHoursException("Slot outside service hours (" + serviceStart + "-" + serviceEnd + ").");
//  }
//  long duration = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
//  if (duration <= 0 || duration % intervalMin != 0) {
//      throw new InvalidSlotDurationException("Duration must be positive and multiple of " + intervalMin + " mins.");
//  }
//
//  for (CartItem item : cartItems) {
//      Product p = item.getProduct();
//      if (p.getAvailableQuantity() < item.getQuantity()) {
//          throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
//      }
//  }
//  long rentalDays  = ChronoUnit.DAYS.between(request.getRentalDate(), request.getReturnDate()) + 1;
//  long rentalWeeks = (long) Math.ceil(rentalDays / 7.0);
//  WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//          .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found."));
//  WeeklyChargeResult chargeResult = calcWeeklyCharge(rentalWeeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//  int quantity = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
//  BigDecimal itemsCost = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(quantity));
//  BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//  BigDecimal deliveryCharge  = BigDecimal.ZERO;
//  DeliveryAddress address    = null;
//  Map<String, Object> storeData = new HashMap<>();
//  if (request.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//      if (request.getDeliveryAddressId() == null) {
//          throw new InvalidRequestException("Delivery address ID required for HOME_DELIVERY.");
//      }
//      address = deliveryAddressRepo.findById(request.getDeliveryAddressId())
//              .orElseThrow(() -> new AddressNotFoundException("Delivery address not found with ID: " + request.getDeliveryAddressId()));
//      if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//          throw new OutOfDeliveryRangeException("Selected delivery address is outside delivery range.");
//      }
//      deliveryCharge = calculateDeliveryChargeForAddress(address);
//      if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
//          throw new DeliveryChargeNotFoundException("Could not determine delivery charge for address.");
//      }
//  }
//  else if(request.getDeliveryOption()==DeliveryOption.STORE_PICKUP) {
//  	 if (request.getStoreLocationId() == null)
//           throw new InvalidRequestException("Store location ID required for STORE_PICKUP.");
//
//       StoreLocation store = storeLocationRepo.findById(request.getStoreLocationId())
//           .orElseThrow(() -> new StoreNotFoundException(
//               "Store not found with ID: " + request.getStoreLocationId()));
//       
//       storeData.put("storeName",       store.getName());
//       storeData.put("storeAddress",    store.getAddress());
//       storeData.put("paymentMethod",   "Pay at store (Cash or UPI)");
//       storeData.put("message",         "Please collect your items at our “"
//                                 + store.getName() + "” store located at “"
//                                 + store.getAddress() + "”.");
//   }
//
//  BigDecimal totalCost = itemsCost.add(securityDeposit).add(deliveryCharge);
//
//  Map<String, Object> addrMap = new HashMap<>();
//  if (address != null) {
//      addrMap.put("street", address.getStreet());
//      addrMap.put("city", address.getCity());
//      addrMap.put("state", address.getState());
//      addrMap.put("zipCode", address.getZipCode());
//  }
//
//  Map<String, Object> resp = new HashMap<>();
//  resp.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//  resp.put("deliveryCharge", deliveryCharge.setScale(2, RoundingMode.HALF_UP));
//  resp.put("rentalDate", request.getRentalDate().toString());
//  resp.put("returnDate", request.getReturnDate().toString());
//  resp.put("deliveryTimeSlotLabel", request.getDeliveryTimeSlotLabel());
//  resp.put("weeklyRateBreakdown", chargeResult.breakdown); // list of maps
//  resp.put("rentalWeeks", rentalWeeks);
//  resp.put("totalweeklyRentalRate", itemsCost.setScale(2, RoundingMode.HALF_UP));
//  resp.put("Quantity", quantity);
//  resp.put("deliveryOption", request.getDeliveryOption().name());
//  resp.put("deliveryAddress", addrMap);
//  resp.put("totalAmount", totalCost.setScale(2, RoundingMode.HALF_UP));
//  resp.put("message", "Proceed to payment");
//
//  return ResponseBuilder.build(HttpStatus.OK, "Initiate order success", resp);
//}

//
//@Override
//@Transactional
//public Map<String, Object> createAndConfirmRentalOrderAfterPayment(Long userId, BigDecimal amountPaid, String stripeSessionId,
//                                                                 String stripePaymentIntentId, LocalDate rentalDate,
//                                                                 LocalDate returnDate, String deliveryTimeSlotLabel,
//                                                                 DeliveryOption deliveryOption, Long deliveryAddressId) {
//  if (userId == null) throw new UnauthorizedException("User ID required.");
//  User user = userRepo.findById(userId)
//          .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
//  List<CartItem> cartItems = cartItemRepo.findByUser(user);
//  if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty.");
//  DeliverySlotConfig cfg = getDeliverySlotConfig();
//  LocalTime[] times = SlotLabelUtil.parseSlotLabel(deliveryTimeSlotLabel);
//  LocalTime rentalStart = times[0];
//  LocalTime rentalEnd   = times[1];
//  if (rentalStart.isBefore(cfg.getDeliveryServicesStartTime()) || rentalEnd.isAfter(cfg.getDeliveryServicesEndTime())) {
//      throw new SlotOutOfServiceHoursException("Slot outside service hours.");
//  }
//  long dur = ChronoUnit.MINUTES.between(rentalStart, rentalEnd);
//  if (dur <= 0 || dur % cfg.getSlotInterval() != 0) {
//      throw new InvalidSlotDurationException("Duration not aligned with slot interval.");
//  }
//  long days = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
//  long weeks = (long) Math.ceil(days / 7.0);
//
//  WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//          .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found."));
//  WeeklyChargeResult chargeResult = calcWeeklyCharge(weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//  BigDecimal calcTotal = BigDecimal.ZERO;
//  for (CartItem item : cartItems) {
//      Product p = item.getProduct();
//      if (p.getAvailableQuantity() < item.getQuantity()) {
//          throw new InsufficientStockException("Insufficient stock for product: " + p.getName());
//      }
//      calcTotal = calcTotal.add(chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(item.getQuantity())));
//  }
//  BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
//  calcTotal = calcTotal.add(securityDeposit);
//  DeliveryAddress address = null;
//  if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//      if (deliveryAddressId == null) throw new InvalidRequestException("Delivery address ID required.");
//      address = deliveryAddressRepo.findById(deliveryAddressId)
//              .orElseThrow(() -> new AddressNotFoundException("Delivery address not found."));
//      if (!deliveryAddressService.isDeliverable(address.getLatitude(), address.getLongitude())) {
//          throw new OutOfDeliveryRangeException("Address outside delivery range.");
//      }
//      BigDecimal charge = calculateDeliveryChargeForAddress(address);
//      if (charge.compareTo(BigDecimal.ZERO) < 0) {
//          throw new DeliveryChargeNotFoundException("No delivery charge for address.");
//      }
//      calcTotal = calcTotal.add(charge);
//  }
//  if (amountPaid.compareTo(calcTotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
//      throw new PaymentAmountMismatchException("Payment amount mismatch.");
//  }
//  RentalOrder order = new RentalOrder();
//  order.setUser(user);
//  order.setDeliveryAddress(address);
//  order.setRentalDate(rentalDate);
//  order.setReturnDate(returnDate);
//  order.setDeliveryTimeSlotLabel(deliveryTimeSlotLabel);
//  order.setTotalCost(calcTotal.setScale(2, RoundingMode.HALF_UP));
//  order.setDeliveryOption(deliveryOption);
//  order.setStripeSessionId(stripeSessionId);
//  order.setStripePaymentIntentId(stripePaymentIntentId);
//  order.setSecurityDeposit(securityDeposit);
//  if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
//      try {
//          Driver assigned = findAndAssignDriverForOrder(rentalDate, returnDate, rentalStart, rentalEnd);
//          order.setDriver(assigned);
//          order.setRentalStatus(RentalStatus.CONFIRMED);
//          log.info("Driver {} assigned to order.", assigned.getId());
//      } catch (DriverNotAvailableException e) {
//          order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//          log.warn("No driver auto-assigned: {}", e.getMessage());
//      }
//  } else {
//      order.setRentalStatus(RentalStatus.CONFIRMED);
//  }
//  rentalOrderRepo.save(order);
//  List<Map<String, Object>> emailItems = new ArrayList<>();
//  for (CartItem item : cartItems) {
//      Product product = productRepo.findById(item.getProduct().getId())
//              .orElseThrow(() -> new ProductNotFoundException("Product not found."));
//      product.setAvailableQuantity(product.getAvailableQuantity() - item.getQuantity());
//      productRepo.save(product);
//      RentalOrderItem roi = new RentalOrderItem();
//      roi.setRentalOrder(order);
//      roi.setProduct(product);
//      roi.setQuantity(item.getQuantity());
//      BigDecimal itemPrice = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(item.getQuantity()));
//      roi.setRentalPrice(itemPrice.setScale(2, RoundingMode.HALF_UP));
//      rentalOrderItemRepo.save(roi);
//      Map<String, Object> itemMap = new HashMap<>();
//      itemMap.put("productName", product.getName());
//      itemMap.put("quantity", item.getQuantity());
//      itemMap.put("rentalPrice", chargeResult.totalForPeriod.setScale(2, RoundingMode.HALF_UP));
//      itemMap.put("totalItemCost", itemPrice.setScale(2, RoundingMode.HALF_UP));
//      emailItems.add(itemMap);
//  }
//  cartItemRepo.deleteByUser(order.getUser());
//  try {
//      emailService.sendOrderConfirmationEmail(user.getEmail(), order, emailItems);
//  } catch (Exception e) {
//      log.error("Failed to send confirmation email: {}", e.getMessage());
//  }
//  Map<String, Object> result = new HashMap<>();
//  result.put("orderId", order.getId());
//  result.put("status", order.getRentalStatus().name());
//  result.put("securityDeposit", securityDeposit.setScale(2, RoundingMode.HALF_UP));
//  result.put("assignedDriverId", order.getDriver() != null ? order.getDriver().getId() : null);
//  return result;
//}
