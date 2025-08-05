package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.enums.DeliveryOption;
import com.rental.enums.PaymentMethod;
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
    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
    

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {

        log.info("Initiating rental order for user {}", req.getUserId());

        if (req.getUserId() == null) {
            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
        }

        User user = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) {
            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
        }

        Map<Long, CartItem> cartMap = cartItems.stream()
                .collect(Collectors.toMap(ci -> ci.getProduct().getId(), ci -> ci));

        if (req.getItems() == null || req.getItems().isEmpty()) {
            throw new InvalidRequestException("At least one item is required");
        }
        Set<Long> requestedIds = new HashSet<>();
        for (ItemRequest itemReq : req.getItems()) {
            CartItem ci = cartMap.get(itemReq.getProductId());
            if (ci == null) {
                throw new InvalidRequestException("Product " + itemReq.getProductId() + " not in cart");
            }
            int sumQty = itemReq.getFulfillments().stream()
                                .mapToInt(FulfillmentRequest::getQuantity)
                                .sum();
            if (sumQty != ci.getQuantity()) {
                throw new InvalidRequestException(
                        "Total fulfillment quantities (" + sumQty +
                        ") must equal cart quantity (" + ci.getQuantity() +
                        ") for product " + itemReq.getProductId());
            }
            requestedIds.add(itemReq.getProductId());
        }
        if (!requestedIds.equals(cartMap.keySet())) {
            Set<Long> missing = new HashSet<>(cartMap.keySet());
            missing.removeAll(requestedIds);
            throw new InvalidRequestException("Missing cart items in request: " + missing);
        }
        WeeklyRateConfig   rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
        DeliverySlotConfig slotCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot config not found"));

        Set<String> categories = cartItems.stream()
                .map(ci -> ci.getProduct().getCategory())
                .collect(Collectors.toSet());
        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);

        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
        BigDecimal totalStorePickupAmount  = BigDecimal.ZERO;
        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;

        BigDecimal totalRental         = BigDecimal.ZERO;
        BigDecimal totalDeposit        = BigDecimal.ZERO;
        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;

        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();

        for (ItemRequest itemReq : req.getItems()) {

            CartItem ci   = cartMap.get(itemReq.getProductId());
            Product  prod = ci.getProduct();

            BigDecimal depositPerUnit = depositConfigs.stream()
                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
                    .map(CostManagement::getSecurityDeposit)
                    .findFirst()
                    .orElse(BigDecimal.ZERO);

            for (FulfillmentRequest f : itemReq.getFulfillments()) {

                int qty = f.getQuantity();

                long weeks = (long) Math.ceil(
                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);

                WeeklyChargeResult wcr = calcWeeklyCharge(
                        weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

                BigDecimal weeklyCharge = wcr.totalForPeriod;

                BigDecimal deliveryCharge = BigDecimal.ZERO;   
                double     distanceMiles  = 0D;

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {

                    LocalTime[] slotTimes = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
                    if (slotTimes[0].isBefore(slotCfg.getDeliveryServicesStartTime()) ||
                        slotTimes[1].isAfter(slotCfg.getDeliveryServicesEndTime())) {
                        throw new InvalidSlotLabelException("Time slot outside service hours");
                    }

                    DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
                            .orElseThrow(() ->
                                    new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));

                    deliveryCharge = calculateDeliveryChargeForAddress(addr);

                    Optional<StoreLocation> nearest = storeLocationRepo.findAll().stream()
                            .min(Comparator.comparingDouble(s ->
                                    calculateDistance(s.getLatitude(), s.getLongitude(),
                                                      addr.getLatitude(), addr.getLongitude())));
                    
                    System.out.println("Nearest Store in HomeDelivery :"+nearest.get());
                    if (nearest.isPresent()) {
                        distanceMiles = calculateDistance(
                                nearest.get().getLatitude(),  nearest.get().getLongitude(),
                                addr.getLatitude(),           addr.getLongitude());
                        System.out.println("DistanceMiles for HomeDelivery :"+distanceMiles);
                    }
                }

                BigDecimal rentalPerUnit = weeklyCharge.add(depositPerUnit).add(deliveryCharge); 
                BigDecimal cappedPerUnit = rentalPerUnit.compareTo(prod.getPrice()) > 0
                        ? prod.getPrice()
                        : rentalPerUnit;                                                           

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    totalHomeDeliveryAmount = totalHomeDeliveryAmount
                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
                } else {
                    totalStorePickupAmount = totalStorePickupAmount
                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
                    totalStorePickupDeposit = totalStorePickupDeposit
                            .add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
                }

                totalRental         = totalRental.add(weeklyCharge.multiply(BigDecimal.valueOf(qty)));
                totalDeposit        = totalDeposit.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
                totalDeliveryCharge = totalDeliveryCharge.add(deliveryCharge.multiply(BigDecimal.valueOf(qty)));

                String key = prod.getId()
                        + "|" + f.getRentalDate() + "-" + f.getReturnDate()
                        + "|" + f.getDeliveryOption()
                        + "|" + (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
                                 ? f.getDeliveryAddressId() + "/" + f.getDeliveryTimeSlotLabel()
                                 : f.getStoreLocationId());

                if (!agg.containsKey(key)) {

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("productId",               prod.getId());
                    row.put("productName",             prod.getName());
                    row.put("productImages",           prod.getImages());
                    row.put("productCategory",         prod.getCategory());
                    row.put("productRentalDate",       f.getRentalDate());
                    row.put("productReturnDate",       f.getReturnDate());
                    row.put("productRentalWeeks",      weeks);
                    row.put("productPrice",            prod.getPrice());
                    row.put("productDeliveryOption",   f.getDeliveryOption());

                    row.put("productWeeklyCharge",     weeklyCharge);
                    row.put("productSecurityDeposit",  depositPerUnit);
                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        row.put("productDeliveryCharge",   deliveryCharge);
                        row.put("productDistanceMiles",
                                BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
                    }

                    row.put("productTotalWeeklyCharge",
                            weeklyCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    row.put("productTotalSecurityDeposit",
                            depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        row.put("productTotalDeliveryCharge",
                                deliveryCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    }

                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId()).get();
                        row.put("productDeliveryAddress", Map.of(
                                "street",  addr.getStreet(),
                                "city",    addr.getCity(),
                                "state",   addr.getState(),
                                "zipCode", addr.getZipCode()));
                        row.put("productDeliveryTimeSlotLabel", f.getDeliveryTimeSlotLabel());
                    } else {
                        StoreLocation sl = storeLocationRepo.findById(f.getStoreLocationId()).get();
                        row.put("storeLocation", Map.of(
                                "storeName",        sl.getName(),
                                "storeAddress",     sl.getAddress(),
                                "pickupInstructions",
                                "Collect at " + sl.getName() + ", " + sl.getAddress() + "; pay at pickup"));
                    }

                    row.put("productQuantity", qty);

                    row.put("productTotalAmount",
                            prod.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    row.put("productTotalRentalAmount",
                            rentalPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    row.put("productRentalFinalPrice",
                            cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));

                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
                        row.put("payNowForProductStorePickup",
                                depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                        row.put("dueAmountForProductStorePickup",
                                cappedPerUnit.subtract(depositPerUnit)
                                             .multiply(BigDecimal.valueOf(qty))
                                             .setScale(2, RoundingMode.HALF_UP));
                    }

                    agg.put(key, row);

                } else {
                    Map<String, Object> row = agg.get(key);

                    int prevQty = ((Number) row.get("productQuantity")).intValue();
                    row.put("productQuantity", prevQty + qty);

                    BigDecimal prevW = new BigDecimal(row.get("productTotalWeeklyCharge").toString());
                    row.put("productTotalWeeklyCharge",
                            prevW.add(weeklyCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));

                    BigDecimal prevDep = new BigDecimal(row.get("productTotalSecurityDeposit").toString());
                    row.put("productTotalSecurityDeposit",
                            prevDep.add(depositPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));

                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        BigDecimal prevDel = new BigDecimal(row.get("productTotalDeliveryCharge").toString());
                        row.put("productTotalDeliveryCharge",
                                prevDel.add(deliveryCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
                    }

                    BigDecimal prevRent = new BigDecimal(row.get("productTotalRentalAmount").toString());
                    row.put("productTotalRentalAmount",
                            prevRent.add(rentalPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));

                    BigDecimal prevFinal = new BigDecimal(row.get("productRentalFinalPrice").toString());
                    row.put("productRentalFinalPrice",
                            prevFinal.add(cappedPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
                }
            }
        }

        List<Map<String, Object>> rentalItems = new ArrayList<>(agg.values());

        BigDecimal grandTotal = rentalItems.stream()
                .map(u -> new BigDecimal(u.get("productRentalFinalPrice").toString()))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        boolean hasHomeDelivery = totalHomeDeliveryAmount.compareTo(BigDecimal.ZERO) > 0;
        boolean hasStorePickup  = totalStorePickupAmount.compareTo(BigDecimal.ZERO) > 0;

        Map<String, Object> respData = new LinkedHashMap<>();
        respData.put("rentalItems",          rentalItems);
        respData.put("totalWeeklyCharge",    totalRental.setScale(2, RoundingMode.HALF_UP));
        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));

        if (hasHomeDelivery) {
            respData.put("totalDeliveryCharge",      totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalHomeDeliveryAmount",  totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
        }
        if (hasStorePickup) {
            respData.put("totalStorePickupAmount",   totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalPayNowForStorePickup",totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalDueAmountForStorePickup",
                         totalStorePickupAmount.subtract(totalStorePickupDeposit)
                                               .setScale(2, RoundingMode.HALF_UP));
        }
        respData.put("totalAmount",          grandTotal);
        BigDecimal payNowTotal = BigDecimal.ZERO;
        if (hasHomeDelivery) payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
        if (hasStorePickup)  payNowTotal = payNowTotal.add(totalStorePickupDeposit);
        respData.put("payNowTotalAmount", payNowTotal.setScale(2, RoundingMode.HALF_UP));

        return ResponseBuilder.build(HttpStatus.OK, "Order Summary", respData);
    }

    
    @Override
    @Transactional
    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId,
            BigDecimal amountPaid,
            String stripeSessionId,
            String stripePaymentIntentId,
            LocalDate rentalDate,
            LocalDate returnDate,
            String deliveryTimeSlotLabel,
            DeliveryOption deliveryOption,
            Long deliveryAddressId,
            Long storeLocationId
    ) {
        if (userId == null) throw new UnauthorizedException("User ID required.");
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty. Cannot confirm order without items.");

        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime[] times = SlotLabelUtil.parseSlotLabel(deliveryTimeSlotLabel);
        LocalTime slotStart = times[0], slotEnd = times[1];
        if (slotStart.isBefore(cfg.getDeliveryServicesStartTime())
                || slotEnd.isAfter(cfg.getDeliveryServicesEndTime())) {
            throw new SlotOutOfServiceHoursException("Selected time slot is outside service hours.");
        }

        long days = ChronoUnit.DAYS.between(rentalDate, returnDate) + 1;
        long weeks = (long) Math.ceil(days / 7.0);
        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found."));
        WeeklyChargeResult chargeResult = calcWeeklyCharge(weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

        BigDecimal totalRent = BigDecimal.ZERO;
        for (CartItem ci : cartItems) {
            Product p = ci.getProduct();
            if (p.getAvailableQuantity() < ci.getQuantity()) {
                throw new InsufficientStockException("Insufficient stock for " + p.getName());
            }
            totalRent = totalRent.add(chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(ci.getQuantity())));
        }

        BigDecimal securityDeposit = calculateSecurityDepositForCart(cartItems);
        BigDecimal totalCost = totalRent.add(securityDeposit);

        DeliveryAddress addr = null;
        StoreLocation pickupStore = null;
        BigDecimal deliveryCharge = BigDecimal.ZERO;
        StoreLocation dispatchStore = null;

        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            addr = deliveryAddressRepo.findById(deliveryAddressId)
                    .orElseThrow(() -> new AddressNotFoundException("Delivery address not found."));
            if (!deliveryAddressService.isDeliverable(addr.getLatitude(), addr.getLongitude())) {
                throw new OutOfDeliveryRangeException("Address is outside our range.");
            }
            deliveryCharge = calculateDeliveryChargeForAddress(addr);
            if (deliveryCharge.compareTo(BigDecimal.ZERO) < 0) {
                throw new DeliveryChargeNotFoundException("Cannot determine delivery charge.");
            }
            totalCost = totalCost.add(deliveryCharge);
            final BigDecimal custLat = addr.getLatitude();
            final BigDecimal custLon = addr.getLongitude();
            dispatchStore = storeLocationRepo.findAll().stream()
                .min(Comparator.comparingDouble(s ->
                    calculateDistance(
                        s.getLatitude().doubleValue(),
                        s.getLongitude().doubleValue(),
                        custLat,
                        custLon
                    )
                ))
                .orElseThrow(() -> new StoreNotFoundException("No dispatch store found"));
        } else {
            pickupStore = storeLocationRepo.findById(storeLocationId)
                    .orElseThrow(() -> new StoreNotFoundException("Store not found"));
            BigDecimal depositDue = securityDeposit.setScale(2, RoundingMode.HALF_UP);
            if (amountPaid.compareTo(depositDue) != 0) {
                throw new PaymentAmountMismatchException(
                    "Expected deposit: " + depositDue + ", Received: " + amountPaid.setScale(2, RoundingMode.HALF_UP)
                );
            }
        }
        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            BigDecimal expected = totalCost.setScale(2, RoundingMode.HALF_UP);
            if (amountPaid.compareTo(expected) != 0) {
                throw new PaymentAmountMismatchException(
                    "Payment mismatch. Expected: " + expected + ", Received: " + amountPaid.setScale(2, RoundingMode.HALF_UP)
                );
            }
        }
        RentalOrder order = new RentalOrder();
        order.setUser(user);
        order.setRentalDate(rentalDate);
        order.setReturnDate(returnDate);
        order.setDeliveryOption(deliveryOption);
        order.setStripeSessionId(stripeSessionId);
        order.setStripePaymentIntentId(stripePaymentIntentId);
        order.setSecurityDeposit(securityDeposit);
        order.setTotalCost(
            deliveryOption == DeliveryOption.HOME_DELIVERY
                ? totalCost.setScale(2, RoundingMode.HALF_UP)
                : securityDeposit.setScale(2, RoundingMode.HALF_UP)
        );
        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            order.setDeliveryTimeSlotLabel(deliveryTimeSlotLabel);
            order.setDeliveryAddress(addr);
            order.setStoreLocation(dispatchStore);
        } else {
            order.setStoreLocation(pickupStore);
        }

        Driver assignedDriver = null;
        if (deliveryOption == DeliveryOption.HOME_DELIVERY) {
            try {
                assignedDriver = findAndAssignDriverForOrder(rentalDate, returnDate, slotStart, slotEnd);
                order.setDriver(assignedDriver);
                order.setRentalStatus(RentalStatus.CONFIRMED);
            } catch (DriverNotAvailableException e) {
                order.setRentalStatus(RentalStatus.PENDING_DISPATCH);
            }
        } else {
            order.setRentalStatus(RentalStatus.PENDING_PAYMENT);
        }

        order = rentalOrderRepo.save(order);

        List<Map<String,Object>> emailItems = new ArrayList<>();
        for (CartItem ci : cartItems) {
            Product p = ci.getProduct();
            p.setAvailableQuantity(p.getAvailableQuantity() - ci.getQuantity());
            productRepo.save(p);

            RentalOrderItem roi = new RentalOrderItem();
            roi.setRentalOrder(order);
            roi.setProduct(p);
            BigDecimal itemCost = chargeResult.totalForPeriod.multiply(BigDecimal.valueOf(ci.getQuantity()));
            roi.setRentalPrice(itemCost.setScale(2, RoundingMode.HALF_UP));
            rentalOrderItemRepo.save(roi);

            Map<String,Object> m = new HashMap<>();
            m.put("productName", p.getName());
            m.put("quantity", ci.getQuantity());
            m.put("productTotalWeeklyCostPerItem", chargeResult.totalForPeriod.setScale(2, RoundingMode.HALF_UP));
            m.put("productTotalCost", itemCost.setScale(2, RoundingMode.HALF_UP));
            emailItems.add(m);
        }

        cartItemRepo.deleteByUser(user);

        try {
            emailService.sendOrderConfirmationEmail(
                user.getEmail(),
                order,
                emailItems,
                deliveryCharge,
                securityDeposit,
                deliveryOption,
                pickupStore,
                assignedDriver
            );
            if (assignedDriver != null) {
                emailService.sendDriverAssignmentEmail(
                    assignedDriver.getEmail(),
                    order,
                    user
                );
            }
        } catch (Exception e) {
            log.error("Email send failed for order {}: {}", order.getId(), e.getMessage());
        }

        Map<String,Object> result = new HashMap<>();
        result.put("orderId", order.getId());
        result.put("orderStatus", order.getRentalStatus().name());
        result.put("securityDepositPaid", securityDeposit.setScale(2, RoundingMode.HALF_UP));
        result.put("totalAmountConfirmed", totalCost.setScale(2, RoundingMode.HALF_UP));
        result.put("deliveryOption", order.getDeliveryOption().name());
        result.put("assignedDriverId", assignedDriver != null ? assignedDriver.getId() : null);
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

        Map<String, Set<LocalTime>> pointsByDate = new LinkedHashMap<>();
        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            pointsByDate.put(d.toString(), new TreeSet<>());
        }

        for (Driver driver : drivers) {
            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
                LocalTime current = serviceStart;
                Set<LocalTime> possible = pointsByDate.get(d.toString());
                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
                    LocalTime s = current;
                    LocalTime e = s.plusMinutes(interval);
                    if (isDriverAvailableAtTime(driver, d, s, e)) {
                        possible.add(s);
                    }
                    current = e;
                }
            }
        }

        Map<String, List<Map<String, LocalTime>>> finalMap = new LinkedHashMap<>();
        for (var entry : pointsByDate.entrySet()) {
            List<Map<String, LocalTime>> list = new ArrayList<>();
            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
            if (!sorted.isEmpty()) {
                List<LocalTime[]> merged = new ArrayList<>();
                LocalTime cs = sorted.get(0);
                LocalTime ce = cs.plusMinutes(cfg.getSlotInterval());
                for (int i = 1; i < sorted.size(); i++) {
                    LocalTime ns = sorted.get(i);
                    if (ns.equals(ce)) {
                        ce = ce.plusMinutes(cfg.getSlotInterval());
                    } else {
                        merged.add(new LocalTime[]{cs, ce});
                        cs = ns;
                        ce = ns.plusMinutes(cfg.getSlotInterval());
                    }
                }
                merged.add(new LocalTime[]{cs, ce});

                for (LocalTime[] m : merged) {
                    LocalTime start = m[0];
                    while (start.isBefore(m[1])) {
                        LocalTime end = start.plusMinutes(cfg.getSlotInterval());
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

        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            List<Map<String, LocalTime>> slots = new ArrayList<>();
            LocalTime cur = serviceStart;
            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
                LocalTime s = cur;
                LocalTime e = s.plusMinutes(interval);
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

        for (LocalDate d = order.getRentalDate(); !d.isAfter(order.getReturnDate()); d = d.plusDays(1)) {
            if (!isDriverAvailableAtTime(driver, d, start, end)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Driver not available for the entire period.", null);
            }
        }

        order.setDriver(driver);
        if (order.getRentalStatus() == RentalStatus.PENDING_DISPATCH) {
            order.setRentalStatus(RentalStatus.CONFIRMED);
        }
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,
            "Driver " + driver.getFirstName() + " assigned to order " + orderId + ".", null);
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
    public ResponseEntity<SuccessResponse> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, Long driverId,
            LocalDate rentalDate, LocalDate returnDate
    ) {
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

//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> returnRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrder(orderId);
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

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> returnRentalOrder(Long orderId) {

        RentalOrder order = rentalOrder(orderId);

        if (order.getRentalStatus() != RentalStatus.IN_RENTAL &&
            order.getRentalStatus() != RentalStatus.OVERDUE) {
            return ResponseBuilder.build(
                HttpStatus.BAD_REQUEST,
                "Only orders that are currently in-rental or overdue can be returned.",
                null);
        }
        order.setActualReturnDate(LocalDate.now(ZONE_ID));
        BigDecimal lateFee = calculateLateFee(order);
        order.setLateFee(lateFee.setScale(2, RoundingMode.HALF_UP));

        order.setRentalStatus(RentalStatus.RETURNED);
        rentalOrderRepo.save(order);

        rentalOrderItemRepo.findByRentalOrder(order).forEach(item -> {
            Product prod = item.getProduct();
            prod.setAvailableQuantity(prod.getAvailableQuantity() + item.getQuantity());
            productRepo.save(prod);
        });

        closeRentalOrder(orderId); 

        Map<String, Object> payload = new HashMap<>();
        payload.put("lateFee",      lateFee.setScale(2, RoundingMode.HALF_UP));
        payload.put("finalStatus",  RentalStatus.CLOSED.name());

        return ResponseBuilder.build(
                HttpStatus.OK,
                "Order returned and closed successfully.",
                payload);
    }
    
    @Override
    public ResponseEntity<SuccessResponse> updateRentalDetails(
            Long orderId, String damageReport, BigDecimal lateFee, String feedback
    ) {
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
            for (Driver driver : drivers) {
                LocalTime cur = start;
                while (!cur.plusMinutes(interval).isAfter(end)) {
                    LocalTime s = cur;
                    LocalTime e = s.plusMinutes(interval);
                    if (isDriverAvailableAtTime(driver, date, s, e)) {
                        Map<String, Object> map = new HashMap<>();
                        map.put("date", date.toString());
                        map.put("driverId", driver.getId());
                        map.put("startTime", s);
                        map.put("endTime", e);
                        timings.add(map);
                    }
                    cur = e;
                }
            }
        }

        timings.sort(Comparator
            .comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
            .thenComparing(m -> (LocalTime) m.get("startTime"))
            .thenComparing(m -> (Long) m.get("driverId"))
        );

        return timings;
    }

    @Override
    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
        DeliverySlotConfig cfg      = getDeliverySlotConfig();
        int               interval = cfg.getSlotInterval();
        LocalTime         slotStart = cfg.getDeliveryServicesStartTime();
        LocalTime         slotEnd   = cfg.getDeliveryServicesEndTime();

        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
        List<Driver> drivers = driverRepo.findAll();
        drivers.forEach(d -> {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        });

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            final LocalDate loopDate = date;  // effectively final for lambda capture
            List<Map<String, LocalTime>> slotList = new ArrayList<>();
            LocalTime cur = slotStart;
            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
                LocalTime s = cur;
                LocalTime e = s.plusMinutes(interval);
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
            return ResponseBuilder.build(HttpStatus.OK,
                                        "No slots available in selected range.",
                                        Collections.emptyMap());
        }
        return ResponseBuilder.build(HttpStatus.OK,
                                    "Available delivery slots fetched successfully",
                                     result);
    }

    @Override
    @Transactional
    public Map<String,Object> recordStorePayment(Long orderId,
                                                 BigDecimal amountPaid,
                                                 PaymentMethod method) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        if (order.getDeliveryOption() != DeliveryOption.STORE_PICKUP) {
            throw new InvalidRequestException("Only STORE_PICKUP orders accepted");
        }
        if (order.getRentalStatus() != RentalStatus.PENDING_PAYMENT) {
            throw new InvalidRequestException("Order not awaiting payment");
        }
        BigDecimal expected = order.getSecurityDeposit().setScale(2, RoundingMode.HALF_UP);
        if (amountPaid.compareTo(expected) != 0) {
            throw new PaymentAmountMismatchException(
                "Expected deposit: " + expected + ", received: " + amountPaid
            );
        }

        order.setPaymentMethod(method);
        order.setRentalStatus(RentalStatus.CONFIRMED);
        rentalOrderRepo.save(order);

        return Map.of(
            "orderId", order.getId(),
            "newStatus", order.getRentalStatus().name(),
            "paymentMethod", method.name()
        );
    }

    @Override
    public Map<String, Object> generateReport(LocalDate startDate,
                                              LocalDate endDate,
                                              String status) {
        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            preds.add(cb.between(root.get("rentalDate"), startDate, endDate));
            if (status != null && !status.isBlank()) {
                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        List<RentalOrder> orders = rentalOrderRepo.findAll(spec);
        long totalOrders = orders.size();
        BigDecimal totalRevenue = orders.stream()
            .map(RentalOrder::getTotalCost)
            .reduce(BigDecimal.ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);

        Map<String, Long> byStatus = orders.stream()
            .collect(Collectors.groupingBy(o -> o.getRentalStatus().name(), Collectors.counting()));

        return Map.of(
            "totalOrders", totalOrders,
            "totalRevenue", totalRevenue,
            "ordersByStatus", byStatus,
            "orders", orders.stream()
                            .map(this::mapEntityToDto)
                            .collect(Collectors.toList())
        );
    }

    @Override
    @Transactional
    public RentalOrderDTO extendRentalOrder(Long orderId, LocalDate newReturnDate) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        if (!newReturnDate.isAfter(order.getReturnDate())) {
            throw new InvalidDateRangeException("New return date must be after current return date");
        }
        long extraDays   = ChronoUnit.DAYS.between(order.getReturnDate(), newReturnDate);
        long extraWeeks  = (long) Math.ceil(extraDays / 7.0);

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
            .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));

        BigDecimal base  = rateCfg.getBaseWeekAmount();    
        BigDecimal step  = rateCfg.getRecursiveAmount();    

        long originalDays  = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
        long originalWeeks = (long) Math.ceil(originalDays / 7.0);
        BigDecimal extraCharge = BigDecimal.ZERO;
        for (long w = originalWeeks + 1; w <= originalWeeks + extraWeeks; w++) {
            BigDecimal weekCharge = base.add(step.multiply(BigDecimal.valueOf(w - 1)));
            extraCharge = extraCharge.add(weekCharge);
        }
        BigDecimal cap = order.getRentalOrderItems().stream()
                .map(i -> i.getProduct()
                           .getPrice()
                           .multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (extraCharge.compareTo(cap) > 0) {
            extraCharge = cap;
        }
        order.setReturnDate(newReturnDate);
        order.setTotalCost(order.getTotalCost().add(extraCharge));
        order.setRentalStatus(RentalStatus.EXTENDED);
        rentalOrderRepo.save(order);

        return mapEntityToDto(order);
    }
//    @Override
//    @Transactional
//    public RentalOrderDTO extendRentalOrder(Long orderId, LocalDate newReturnDate) {
//    	 RentalOrder order = rentalOrderRepo.findById(orderId)
//               .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
//
//        if (!newReturnDate.isAfter(order.getReturnDate())) {
//            throw new InvalidDateRangeException("New return date must be after current return date");
//        }
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream()
//                .findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
//
//        BigDecimal base = rateCfg.getBaseWeekAmount();    
//        BigDecimal step = rateCfg.getRecursiveAmount();    
//
//        long origDays   = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
//        long origWeeks  = (long) Math.ceil(origDays / 7.0);
//
//        long totalDays  = ChronoUnit.DAYS.between(order.getRentalDate(), newReturnDate) + 1;
//        long totalWeeks = (long) Math.ceil(totalDays / 7.0);
//
//        long extraWeeks = totalWeeks - origWeeks;          
//
//        if (extraWeeks == 0) {                              
//            return mapEntityToDto(order);
//        }
//        BigDecimal extraCharge = BigDecimal.ZERO;
//        for (long w = origWeeks + 1; w <= totalWeeks; w++) {
//            BigDecimal weekCharge = base.add(step.multiply(BigDecimal.valueOf(w - 1)));
//            extraCharge = extraCharge.add(weekCharge);
//        }
//
//       
//        BigDecimal cap = order.getRentalOrderItems().stream()
//                .map(i -> i.getProduct().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
//                .reduce(BigDecimal.ZERO, BigDecimal::add);
//
//        if (extraCharge.compareTo(cap) > 0) {
//            extraCharge = cap;
//        }
//
//        
//        order.setReturnDate(newReturnDate);
//        order.setTotalCost(order.getTotalCost().add(extraCharge));
//        order.setRentalStatus(RentalStatus.EXTENDED);
//        rentalOrderRepo.save(order);
//
//        return mapEntityToDto(order);
//    }


    @Override
    @Transactional
    public void closeRentalOrder(Long orderId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        if (order.getRentalStatus() != RentalStatus.RETURNED) {
            throw new InvalidRequestException("Only RETURNED orders can be closed");
        }
        order.setRentalStatus(RentalStatus.CLOSED);
        rentalOrderRepo.save(order);
    }
    
    /* ----------  DISPATCH  ---------- */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> dispatchOrder(Long orderId) {
    	 RentalOrder order = rentalOrderRepo.findById(orderId)
    	            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        if (order.getRentalStatus() != RentalStatus.PENDING_DISPATCH) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Order is not waiting for dispatch.", null);
        }

        if (order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY &&
            order.getDriver() == null) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Driver must be assigned before dispatch.", null);
        }

        order.setRentalStatus(order.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
                ? RentalStatus.OUT_FOR_DELIVERY
                : RentalStatus.READY_FOR_PICKUP);

        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,"Order dispatched.", null);
    }

    /* ----------  DELIVERED  ---------- */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> markDelivered(Long orderId) {
    	RentalOrder order = rentalOrderRepo.findById(orderId)
	            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
        if (order.getRentalStatus() != RentalStatus.OUT_FOR_DELIVERY) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Order is not out for delivery.", null);
        }

        order.setRentalStatus(RentalStatus.DELIVERED);
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,"Delivery confirmed.", null);
    }

    /* ----------  PICKED-UP  ---------- */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> markPickedUp(Long orderId) {
    	RentalOrder order = rentalOrderRepo.findById(orderId)
	            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        if (order.getRentalStatus() != RentalStatus.READY_FOR_PICKUP) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Order is not ready for pickup.", null);
        }

        order.setRentalStatus(RentalStatus.PICKED_UP);
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,"Pickup confirmed.", null);
    }

    /* ----------  START RENTAL  ---------- */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> startRental(Long orderId) {
    	RentalOrder order = rentalOrderRepo.findById(orderId)
	            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
        if (!(order.getRentalStatus() == RentalStatus.DELIVERED ||
              order.getRentalStatus() == RentalStatus.PICKED_UP)) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Cannot start rental from current status.", null);
        }

        order.setRentalStatus(RentalStatus.IN_RENTAL);
        if (order.getRentalDate() == null) {          
            order.setRentalDate(LocalDate.now(ZONE_ID));
        }
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,"Rental started.", null);
    }

    /* ----------  OVERDUE  ---------- */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> markOverdue(Long orderId) {
    	RentalOrder order = rentalOrderRepo.findById(orderId)
	            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        if (order.getRentalStatus() != RentalStatus.IN_RENTAL) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Only active rentals can be marked overdue.", null);
        }
        if (!LocalDate.now(ZONE_ID).isAfter(order.getReturnDate())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Return date not yet passed.", null);
        }

        order.setRentalStatus(RentalStatus.OVERDUE);
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,"Order flagged as overdue.", null);
    }

    /* ----------  CANCEL  ---------- */
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> cancelOrder(Long orderId) {
    	RentalOrder order = rentalOrderRepo.findById(orderId)
	            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        Set<RentalStatus> cancellable =
                EnumSet.of(RentalStatus.PENDING_PAYMENT,
                           RentalStatus.PAYMENT_FAILED,
                           RentalStatus.PENDING_DISPATCH);

        if (!cancellable.contains(order.getRentalStatus())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Order cannot be cancelled at its current stage.", null);
        }

        rentalOrderItemRepo.findByRentalOrder(order).forEach(item -> {
            Product p = item.getProduct();
            p.setAvailableQuantity(p.getAvailableQuantity() + item.getQuantity());
            productRepo.save(p);
        });


        order.setRentalStatus(RentalStatus.CANCELLED);
        rentalOrderRepo.save(order);
        return ResponseBuilder.build(HttpStatus.OK,"Order cancelled.", null);
    }
    private static class WeeklyChargeResult {
        BigDecimal totalForPeriod;
    }

    private WeeklyChargeResult calcWeeklyCharge(long weeks, BigDecimal base, BigDecimal step) {
        if (weeks <= 0) {
            WeeklyChargeResult r = new WeeklyChargeResult();
            r.totalForPeriod = BigDecimal.ZERO;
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
        for (Driver d : drivers) {
            boolean available = true;
            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
                if (!isDriverAvailableAtTime(d, day, start, end)) {
                    available = false;
                    break;
                }
            }
            if (available) {
                return d;
            }
        }
        throw new DriverNotAvailableException("No drivers available for full period.");
    }

    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
        boolean hasGeneral = driver.getDriverAvailabilities().stream()
            .anyMatch(av -> !date.isBefore(av.getAvailableFrom())
                         && !date.isAfter(av.getAvailableTo())
                         && !from.isBefore(av.getStartTime())
                         && !to.isAfter(av.getEndTime()));
        if (!hasGeneral) return false;

        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
            .anyMatch(un -> !date.isBefore(un.getUnavailableFrom())
                         && !date.isAfter(un.getUnavailableTo())
                         && (un.getUnavailableFromTime() == null
                             || un.getUnavailableToTime() == null
                             || !(to.isBefore(un.getUnavailableFromTime())
                                  || from.isAfter(un.getUnavailableToTime()))
                            )
            );
        return !hasUnavailOverlap;
    }

    private BigDecimal calculateLateFee(RentalOrder order) {
        if (order.getActualReturnDate() == null
                || order.getActualReturnDate().isBefore(order.getReturnDate())) {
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

        return weeklyCost
            .multiply(BigDecimal.valueOf(weeksLate))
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
                .findFirst()
                .orElse(BigDecimal.ZERO);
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
        
        System.out.println("NearestStore in calculateDeliveryChargeForAddress :"+nearestStore);
        if (nearestStore.isEmpty()) {
            return BigDecimal.valueOf(-1);
        }

        double distance = calculateDistance(
            nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
            deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
        );
        
        System.out.println("Distance in calculateDeliveryChargeForAddress :"+distance);
        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
            .filter(rate -> distance <= rate.getMaxMiles())
            .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
        
        System.out.println("GetMaxMiles in calculateDeliveryChargeForAddress:"+applicableRate);
        System.out.println("MaxCharge in calculateDeliveryChargeForAddress:"+applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1)));
        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
       
    }

    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
    	
    	System.out.print("lat1 :"+lat1+" long1 :"+lon1+" lat2: "+lat2+" long2 :"+lon2);
    	
        double rLat1 = Math.toRadians(lat1);
        double rLon1 = Math.toRadians(lon1);
        double rLat2 = Math.toRadians(lat2.doubleValue());
        double rLon2 = Math.toRadians(lon2.doubleValue());
        double dLat = rLat2 - rLat1;
        double dLon = rLon2 - rLon1;
        double a = Math.pow(Math.sin(dLat / 2), 2)
                 + Math.cos(rLat1) * Math.cos(rLat2)
                 * Math.pow(Math.sin(dLon / 2), 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        System.out.println("Distance In Radius :"+c);
        System.out.println("Distance In Miles :"+EARTH_RADIUS_MILES * c);
        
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