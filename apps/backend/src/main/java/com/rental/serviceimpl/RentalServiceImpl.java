package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.enums.DeliveryOption;
import com.rental.enums.PaymentMethod;
import com.rental.enums.RentalStatus;
import com.rental.globalexception.*;
import com.rental.repository.*;
import com.rental.service.BarcodeService;
import com.rental.service.EmailService;
import com.rental.service.RentalService;
import com.rental.util.SlotLabelUtil;
import com.stripe.Stripe;
import com.stripe.model.Refund;
import com.stripe.param.RefundCreateParams;
import jakarta.persistence.criteria.*;
import jakarta.validation.Valid;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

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
    @Autowired private DriverRepository driverRepo;
    @Autowired private StoreLocationRepository storeLocationRepo;
    @Autowired private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
    @Autowired private EmailService emailService;
    @Autowired private CostManagementRepository costManagementRepo;
    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;

    // S3 proof uploads + barcode image uploads
    @Autowired private S3Service s3Service;

    // NEW: render PNG barcodes then upload to S3 for email links
    @Autowired private BarcodeService barcodeService;

    private static final BigDecimal LATE_FEE_PERCENTAGE = BigDecimal.valueOf(0.10);
    private static final double EARTH_RADIUS_MILES = 3958.8;
    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
    private static final ZoneId TZ = ZoneId.of("America/New_York");

    private static final BigDecimal CANCELLATION_PENALTY_PERCENT = new BigDecimal("0.15");

    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    // ===== Barcode helpers =====
    private static final int BARCODE_LEN = 14;
    private final java.security.SecureRandom rng = new java.security.SecureRandom();

    private String genBarcodeUnique() {
        final char[] alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
        while (true) {
            StringBuilder sb = new StringBuilder(BARCODE_LEN);
            for (int i = 0; i < BARCODE_LEN; i++) 
            sb.append(alphabet[rng.nextInt(alphabet.length)]);
            String code = sb.toString();
            boolean exists =
                    rentalOrderItemRepo.findByDispatchBarcode(code).isPresent()
                    || rentalOrderItemRepo.findByPickupBarcode(code).isPresent()
                    || rentalOrderItemRepo.findByReturnBarcode(code).isPresent();
            if (!exists) return code;
        }
    }

    private Instant endOf(LocalDate d) {
        return d.atTime(23, 59, 59).atZone(TZ).toInstant();
    }

    private Optional<RentalOrderItem> findByAnyBarcode(String raw) {
        if (raw == null) return Optional.empty();
        String code = raw.trim();
        if (code.isEmpty()) return Optional.empty();
        Optional<RentalOrderItem> it = rentalOrderItemRepo.findByDispatchBarcode(code);
        if (it.isPresent()) return it;
        it = rentalOrderItemRepo.findByPickupBarcode(code);
        if (it.isPresent()) return it;
        return rentalOrderItemRepo.findByReturnBarcode(code);
    }

    private Map<String, Object> renderItemPayload(RentalOrderItem it) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("itemId", it.getId());
        m.put("orderId", it.getRentalOrder() != null ? it.getRentalOrder().getId() : null);
        m.put("status", it.getItemStatus());
        m.put("productId", it.getProduct() != null ? it.getProduct().getId() : null);
        m.put("productName", it.getProduct() != null ? it.getProduct().getName() : null);
        m.put("quantity", it.getQuantity());
        m.put("rentalDate", it.getRentalDate());
        m.put("returnDate", it.getReturnDate());
        m.put("deliveryOption", it.getDeliveryOption());
        m.put("timeSlot", it.getDeliveryTimeSlotLabel());
        if (it.getDeliveryAddress() != null) {
            m.put("address", Map.of(
                    "street", it.getDeliveryAddress().getStreet(),
                    "city", it.getDeliveryAddress().getCity(),
                    "state", it.getDeliveryAddress().getState(),
                    "zip", it.getDeliveryAddress().getZipCode()
            ));
        }
        if (it.getStoreLocation() != null) {
            m.put("store", Map.of(
                    "name", it.getStoreLocation().getName(),
                    "address", it.getStoreLocation().getAddress()
            ));
        }
        m.put("driverId", it.getDriver() != null ? it.getDriver().getId() : null);
        m.put("dispatchBarcode", it.getDispatchBarcode());
        m.put("pickupBarcode", it.getPickupBarcode());
        m.put("returnBarcode", it.getReturnBarcode());
        m.put("proofPhotoUrl", it.getDeliveryProofPhotoUrl());
        m.put("proofSignatureUrl", it.getDeliveryProofSignatureUrl());
        return m;
    }

    /* =========================================================
       ==                     EXISTING CODE                    ==
       ========================================================= */

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {

        boolean consent = Boolean.TRUE.equals(req.getCardOnFileConsent());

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
                        "Total fulfillment quantities must equal cart quantity for product " + itemReq.getProductId());
            }
            requestedIds.add(itemReq.getProductId());
        }
        if (!requestedIds.equals(cartMap.keySet())) {
            Set<Long> missing = new HashSet<>(cartMap.keySet());
            missing.removeAll(requestedIds);
            throw new InvalidRequestException("Missing cart items in request: " + missing);
        }

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
        DeliverySlotConfig slotCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot config not found"));

        Set<String> categories = cartItems.stream()
                .map(ci -> ci.getProduct().getCategory())
                .collect(Collectors.toSet());
        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);

        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
        BigDecimal totalStorePickupAmount = BigDecimal.ZERO;
        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;

        BigDecimal totalRental = BigDecimal.ZERO;
        BigDecimal totalDeposit = BigDecimal.ZERO;
        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;

        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();

        for (ItemRequest itemReq : req.getItems()) {

            CartItem ci = cartMap.get(itemReq.getProductId());
            Product prod = ci.getProduct();

            BigDecimal depositPerUnit = depositConfigs.stream()
                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
                    .map(CostManagement::getSecurityDeposit)
                    .findFirst()
                    .orElse(BigDecimal.ZERO);

            for (FulfillmentRequest f : itemReq.getFulfillments()) {

                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate())) {
                    throw new InvalidDateRangeException("Rental date must be on/before return date");
                }
                if (f.getQuantity() <= 0) {
                    throw new InvalidRequestException("Quantity must be greater than zero");
                }
                int qty = f.getQuantity();

                long weeks = (long) Math.ceil(
                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);

                WeeklyChargeResult wcr = calcWeeklyCharge(
                        weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

                BigDecimal weeklyCharge = wcr.totalForPeriod;

                BigDecimal deliveryCharge = BigDecimal.ZERO;
                double distanceMiles = 0D;

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    validateSlot(slotCfg, f.getDeliveryTimeSlotLabel());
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

                    if (nearest.isPresent()) {
                        distanceMiles = calculateDistance(
                                nearest.get().getLatitude(), nearest.get().getLongitude(),
                                addr.getLatitude(), addr.getLongitude());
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

                totalRental = totalRental.add(weeklyCharge.multiply(BigDecimal.valueOf(qty)));
                totalDeposit = totalDeposit.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
                totalDeliveryCharge = totalDeliveryCharge.add(deliveryCharge.multiply(BigDecimal.valueOf(qty)));

                String key = prod.getId()
                        + "|" + f.getRentalDate() + "-" + f.getReturnDate()
                        + "|" + f.getDeliveryOption()
                        + "|" + (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
                        ? f.getDeliveryAddressId() + "/" + f.getDeliveryTimeSlotLabel()
                        : f.getStoreLocationId());

                if (!agg.containsKey(key)) {

                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("productId", prod.getId());
                    row.put("productName", prod.getName());
                    row.put("productImages", prod.getImages());
                    row.put("productCategory", prod.getCategory());
                    row.put("productRentalDate", f.getRentalDate());
                    row.put("productReturnDate", f.getReturnDate());
                    row.put("productRentalWeeks", weeks);
                    row.put("productPrice", prod.getPrice());
                    row.put("productDeliveryOption", f.getDeliveryOption());

                    row.put("productWeeklyCharge", weeklyCharge);
                    row.put("productSecurityDeposit", depositPerUnit);
                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        row.put("productDeliveryCharge", deliveryCharge);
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

                        DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
                                .orElseThrow(() -> new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
                        row.put("productDeliveryAddress", Map.of(
                                "street", addr.getStreet(),
                                "city", addr.getCity(),
                                "state", addr.getState(),
                                "zipCode", addr.getZipCode()));

                        row.put("productDeliveryTimeSlotLabel", f.getDeliveryTimeSlotLabel());
                    } else {
                        StoreLocation sl = storeLocationRepo.findById(f.getStoreLocationId())
                                .orElseThrow(() -> new StoreNotFoundException("Store not found: " + f.getStoreLocationId()));
                        row.put("storeLocation", Map.of(
                                "storeName", sl.getName(),
                                "storeAddress", sl.getAddress(),
                                "pickupInstructions", "Collect at " + sl.getName() + ", " + sl.getAddress() + "; pay at pickup"));

                    }

                    row.put("productQuantity", qty);

                    row.put("productTotalAmount",
                            prod.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    row.put("productTotalRentalAmount",
                            rentalPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                    row.put("productRentalFinalPrice",
                            cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));


                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
                        if (consent) {
                            row.put("payNowForProductStorePickup",
                                    depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                            row.put("dueAmountForProductStorePickup",
                                    cappedPerUnit.subtract(depositPerUnit)
                                            .multiply(BigDecimal.valueOf(qty))
                                            .setScale(2, RoundingMode.HALF_UP));
                        } else {
                            row.put("payNowForProductStorePickup",
                                    cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
                            row.put("dueAmountForProductStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                        }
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
        boolean hasStorePickup = totalStorePickupAmount.compareTo(BigDecimal.ZERO) > 0;

        Map<String, Object> respData = new LinkedHashMap<>();
        respData.put("rentalItems", rentalItems);
        respData.put("totalWeeklyCharge", totalRental.setScale(2, RoundingMode.HALF_UP));
        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));

        if (hasHomeDelivery) {
            respData.put("totalDeliveryCharge", totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalHomeDeliveryAmount", totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
        }
        if (hasStorePickup) {
            respData.put("totalStorePickupAmount", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalPayNowForStorePickup", totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalDueAmountForStorePickup",
                    totalStorePickupAmount.subtract(totalStorePickupDeposit)
                            .setScale(2, RoundingMode.HALF_UP));
        }
        respData.put("totalAmount", grandTotal);

        BigDecimal payNowTotal = BigDecimal.ZERO;
        if (hasHomeDelivery) {
            payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
        }
        if (hasStorePickup) {
            payNowTotal = payNowTotal.add(consent ? totalStorePickupDeposit : totalStorePickupAmount);
            if (consent) {
                respData.put("totalDueAmountForStorePickup",
                        totalStorePickupAmount.subtract(totalStorePickupDeposit).setScale(2, RoundingMode.HALF_UP));
            } else {
                respData.put("totalDueAmountForStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }

        respData.put("cardOnFileConsent", consent);
        respData.put("payNowTotalAmount", payNowTotal.setScale(2, RoundingMode.HALF_UP));

        return ResponseBuilder.build(HttpStatus.OK, "Order Summary", respData);
    }

    @Override
    @Transactional
    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
            Long userId,
            BigDecimal amountPaid,
            String sessionId,
            String paymentIntentId,
            String paymentMethodId,
            String stripeCustomerId,
            Boolean cardOnFileConsent,
            List<ItemRequest> items) {

        boolean consent = Boolean.TRUE.equals(cardOnFileConsent);

        if (rentalOrderRepo.existsByStripeSessionId(sessionId)) {
            throw new InvalidRequestException("Order already exists for this Stripe session.");
        }

        Objects.requireNonNull(amountPaid, "amountPaid must not be null");

        if (items == null || items.isEmpty()) {
            throw new InvalidRequestException("Fulfilment list empty");
        }

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User " + userId + " not found"));

        WeeklyRateConfig rateConfig = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config missing"));
        DeliverySlotConfig slotConfig = getDeliverySlotConfig();

        RentalOrder orderHeader = new RentalOrder();
        orderHeader.setUser(user);
        orderHeader.setStripeSessionId(sessionId);
        orderHeader.setStripePaymentIntentId(paymentIntentId);
        orderHeader.setStripeCustomerId(stripeCustomerId);
        orderHeader.setCardOnFileConsent(consent);
        orderHeader.setStripePaymentMethodId(consent ? paymentMethodId : null);

        orderHeader.setRentalStatus(RentalStatus.PENDING_DISPATCH);
        orderHeader.setCreatedAt(Instant.now());
        
        
        
        rentalOrderRepo.save(orderHeader);

        BigDecimal totalWeeklyRentalCharge = BigDecimal.ZERO;
        BigDecimal totalSecurityDepositForOrder = BigDecimal.ZERO;
        BigDecimal totalDeliveryChargeForOrder = BigDecimal.ZERO;

        BigDecimal totalPayNowForHomeDelivery = BigDecimal.ZERO;
        BigDecimal totalFinalPriceForStorePickup = BigDecimal.ZERO;
        BigDecimal totalDepositForStorePickup = BigDecimal.ZERO;

        Map<Long, Product> productByIdCache = new HashMap<>();
        List<Map<String, Object>> emailSummaryLines = new ArrayList<>();

        StoreLocation firstStorePickupLocation = null;
        Driver firstAssignedDriver = null;

        for (ItemRequest itemReq : items) {

            Product product = productByIdCache.computeIfAbsent(
                    itemReq.getProductId(),
                    pid -> productRepo.findById(pid)
                            .orElseThrow(() -> new InvalidRequestException("Product " + pid + " missing"))
            );

            for (FulfillmentRequest f : itemReq.getFulfillments()) {

                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate())) {
                    throw new InvalidDateRangeException("Rental date must be on/before return date");
                }
                if (f.getQuantity() <= 0) {
                    throw new InvalidRequestException("Quantity must be greater than zero");
                }

                long rentalWeeksForThisFulfillment = (long) Math.ceil(
                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);

                BigDecimal weeklyChargeForThisPeriod =
                        calcWeeklyCharge(
                                rentalWeeksForThisFulfillment,
                                rateConfig.getBaseWeekAmount(),
                                rateConfig.getRecursiveAmount()
                        ).totalForPeriod;

                BigDecimal depositPerUnitForCategory = findDeposit(product.getCategory());
                BigDecimal deliveryChargePerUnit = BigDecimal.ZERO;

                Driver chosenDriver = null;

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    validateSlot(slotConfig, f.getDeliveryTimeSlotLabel());

                    DeliveryAddress address = deliveryAddressRepo.findById(f.getDeliveryAddressId())
                            .orElseThrow(() -> new AddressNotFoundException("Address " + f.getDeliveryAddressId()));

                    deliveryChargePerUnit = calculateDeliveryChargeForAddress(address);

                    LocalTime[] timeWindow = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
                    try {
                        chosenDriver = findAndAssignDriverForOrder(
                                f.getRentalDate(), f.getReturnDate(), timeWindow[0], timeWindow[1]);
                        if (firstAssignedDriver == null) firstAssignedDriver = chosenDriver;
                    } catch (DriverNotAvailableException ignore) {
                        log.error("Driver Not Available : {}", ignore.getMessage());
                    }

                } else {
                    if (firstStorePickupLocation == null) {
                        firstStorePickupLocation = storeLocationRepo.findById(f.getStoreLocationId())
                                .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()));
                    }
                }

                BigDecimal finalUnitPriceCappedAtProductPrice = weeklyChargeForThisPeriod
                        .add(depositPerUnitForCategory)
                        .add(deliveryChargePerUnit)
                        .min(product.getPrice());

                int quantity = f.getQuantity();
                BigDecimal lineFinalPrice = finalUnitPriceCappedAtProductPrice.multiply(BigDecimal.valueOf(quantity));
                BigDecimal lineSecurityDeposit = depositPerUnitForCategory.multiply(BigDecimal.valueOf(quantity));
                BigDecimal lineDeliveryCharge = deliveryChargePerUnit.multiply(BigDecimal.valueOf(quantity));

                RentalOrderItem orderItem = new RentalOrderItem();
                orderItem.setRentalOrder(orderHeader);
                orderItem.setProduct(product);
                orderItem.setQuantity(quantity);
                orderItem.setRentalPrice(lineFinalPrice);
                orderItem.setSecurityDeposit(lineSecurityDeposit);
                orderItem.setRentalDate(f.getRentalDate());
                orderItem.setReturnDate(f.getReturnDate());
                orderItem.setDeliveryOption(f.getDeliveryOption());
                orderItem.setDeliveryTimeSlotLabel(f.getDeliveryTimeSlotLabel());
                orderItem.setDriver(chosenDriver);

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    orderItem.setDeliveryAddress(deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId()));
                    orderItem.setItemStatus(RentalStatus.PENDING_DISPATCH);

                    // Dispatch barcode now (if product has SKU use it)
                    String dispatch = (product.getSku() != null && !product.getSku().isBlank())
                            ? product.getSku()
                            : genBarcodeUnique();
                    orderItem.setDispatchBarcode(dispatch);

                } else {
                    StoreLocation store = storeLocationRepo.findById(f.getStoreLocationId())
                            .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()));
                    orderItem.setStoreLocation(store);
                    orderItem.setItemStatus(RentalStatus.PENDING_STORE_PICKUP);

                    String pickup = genBarcodeUnique();
                    orderItem.setPickupBarcode(pickup);
                    orderItem.setPickupBarcodeExpiresAt(endOf(f.getReturnDate()));
                    orderItem.setReturnBarcode(pickup);
                    orderItem.setReturnBarcodeExpiresAt(endOf(f.getReturnDate()));
                }

                int qty = f.getQuantity();
                if (product.getAvailableQuantity() < qty) {
                    throw new InvalidRequestException("Insufficient stock for product " + product.getId());
                }

                rentalOrderItemRepo.save(orderItem);

                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
                productRepo.save(product);

                totalWeeklyRentalCharge = totalWeeklyRentalCharge.add(weeklyChargeForThisPeriod.multiply(BigDecimal.valueOf(quantity)));
                totalSecurityDepositForOrder = totalSecurityDepositForOrder.add(lineSecurityDeposit);
                totalDeliveryChargeForOrder = totalDeliveryChargeForOrder.add(lineDeliveryCharge);

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    totalPayNowForHomeDelivery = totalPayNowForHomeDelivery.add(lineFinalPrice);
                } else {
                    totalFinalPriceForStorePickup = totalFinalPriceForStorePickup.add(lineFinalPrice);
                    totalDepositForStorePickup = totalDepositForStorePickup.add(lineSecurityDeposit);
                }

                String deliveryAddressLine = null;
                String storeLocationLine = null;
                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    DeliveryAddress da = deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId());
                    deliveryAddressLine = String.format("%s, %s, %s %s",
                            da.getStreet(), da.getCity(), da.getState(), da.getZipCode());
                } else {
                    StoreLocation s = storeLocationRepo.getReferenceById(f.getStoreLocationId());
                    storeLocationLine = String.format("%s, %s", s.getName(), s.getAddress());
                }
                Map<String, Object> line = new LinkedHashMap<>();
                line.put("productId", product.getId());
                line.put("productName", product.getName());
                line.put("quantity", quantity);
                line.put("rentalDate", f.getRentalDate().toString());
                line.put("returnDate", f.getReturnDate().toString());
                line.put("deliveryOption", f.getDeliveryOption().name());
                line.put("timeSlotLabel", f.getDeliveryTimeSlotLabel() == null ? "" : f.getDeliveryTimeSlotLabel());
                line.put("deliveryAddressLine", deliveryAddressLine == null ? "" : deliveryAddressLine);
                line.put("storeLocationLine", storeLocationLine == null ? "" : storeLocationLine);
                line.put("weeklyPerUnit", weeklyChargeForThisPeriod.setScale(2, RoundingMode.HALF_UP));
                line.put("depositPerUnit", depositPerUnitForCategory.setScale(2, RoundingMode.HALF_UP));
                line.put("deliveryPerUnit", deliveryChargePerUnit.setScale(2, RoundingMode.HALF_UP));
                line.put("lineFinalPrice", lineFinalPrice.setScale(2, RoundingMode.HALF_UP));

                emailSummaryLines.add(line);
            }
        }

        BigDecimal amountPaidNow = totalPayNowForHomeDelivery
                .add(consent ? totalDepositForStorePickup : totalFinalPriceForStorePickup)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal fullOrderValue = totalPayNowForHomeDelivery
                .add(totalFinalPriceForStorePickup)
                .setScale(2, RoundingMode.HALF_UP);

        if (amountPaid.setScale(2, RoundingMode.HALF_UP).compareTo(amountPaidNow) != 0) {
            throw new PaymentAmountMismatchException(
                    "Stripe amount mismatch. Paid: " + amountPaid.setScale(2, RoundingMode.HALF_UP)
                            + ", expected: " + amountPaidNow);
        }
        orderHeader.setTotalCost(fullOrderValue);
        orderHeader.setAmountPaidAtCheckout(amountPaidNow);

        aggregateHeaderStatus(orderHeader);
        rentalOrderRepo.save(orderHeader);

        cartItemRepo.deleteByUser(user);

        try {
            emailService.sendOrderConfirmationEmail(
                    user.getEmail(),
                    orderHeader,
                    emailSummaryLines,
                    totalDeliveryChargeForOrder,
                    totalSecurityDepositForOrder,
                    null,
                    null,
                    null
            );

            // Send pickup barcode emails for store-pickup items (with PNG hosted on S3)
            for (RentalOrderItem rio : rentalOrderItemRepo.findByRentalOrder(orderHeader)) {
                if (rio.getDeliveryOption() == DeliveryOption.STORE_PICKUP && rio.getPickupBarcode() != null) {
                    try {
                        byte[] png = barcodeService.toPng(rio.getPickupBarcode(), "CODE128", 600);
                        String url = s3Service.uploadBytes(png, "barcodes", "image/png",
                                "pickup-" + rio.getPickupBarcode() + ".png");
                        emailService.sendStorePickupBarcodeEmailToCustomer(user, rio, url);
                    } catch (Exception ex) {
                        log.warn("Failed to send pickup barcode email for item {}: {}", rio.getId(), ex.getMessage());
                    }
                }
            }

            if (firstAssignedDriver != null) {
                emailService.sendDriverAssignmentEmail(
                        firstAssignedDriver.getEmail(),
                        orderHeader,
                        user);
            }
        } catch (Exception ex) {
            log.error("E-mail send failed for order {} : {}", orderHeader.getId(), ex.getMessage());
        }

        return Map.of(
                "orderId", orderHeader.getId(),
                "status", orderHeader.getRentalStatus(),
                "items", orderHeader.getRentalOrderItems().stream()
                        .map(ri -> Map.of(
                                "itemId", ri.getId(),
                                "status", ri.getItemStatus(),
                                "driverId", ri.getDriver() != null ? ri.getDriver().getId() : null))
                        .toList()
        );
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
        LocalTime serviceEnd = cfg.getDeliveryServicesEndTime();
        int interval = cfg.getSlotInterval();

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
        LocalTime serviceEnd = cfg.getDeliveryServicesEndTime();
        int interval = cfg.getSlotInterval();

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
            LocalDate rentalDate, LocalDate returnDate) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sortBy));
        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (status != null && !status.isEmpty()) {
                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
            }
            if (userId != null) {
                preds.add(cb.equal(root.get("user").get("id"), userId));
            }
            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
            if (driverId != null) {
                preds.add(cb.equal(itemsJoin.get("driver").get("id"), driverId));
            }
            if (rentalDate != null) {
                preds.add(cb.greaterThanOrEqualTo(itemsJoin.get("rentalDate"), rentalDate));
            }
            if (returnDate != null) {
                preds.add(cb.lessThanOrEqualTo(itemsJoin.get("returnDate"), returnDate));
            }
            query.distinct(true);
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
    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
        List<Map<String, Object>> timings = new ArrayList<>();
        List<Driver> drivers = driverRepo.findAll();
        drivers.forEach(d -> {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        });
        DeliverySlotConfig cfg = getDeliverySlotConfig();
        LocalTime start = cfg.getDeliveryServicesStartTime();
        LocalTime end = cfg.getDeliveryServicesEndTime();
        int interval = cfg.getSlotInterval();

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
        DeliverySlotConfig cfg = getDeliverySlotConfig();
        int interval = cfg.getSlotInterval();
        LocalTime slotStart = cfg.getDeliveryServicesStartTime();
        LocalTime slotEnd = cfg.getDeliveryServicesEndTime();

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
    public Map<String, Object> generateReport(LocalDate startDate,
                                              LocalDate endDate,
                                              String status) {
        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
            preds.add(cb.between(itemsJoin.get("rentalDate"), startDate, endDate));
            if (status != null && !status.isBlank()) {
                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
            }
            query.distinct(true);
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
    public void closeRentalOrder(Long orderId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));

        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(order);

        boolean allReturnOrCancelled = items.stream()
                .allMatch(i -> i.getItemStatus() == RentalStatus.RETURNED
                        || i.getItemStatus() == RentalStatus.CANCELLED
                        || i.getItemStatus() == RentalStatus.CLOSED);

        if (!allReturnOrCancelled) {
            throw new InvalidRequestException("All items must be RETURNED or CANCELLED before closing the order.");
        }

        items.stream()
                .filter(i -> i.getItemStatus() != RentalStatus.CLOSED)
                .forEach(i -> {
                    i.setItemStatus(RentalStatus.CLOSED);
                    rentalOrderItemRepo.save(i);
                });

        order.setRentalStatus(RentalStatus.CLOSED);
        rentalOrderRepo.save(order);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId) {

        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RentalOrderNotFoundException("Rental Order Not Found"));

        List<RentalOrderItem> list = itemsOf(orderId, itemId);
        if (list.size() != 1) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
        }
        RentalOrderItem it = list.get(0);

        if (it.getDeliveryOption() != DeliveryOption.STORE_PICKUP) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a STORE_PICKUP item.", null);
        }
        if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item is not in READY_FOR_PICKUP state.", null);
        }

        if (!Boolean.TRUE.equals(order.getCardOnFileConsent())) {
            return ResponseBuilder.build(
                    HttpStatus.OK,
                    "Nothing left to pay (no card on file; full store-pickup amount collected at checkout).",
                    Map.of("amountCharged", 0)
            );
        }

        BigDecimal deposit = Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);
        BigDecimal outstanding = it.getRentalPrice().subtract(deposit).setScale(2, RoundingMode.HALF_UP);

        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseBuilder.build(HttpStatus.OK, "Nothing left to pay.", Map.of("amountCharged", 0));
        }

        String pmId = order.getStripePaymentMethodId();
        String customerId = order.getStripeCustomerId();
        if (pmId == null || pmId.isBlank() || customerId == null || customerId.isBlank()) {
            return ResponseBuilder.build(
                    HttpStatus.BAD_REQUEST,
                    "No saved card on file. Please add a card or set a default card to proceed.",
                    null
            );
        }

        Stripe.apiKey = stripeSecretKey;
        try {
            long amountInCents = outstanding
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();

            com.stripe.param.PaymentIntentCreateParams params =
                    com.stripe.param.PaymentIntentCreateParams.builder()
                            .setAmount(amountInCents)
                            .setCurrency("usd")
                            .setCustomer(customerId)
                            .setPaymentMethod(pmId)
                            .setConfirm(true)
                            .setOffSession(true)
                            .setDescription("Store-pickup balance at pickup")
                            .putMetadata("orderId", String.valueOf(order.getId()))
                            .putMetadata("orderItemId", String.valueOf(it.getId()))
                            .build();

            com.stripe.model.PaymentIntent pi = com.stripe.model.PaymentIntent.create(params);

            if (!"succeeded".equals(pi.getStatus())) {
                return ResponseBuilder.build(
                        HttpStatus.PAYMENT_REQUIRED,
                        "Card was declined. Please try again or update the card on file.",
                        Map.of("stripeStatus", pi.getStatus())
                );
            }

            order.setPaymentMethod(PaymentMethod.CARD_ON_FILE);
            rentalOrderRepo.save(order);

            return ResponseBuilder.build(
                    HttpStatus.OK,
                    "Balance collected successfully for the item.",
                    Map.of(
                            "amountCharged", outstanding,
                            "paymentIntentId", pi.getId()
                    )
            );

        } catch (Exception ex) {
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Stripe error while charging the saved card.",
                    ex.getMessage()
            );
        }
    }

    @Override
    @Transactional
    public RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate) {
        List<RentalOrderItem> list = itemsOf(orderId, itemId);
        if (list.size() != 1) {
            throw new InvalidRequestException("Invalid item reference.");
        }
        RentalOrderItem it = list.get(0);
        if (!newReturnDate.isAfter(it.getReturnDate())) {
            throw new InvalidDateRangeException("New return date must be after the current return date for this item.");
        }

        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));

        BigDecimal extraForItem = computeExtraForItem(it, newReturnDate, rateCfg);

        it.setReturnDate(newReturnDate);
        rentalOrderItemRepo.save(it);

        RentalOrder order = it.getRentalOrder();
        order.setTotalCost(order.getTotalCost().add(extraForItem));
        order.setRentalStatus(RentalStatus.EXTENDED);
        rentalOrderRepo.save(order);

        return mapEntityToDto(order);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> closeRentalItem(Long orderId, Long itemId) {
        List<RentalOrderItem> list = itemsOf(orderId, itemId);
        if (list.size() != 1) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
        }
        RentalOrderItem it = list.get(0);

        if (it.getItemStatus() != RentalStatus.RETURNED && it.getItemStatus() != RentalStatus.CANCELLED) {
            return ResponseBuilder.build(
                    HttpStatus.BAD_REQUEST,
                    "Only items in RETURNED or CANCELLED status can be closed.",
                    null
            );
        }

        it.setItemStatus(RentalStatus.CLOSED);
        rentalOrderItemRepo.save(it);

        RentalOrder header = it.getRentalOrder();
        List<RentalOrderItem> all = rentalOrderItemRepo.findByRentalOrder(header);
        boolean allClosed = all.stream().allMatch(x -> x.getItemStatus() == RentalStatus.CLOSED);
        if (allClosed) {
            header.setRentalStatus(RentalStatus.CLOSED);
        } else {
            aggregateHeaderStatus(header);
        }
        rentalOrderRepo.save(header);

        return ResponseBuilder.build(HttpStatus.OK, "Item closed.", null);
    }

    private void updateItemStatus(RentalOrderItem item, RentalStatus newStatus) {
        item.setItemStatus(newStatus);
        rentalOrderItemRepo.save(item);

        RentalOrder header = item.getRentalOrder();
        aggregateHeaderStatus(header);
        rentalOrderRepo.save(header);
    }

    private List<RentalOrderItem> itemsOf(Long orderId, Long itemId) {
        RentalOrder order = rentalOrder(orderId);
        if (itemId == null) {
            return rentalOrderItemRepo.findByRentalOrder(order);
        } else {
            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
                    .orElseThrow(() -> new RentalOrderItemNotFoundException(
                            "Item " + itemId + " not found"));
            if (!it.getRentalOrder().getId().equals(orderId))
                throw new InvalidRequestException("Item does not belong to order");
            return List.of(it);
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId) {
        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
        for (RentalOrderItem it : targets) {
            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH &&
                    it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Item not in a dispatchable state", null);

            RentalStatus next = it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
                    ? RentalStatus.OUT_FOR_DELIVERY
                    : RentalStatus.READY_FOR_PICKUP;
            updateItemStatus(it, next);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Dispatched", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId) {
        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
        for (RentalOrderItem it : targets) {
            if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Item is not out for delivery", null);
            updateItemStatus(it, RentalStatus.DELIVERED);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Delivery confirmed", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId) {
        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
        for (RentalOrderItem it : targets) {
            if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Item not ready for pickup", null);
            updateItemStatus(it, RentalStatus.PICKED_UP);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Pickup confirmed", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId) {
        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
        for (RentalOrderItem it : targets) {
            if (it.getItemStatus() != RentalStatus.DELIVERED &&
                    it.getItemStatus() != RentalStatus.PICKED_UP)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Cannot start rental from current status", null);

            updateItemStatus(it, RentalStatus.IN_RENTAL);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Rental started", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId) {
        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
        for (RentalOrderItem it : targets) {
            if (it.getItemStatus() != RentalStatus.IN_RENTAL &&
                    it.getItemStatus() != RentalStatus.OVERDUE)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Item not in-rental / overdue", null);

            it.setActualReturnDate(LocalDate.now(ZONE_ID));
            it.setLateFee(calculateLateFeeForItem(it));
            updateItemStatus(it, RentalStatus.RETURNED);

            Product p = it.getProduct();
            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
            productRepo.save(p);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Returned", null);
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId) {
        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
        if (targets.size() != 1) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
        }

        RentalOrderItem it = targets.get(0);
        RentalOrder order = it.getRentalOrder();
        if (it.getItemStatus() == RentalStatus.IN_RENTAL
                || it.getItemStatus() == RentalStatus.DELIVERED
                || it.getItemStatus() == RentalStatus.PICKED_UP
                || it.getItemStatus() == RentalStatus.OVERDUE
                || it.getItemStatus() == RentalStatus.RETURNED
                || it.getItemStatus() == RentalStatus.CLOSED) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Item is no longer cancellable at this stage.", null);
        }
        ZonedDateTime now = ZonedDateTime.now(ZONE_ID);
        BigDecimal lineTotal = Optional.ofNullable(it.getRentalPrice()).orElse(BigDecimal.ZERO);
        BigDecimal paidNowForThisItem = (it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY)
                ? lineTotal
                : Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);

        // CreatedAt as LocalDateTime
        ZonedDateTime createdAt = Optional.ofNullable(order.getCreatedAt())
                .map(dt -> dt.atZone(ZONE_ID))
                .orElse(ZonedDateTime.now(ZONE_ID));

        boolean within48hOfCreate = now.isBefore(createdAt.plusHours(48));

        ZonedDateTime pickPlus24h = it.getRentalDate().atStartOfDay(ZONE_ID).plusHours(24);
        boolean isNoShowAfterPickPlus24 =
                now.isAfter(pickPlus24h) &&
                        (it.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP
                                || it.getItemStatus() == RentalStatus.READY_FOR_PICKUP
                                || it.getItemStatus() == RentalStatus.PENDING_DISPATCH
                                || it.getItemStatus() == RentalStatus.OUT_FOR_DELIVERY);

        BigDecimal penalty;
        BigDecimal refund;
        String reason;

        if (within48hOfCreate) {
            penalty = BigDecimal.ZERO;
            refund = paidNowForThisItem;
            reason = "WITHIN_48H_FULL_REFUND";
        } else {
            BigDecimal nominalPenalty = lineTotal.multiply(CANCELLATION_PENALTY_PERCENT)
                    .setScale(2, RoundingMode.HALF_UP);

            penalty = nominalPenalty.min(paidNowForThisItem);
            refund = paidNowForThisItem.subtract(penalty).max(BigDecimal.ZERO);

            reason = isNoShowAfterPickPlus24 ? "NO_SHOW_24H_AFTER_PICKDATE" : "AFTER_48H_15_PERCENT";
        }

        try {
            if (refund.compareTo(BigDecimal.ZERO) > 0 && order.getStripePaymentIntentId() != null) {
                Stripe.apiKey = stripeSecretKey;
                long refundCents = refund.multiply(BigDecimal.valueOf(100))
                        .setScale(0, RoundingMode.HALF_UP).longValue();

                RefundCreateParams params = RefundCreateParams.builder()
                        .setPaymentIntent(order.getStripePaymentIntentId())
                        .setAmount(refundCents)
                        .build();
                Refund.create(params);
            }
        } catch (Exception ex) {
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to process refund for cancellation.",
                    ex.getMessage()
            );
        }

        Product p = it.getProduct();
        p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
        productRepo.save(p);

        updateItemStatus(it, RentalStatus.CANCELLED);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("itemId", it.getId());
        payload.put("deliveryOption", it.getDeliveryOption().name());
        payload.put("reason", reason);
        payload.put("lineTotal", lineTotal.setScale(2, RoundingMode.HALF_UP));
        payload.put("paidNowForThisItem", paidNowForThisItem.setScale(2, RoundingMode.HALF_UP));
        payload.put("penaltyApplied", penalty.setScale(2, RoundingMode.HALF_UP));
        payload.put("refundAmount", refund.setScale(2, RoundingMode.HALF_UP));

        return ResponseBuilder.build(HttpStatus.OK, "Item cancelled with applied policy.", payload);
    }

    private static class WeeklyChargeResult {
        BigDecimal totalForPeriod;
    }

    private WeeklyChargeResult calcWeeklyCharge(long weeks, BigDecimal base, BigDecimal step) {
        WeeklyChargeResult res = new WeeklyChargeResult();
        if (weeks <= 0) {
            res.totalForPeriod = BigDecimal.ZERO;
            return res;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 1; i <= weeks; i++) {
            BigDecimal amt = base.add(step.multiply(BigDecimal.valueOf(i - 1L)));
            total = total.add(amt);
        }
        res.totalForPeriod = total;
        return res;
    }

    private BigDecimal findDeposit(String category) {
        return costManagementRepo.findByCategoryIn(Set.of(category)).stream()
                .filter(c -> category.equalsIgnoreCase(c.getCategory()))
                .map(CostManagement::getSecurityDeposit)
                .findFirst().orElse(BigDecimal.ZERO);
    }

    private void validateSlot(DeliverySlotConfig cfg, String label) {
        if (label == null || label.isBlank()) {
            throw new InvalidSlotLabelException("Time slot is required for home delivery");
        }

        LocalTime[] win = SlotLabelUtil.parseSlotLabel(label);
        if (win[0].isBefore(cfg.getDeliveryServicesStartTime()) ||
                win[1].isAfter(cfg.getDeliveryServicesEndTime())) {
            throw new SlotOutOfServiceHoursException("Slot outside service hours");
        }
    }

    private void aggregateHeaderStatus(RentalOrder header) {
        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(header);

        boolean anyPendingDisp = items.stream()
                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_DISPATCH);

        boolean anyPendingPickup = items.stream()
                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP);

        boolean anyInRentalPath = items.stream()
                .anyMatch(i -> i.getItemStatus() == RentalStatus.IN_RENTAL
                        || i.getItemStatus() == RentalStatus.OUT_FOR_DELIVERY
                        || i.getItemStatus() == RentalStatus.DELIVERED
                        || i.getItemStatus() == RentalStatus.PICKED_UP
                        || i.getItemStatus() == RentalStatus.OVERDUE);

        if (anyPendingDisp) {
            header.setRentalStatus(RentalStatus.PENDING_DISPATCH);
        } else if (anyPendingPickup) {
            header.setRentalStatus(RentalStatus.PENDING_STORE_PICKUP);
        } else if (anyInRentalPath) {
            header.setRentalStatus(RentalStatus.IN_RENTAL);
        } else {
            header.setRentalStatus(RentalStatus.CONFIRMED);
        }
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

    private BigDecimal calculateLateFeeForItem(RentalOrderItem item) {
        if (item.getActualReturnDate() == null
                || item.getActualReturnDate().isBefore(item.getReturnDate())) {
            return BigDecimal.ZERO;
        }
        long daysLate = ChronoUnit.DAYS.between(item.getReturnDate(), item.getActualReturnDate());
        if (daysLate <= 0) return BigDecimal.ZERO;

        long origDays = ChronoUnit.DAYS.between(item.getRentalDate(), item.getReturnDate()) + 1;
        long origWeeks = (long) Math.ceil(origDays / 7.0);

        BigDecimal totalBaseCost = Optional.ofNullable(item.getRentalPrice()).orElse(BigDecimal.ZERO);

        BigDecimal weeklyCost = origWeeks > 0
                ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
                : totalBaseCost;

        long weeksLate = (long) Math.ceil(daysLate / 7.0);
        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;

        return weeklyCost
                .multiply(BigDecimal.valueOf(weeksLate))
                .multiply(LATE_FEE_PERCENTAGE)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal computeExtraForItem(RentalOrderItem it, LocalDate newReturnDate, WeeklyRateConfig rateCfg) {
        BigDecimal base = rateCfg.getBaseWeekAmount();
        BigDecimal step = rateCfg.getRecursiveAmount();

        long originalDays = ChronoUnit.DAYS.between(it.getRentalDate(), it.getReturnDate()) + 1;
        long originalWeeks = (long) Math.ceil(originalDays / 7.0);

        long extraDays = ChronoUnit.DAYS.between(it.getReturnDate(), newReturnDate);
        long extraWeeks = (long) Math.ceil(extraDays / 7.0);

        BigDecimal extraForItem = BigDecimal.ZERO;
        for (long w = originalWeeks + 1; w <= originalWeeks + extraWeeks; w++) {
            BigDecimal weekCharge = base.add(step.multiply(BigDecimal.valueOf(w - 1)));
            extraForItem = extraForItem.add(weekCharge);
        }

        BigDecimal cap = it.getProduct()
                .getPrice()
                .multiply(BigDecimal.valueOf(it.getQuantity()));
        if (extraForItem.compareTo(cap) > 0) {
            extraForItem = cap;
        }
        return extraForItem;
    }

    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
        if (storeLocations.isEmpty()) {
            throw new InvalidRequestException("No store locations found to price delivery.");
        }

        StoreLocation nearestStore = storeLocations.stream()
                .min(Comparator.comparingDouble(store ->
                        calculateDistance(store.getLatitude(), store.getLongitude(),
                                deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
                ))
                .orElseThrow(() -> new InvalidRequestException("Cannot locate nearest store."));

        double distance = calculateDistance(
                nearestStore.getLatitude(), nearestStore.getLongitude(),
                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
        );

        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
                .filter(rate -> distance <= rate.getMaxMiles())
                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));

        return applicableRate
                .map(DeliveryDistanceRate::getCharge)
                .orElseThrow(() -> new InvalidRequestException(
                        "No delivery rate configured for distance " + String.format(Locale.ROOT, "%.2f", distance) + " miles"));
    }

    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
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
        return EARTH_RADIUS_MILES * c;
    }

    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
        RentalOrderDTO dto = new RentalOrderDTO();
        dto.setId(ro.getId());
        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
        dto.setTotalCost(ro.getTotalCost());
        dto.setDeliveryStatus(ro.getRentalStatus());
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

    /* =========================================================
       ==                 BARCODE-FIRST ADDITIONS              ==
       ========================================================= */

    @Override
    public ResponseEntity<SuccessResponse> getItemByBarcode(String code) {
        return findByAnyBarcode(code)
                .map(it -> ResponseBuilder.build(HttpStatus.OK, "Item found", renderItemPayload(it)))
                .orElseGet(() -> ResponseBuilder.build(HttpStatus.NOT_FOUND, "No item for this barcode", null));
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request) {
        if (request == null || request.getCode() == null || request.getCode().isBlank()) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
        }
        var opt = rentalOrderItemRepo.findByPickupBarcode(request.getCode().trim());
        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);

        RentalOrderItem it = opt.get();
        if (it.getPickupBarcodeExpiresAt() != null && Instant.now().isAfter(it.getPickupBarcodeExpiresAt()))
            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Barcode expired", null);

        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP && it.getItemStatus() != RentalStatus.READY_FOR_PICKUP)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));

        User customer = it.getRentalOrder().getUser();
        if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
            boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
                    && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
                    && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
            if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
            it.setPickedUpByName((request.getAltFirstName() == null ? "" : request.getAltFirstName()) + " " + (request.getAltLastName() == null ? "" : request.getAltLastName()));
            it.setPickedUpByEmail(request.getAltEmail());
        } else {
            it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
            it.setPickedUpByEmail(customer.getEmail());
        }

        it.setPickupScannedAt(Instant.now());
        updateItemStatus(it, RentalStatus.PICKED_UP);
        updateItemStatus(it, RentalStatus.IN_RENTAL);

        return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL", renderItemPayload(it));
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> scanDispatchByCode(String code) {
        if (code == null || code.isBlank())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);

        var opt = rentalOrderItemRepo.findByDispatchBarcode(code.trim());
        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
        RentalOrderItem it = opt.get();

        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
        if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));

        it.setDispatchScannedAt(Instant.now());
        updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);

        // Create a return barcode and email it to customer (upload a PNG to S3 and include the URL)
        String ret = genBarcodeUnique();
        it.setReturnBarcode(ret);
        it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
        rentalOrderItemRepo.save(it);

        try {
            byte[] png = barcodeService.toPng(ret, "CODE128", 600);
            String url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-" + ret + ".png");
            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, url);
        } catch (Exception ex) {
            log.warn("Out-for-delivery email failed for item {}: {}", it.getId(), ex.getMessage());
        }

        return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature) {
        if (code == null || code.isBlank())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);

        var opt = findByAnyBarcode(code);
        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
        RentalOrderItem it = opt.get();

        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a home-delivery item", renderItemPayload(it));
        if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be OUT_FOR_DELIVERY for proof", renderItemPayload(it));
        if (photo == null || photo.isEmpty())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Proof photo required", null);

        try {
            String photoUrl = s3Service.uploadFile(photo, "delivery-proofs");
            String sigUrl = (signature != null && !signature.isEmpty()) ? s3Service.uploadFile(signature, "delivery-proofs") : null;

            it.setDeliveryProofPhotoUrl(photoUrl);
            it.setDeliveryProofSignatureUrl(sigUrl);
            it.setDeliveredAt(Instant.now());
            updateItemStatus(it, RentalStatus.DELIVERED);
            updateItemStatus(it, RentalStatus.IN_RENTAL);

            Map<String, Object> payload = renderItemPayload(it);
            payload.put("photoUrl", photoUrl);
            payload.put("signatureUrl", sigUrl);
            return ResponseBuilder.build(HttpStatus.OK, "Proof saved → DELIVERED → IN_RENTAL", payload);
        } catch (Exception e) {
            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "S3 upload failed", e.getMessage());
        }
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> scanReturnByCode(String code) {
        if (code == null || code.isBlank())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);

        String c = code.trim();
        var itOpt = rentalOrderItemRepo.findByReturnBarcode(c);
        if (itOpt.isEmpty()) itOpt = rentalOrderItemRepo.findByPickupBarcode(c);
        if (itOpt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);

        RentalOrderItem it = itOpt.get();
        Instant now = Instant.now();
        Instant exp = (it.getReturnBarcode() != null && it.getReturnBarcode().equals(c)) ? it.getReturnBarcodeExpiresAt() : it.getPickupBarcodeExpiresAt();
        if (exp != null && now.isAfter(exp)) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Barcode expired", null);

        if (it.getItemStatus() != RentalStatus.IN_RENTAL && it.getItemStatus() != RentalStatus.DELIVERED)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be IN_RENTAL/DELIVERED", renderItemPayload(it));

        it.setReturnScannedAt(now);
        it.setActualReturnDate(LocalDate.now(TZ));
        it.setLateFee(calculateLateFeeForItem(it));
        updateItemStatus(it, RentalStatus.RETURNED);
        updateItemStatus(it, RentalStatus.CLOSED);

        Product p = it.getProduct();
        p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
        productRepo.save(p);

        it.setReturnBarcodeExpiresAt(now);
        it.setPickupBarcodeExpiresAt(now);
        rentalOrderItemRepo.save(it);

        return ResponseBuilder.build(HttpStatus.OK, "Returned → CLOSED", renderItemPayload(it));
    }

    
    
    
    /* ===================== Driver location & ETA ===================== */

//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateDriverLocation(Long driverId, Double lat, Double lon) {
//        Driver driver = rentalDriver(driverId);
//        driver.setLastKnownLatitude(lat);
//        driver.setLastKnownLongitude(lon);
//        driver.setLastLocationAt(Instant.now());
//        driverRepo.save(driver);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver location updated", Map.of("driverId", driverId));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> computeEtaByBarcode(String code) {
//        var itOpt = findByAnyBarcode(code);
//        if (itOpt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//        RentalOrderItem it = itOpt.get();
//
//        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY || it.getDeliveryAddress() == null || it.getDriver() == null)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "ETA is only for active home deliveries with driver", renderItemPayload(it));
//
//        Driver d = it.getDriver();
//        Double fromLat = d.getLastKnownLatitude(), fromLon = d.getLastKnownLongitude();
//        if (fromLat == null || fromLon == null) {
//            StoreLocation nearest = storeLocationRepo.findAll().stream().min(
//                    Comparator.comparingDouble(s -> calculateDistance(s.getLatitude(), s.getLongitude(),
//                            it.getDeliveryAddress().getLatitude(), it.getDeliveryAddress().getLongitude())))
//                    .orElse(null);
//            if (nearest == null) return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No origin for ETA", null);
//            fromLat = nearest.getLatitude();
//            fromLon = nearest.getLongitude();
//        }
//
//        double miles = calculateDistance(fromLat, fromLon, it.getDeliveryAddress().getLatitude(), it.getDeliveryAddress().getLongitude());
//        double minutes = (miles / 25.0) * 60.0; // average speed 25 mph
//        Map<String, Object> payload = renderItemPayload(it);
//        payload.put("distanceMiles", String.format("%.2f", miles));
//        payload.put("etaMinutes", Math.round(minutes));
//        return ResponseBuilder.build(HttpStatus.OK, "ETA computed", payload);
//    }

    /* ========================= Admin helpers ========================= */

//    @Override
//    public ResponseEntity<SuccessResponse> resendBarcodeEmailByCode(String code, String type) {
//        var itOpt = findByAnyBarcode(code);
//        if (itOpt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//        RentalOrderItem it = itOpt.get();
//        User user = it.getRentalOrder().getUser();
//
//        if ("pickup".equalsIgnoreCase(type)) {
//            if (it.getPickupBarcode() == null) return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No pickup barcode", null);
//            emailService.sendStorePickupBarcodeEmail(user, it);
//            return ResponseBuilder.build(HttpStatus.OK, "Pickup barcode re-sent", null);
//        }
//        if ("return".equalsIgnoreCase(type)) {
//            if (it.getReturnBarcode() == null) return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No return barcode", null);
//            emailService.sendOutForDeliveryEmailWithBarcode(user, it);
//            return ResponseBuilder.build(HttpStatus.OK, "Return barcode re-sent", null);
//        }
//        return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "type must be 'pickup' or 'return'", null);
//    }
}



//
//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.stripe.model.Refund;
//import com.stripe.param.RefundCreateParams;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.PaymentMethod;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import com.rental.util.SlotLabelUtil;
//import com.stripe.Stripe;
//import jakarta.persistence.criteria.*;
//import jakarta.validation.Valid;
//import org.hibernate.Hibernate;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.data.domain.*;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.multipart.MultipartFile;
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
//    @Autowired private WeeklyRateConfigRepository weeklyRateConfigRepo;
//    @Autowired private CartItemRepository cartItemRepo;
//    @Autowired private UserRepository userRepo;
//    @Autowired private ProductRepository productRepo;
//    @Autowired private RentalOrderRepository rentalOrderRepo;
//    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;
//    @Autowired private DeliveryAddressRepository deliveryAddressRepo;
//    @Autowired private DriverRepository driverRepo;
//    @Autowired private StoreLocationRepository storeLocationRepo;
//    @Autowired private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//    @Autowired private EmailService emailService;
//    @Autowired private CostManagementRepository costManagementRepo;
//    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    // S3 proof uploads
//    @Autowired private S3Service s3Service;
//
//    private static final BigDecimal LATE_FEE_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
//    private static final ZoneId TZ = ZoneId.of("America/New_York");
//
//    private static final BigDecimal CANCELLATION_PENALTY_PERCENT = new BigDecimal("0.15");
//
//    @Value("${stripe.secret.key}")
//    private String stripeSecretKey;
//
//    // ===== Barcode helpers =====
//    private static final int BARCODE_LEN = 14;
//    private final java.security.SecureRandom rng = new java.security.SecureRandom();
//
//    private String genBarcodeUnique() {
//        final char[] alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
//        while (true) {
//            StringBuilder sb = new StringBuilder(BARCODE_LEN);
//            for (int i = 0; i < BARCODE_LEN; i++) sb.append(alphabet[rng.nextInt(alphabet.length)]);
//            String code = sb.toString();
//            boolean exists =
//                    rentalOrderItemRepo.findByDispatchBarcode(code).isPresent()
//                    || rentalOrderItemRepo.findByPickupBarcode(code).isPresent()
//                    || rentalOrderItemRepo.findByReturnBarcode(code).isPresent();
//            if (!exists) return code;
//        }
//    }
//
//    private Instant endOf(LocalDate d) {
//        return d.atTime(23, 59, 59).atZone(TZ).toInstant();
//    }
//
//    private Optional<RentalOrderItem> findByAnyBarcode(String raw) {
//        if (raw == null) return Optional.empty();
//        String code = raw.trim();
//        if (code.isEmpty()) return Optional.empty();
//        Optional<RentalOrderItem> it = rentalOrderItemRepo.findByDispatchBarcode(code);
//        if (it.isPresent()) return it;
//        it = rentalOrderItemRepo.findByPickupBarcode(code);
//        if (it.isPresent()) return it;
//        return rentalOrderItemRepo.findByReturnBarcode(code);
//    }
//
//    private Map<String, Object> renderItemPayload(RentalOrderItem it) {
//        Map<String, Object> m = new LinkedHashMap<>();
//        m.put("itemId", it.getId());
//        m.put("orderId", it.getRentalOrder() != null ? it.getRentalOrder().getId() : null);
//        m.put("status", it.getItemStatus());
//        m.put("productId", it.getProduct() != null ? it.getProduct().getId() : null);
//        m.put("productName", it.getProduct() != null ? it.getProduct().getName() : null);
//        m.put("quantity", it.getQuantity());
//        m.put("rentalDate", it.getRentalDate());
//        m.put("returnDate", it.getReturnDate());
//        m.put("deliveryOption", it.getDeliveryOption());
//        m.put("timeSlot", it.getDeliveryTimeSlotLabel());
//        if (it.getDeliveryAddress() != null) {
//            m.put("address", Map.of(
//                    "street", it.getDeliveryAddress().getStreet(),
//                    "city", it.getDeliveryAddress().getCity(),
//                    "state", it.getDeliveryAddress().getState(),
//                    "zip", it.getDeliveryAddress().getZipCode()
//            ));
//        }
//        if (it.getStoreLocation() != null) {
//            m.put("store", Map.of(
//                    "name", it.getStoreLocation().getName(),
//                    "address", it.getStoreLocation().getAddress()
//            ));
//        }
//        m.put("driverId", it.getDriver() != null ? it.getDriver().getId() : null);
//        m.put("dispatchBarcode", it.getDispatchBarcode());
//        m.put("pickupBarcode", it.getPickupBarcode());
//        m.put("returnBarcode", it.getReturnBarcode());
//        m.put("proofPhotoUrl", it.getDeliveryProofPhotoUrl());
//        m.put("proofSignatureUrl", it.getDeliveryProofSignatureUrl());
//        return m;
//    }
//
//    /* =========================================================
//       ==                     EXISTING CODE                    ==
//       ========================================================= */
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {
//
//        boolean consent = Boolean.TRUE.equals(req.getCardOnFileConsent());
//
//        log.info("Initiating rental order for user {}", req.getUserId());
//
//        if (req.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
//
//        User user = userRepo.findById(req.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//        }
//
//        Map<Long, CartItem> cartMap = cartItems.stream()
//                .collect(Collectors.toMap(ci -> ci.getProduct().getId(), ci -> ci));
//
//        if (req.getItems() == null || req.getItems().isEmpty()) {
//            throw new InvalidRequestException("At least one item is required");
//        }
//        Set<Long> requestedIds = new HashSet<>();
//        for (ItemRequest itemReq : req.getItems()) {
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            if (ci == null) {
//                throw new InvalidRequestException("Product " + itemReq.getProductId() + " not in cart");
//            }
//            int sumQty = itemReq.getFulfillments().stream()
//                    .mapToInt(FulfillmentRequest::getQuantity)
//                    .sum();
//            if (sumQty != ci.getQuantity()) {
//                throw new InvalidRequestException(
//                        "Total fulfillment quantities (" + sumQty +
//                                ") must equal cart quantity (" + ci.getQuantity() +
//                                ") for product " + itemReq.getProductId());
//            }
//            requestedIds.add(itemReq.getProductId());
//        }
//        if (!requestedIds.equals(cartMap.keySet())) {
//            Set<Long> missing = new HashSet<>(cartMap.keySet());
//            missing.removeAll(requestedIds);
//            throw new InvalidRequestException("Missing cart items in request: " + missing);
//        }
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
//        DeliverySlotConfig slotCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot config not found"));
//
//        Set<String> categories = cartItems.stream()
//                .map(ci -> ci.getProduct().getCategory())
//                .collect(Collectors.toSet());
//        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);
//
//        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;
//
//        BigDecimal totalRental = BigDecimal.ZERO;
//        BigDecimal totalDeposit = BigDecimal.ZERO;
//        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;
//
//        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();
//
//        for (ItemRequest itemReq : req.getItems()) {
//
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            Product prod = ci.getProduct();
//
//            BigDecimal depositPerUnit = depositConfigs.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
//                    .map(CostManagement::getSecurityDeposit)
//                    .findFirst()
//                    .orElse(BigDecimal.ZERO);
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//
//                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate())) {
//                    throw new InvalidDateRangeException("Rental date must be on/before return date");
//                }
//                if (f.getQuantity() <= 0) {
//                    throw new InvalidRequestException("Quantity must be greater than zero");
//                }
//                int qty = f.getQuantity();
//
//                long weeks = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                WeeklyChargeResult wcr = calcWeeklyCharge(
//                        weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//                BigDecimal weeklyCharge = wcr.totalForPeriod;
//
//                BigDecimal deliveryCharge = BigDecimal.ZERO;
//                double distanceMiles = 0D;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    validateSlot(slotCfg, f.getDeliveryTimeSlotLabel());
//                    LocalTime[] slotTimes = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    if (slotTimes[0].isBefore(slotCfg.getDeliveryServicesStartTime()) ||
//                            slotTimes[1].isAfter(slotCfg.getDeliveryServicesEndTime())) {
//                        throw new InvalidSlotLabelException("Time slot outside service hours");
//                    }
//
//                    DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() ->
//                                    new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//
//                    deliveryCharge = calculateDeliveryChargeForAddress(addr);
//
//                    Optional<StoreLocation> nearest = storeLocationRepo.findAll().stream()
//                            .min(Comparator.comparingDouble(s ->
//                                    calculateDistance(s.getLatitude(), s.getLongitude(),
//                                            addr.getLatitude(), addr.getLongitude())));
//
//                    if (nearest.isPresent()) {
//                        distanceMiles = calculateDistance(
//                                nearest.get().getLatitude(), nearest.get().getLongitude(),
//                                addr.getLatitude(), addr.getLongitude());
//                    }
//                }
//
//                BigDecimal rentalPerUnit = weeklyCharge.add(depositPerUnit).add(deliveryCharge);
//                BigDecimal cappedPerUnit = rentalPerUnit.compareTo(prod.getPrice()) > 0
//                        ? prod.getPrice()
//                        : rentalPerUnit;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalHomeDeliveryAmount = totalHomeDeliveryAmount
//                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
//                } else {
//                    totalStorePickupAmount = totalStorePickupAmount
//                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
//                    totalStorePickupDeposit = totalStorePickupDeposit
//                            .add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//
//                totalRental = totalRental.add(weeklyCharge.multiply(BigDecimal.valueOf(qty)));
//                totalDeposit = totalDeposit.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                totalDeliveryCharge = totalDeliveryCharge.add(deliveryCharge.multiply(BigDecimal.valueOf(qty)));
//
//                String key = prod.getId()
//                        + "|" + f.getRentalDate() + "-" + f.getReturnDate()
//                        + "|" + f.getDeliveryOption()
//                        + "|" + (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                        ? f.getDeliveryAddressId() + "/" + f.getDeliveryTimeSlotLabel()
//                        : f.getStoreLocationId());
//
//                if (!agg.containsKey(key)) {
//
//                    Map<String, Object> row = new LinkedHashMap<>();
//                    row.put("productId", prod.getId());
//                    row.put("productName", prod.getName());
//                    row.put("productImages", prod.getImages());
//                    row.put("productCategory", prod.getCategory());
//                    row.put("productRentalDate", f.getRentalDate());
//                    row.put("productReturnDate", f.getReturnDate());
//                    row.put("productRentalWeeks", weeks);
//                    row.put("productPrice", prod.getPrice());
//                    row.put("productDeliveryOption", f.getDeliveryOption());
//
//                    row.put("productWeeklyCharge", weeklyCharge);
//                    row.put("productSecurityDeposit", depositPerUnit);
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productDeliveryCharge", deliveryCharge);
//                        row.put("productDistanceMiles",
//                                BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
//                    }
//
//                    row.put("productTotalWeeklyCharge",
//                            weeklyCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalSecurityDeposit",
//                            depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productTotalDeliveryCharge",
//                                deliveryCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//
//                        DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                                .orElseThrow(() -> new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//                        row.put("productDeliveryAddress", Map.of(
//                                "street", addr.getStreet(),
//                                "city", addr.getCity(),
//                                "state", addr.getState(),
//                                "zipCode", addr.getZipCode()));
//
//                        row.put("productDeliveryTimeSlotLabel", f.getDeliveryTimeSlotLabel());
//                    } else {
//                        StoreLocation sl = storeLocationRepo.findById(f.getStoreLocationId())
//                                .orElseThrow(() -> new StoreNotFoundException("Store not found: " + f.getStoreLocationId()));
//                        row.put("storeLocation", Map.of(
//                                "storeName", sl.getName(),
//                                "storeAddress", sl.getAddress(),
//                                "pickupInstructions", "Collect at " + sl.getName() + ", " + sl.getAddress() + "; pay at pickup"));
//
//                    }
//
//                    row.put("productQuantity", qty);
//
//                    row.put("productTotalAmount",
//                            prod.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalRentalAmount",
//                            rentalPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productRentalFinalPrice",
//                            cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//
//
//                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                        if (consent) {
//                            row.put("payNowForProductStorePickup",
//                                    depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                            row.put("dueAmountForProductStorePickup",
//                                    cappedPerUnit.subtract(depositPerUnit)
//                                            .multiply(BigDecimal.valueOf(qty))
//                                            .setScale(2, RoundingMode.HALF_UP));
//                        } else {
//                            row.put("payNowForProductStorePickup",
//                                    cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                            row.put("dueAmountForProductStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
//                        }
//                    }
//
//                    agg.put(key, row);
//
//                } else {
//                    Map<String, Object> row = agg.get(key);
//
//                    int prevQty = ((Number) row.get("productQuantity")).intValue();
//                    row.put("productQuantity", prevQty + qty);
//
//                    BigDecimal prevW = new BigDecimal(row.get("productTotalWeeklyCharge").toString());
//                    row.put("productTotalWeeklyCharge",
//                            prevW.add(weeklyCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevDep = new BigDecimal(row.get("productTotalSecurityDeposit").toString());
//                    row.put("productTotalSecurityDeposit",
//                            prevDep.add(depositPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        BigDecimal prevDel = new BigDecimal(row.get("productTotalDeliveryCharge").toString());
//                        row.put("productTotalDeliveryCharge",
//                                prevDel.add(deliveryCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    BigDecimal prevRent = new BigDecimal(row.get("productTotalRentalAmount").toString());
//                    row.put("productTotalRentalAmount",
//                            prevRent.add(rentalPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevFinal = new BigDecimal(row.get("productRentalFinalPrice").toString());
//                    row.put("productRentalFinalPrice",
//                            prevFinal.add(cappedPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//                }
//            }
//        }
//
//        List<Map<String, Object>> rentalItems = new ArrayList<>(agg.values());
//
//        BigDecimal grandTotal = rentalItems.stream()
//                .map(u -> new BigDecimal(u.get("productRentalFinalPrice").toString()))
//                .reduce(BigDecimal.ZERO, BigDecimal::add)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        boolean hasHomeDelivery = totalHomeDeliveryAmount.compareTo(BigDecimal.ZERO) > 0;
//        boolean hasStorePickup = totalStorePickupAmount.compareTo(BigDecimal.ZERO) > 0;
//
//        Map<String, Object> respData = new LinkedHashMap<>();
//        respData.put("rentalItems", rentalItems);
//        respData.put("totalWeeklyCharge", totalRental.setScale(2, RoundingMode.HALF_UP));
//        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));
//
//        if (hasHomeDelivery) {
//            respData.put("totalDeliveryCharge", totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalHomeDeliveryAmount", totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (hasStorePickup) {
//            respData.put("totalStorePickupAmount", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalPayNowForStorePickup", totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalDueAmountForStorePickup",
//                    totalStorePickupAmount.subtract(totalStorePickupDeposit)
//                            .setScale(2, RoundingMode.HALF_UP));
//        }
//        respData.put("totalAmount", grandTotal);
//
//        BigDecimal payNowTotal = BigDecimal.ZERO;
//        if (hasHomeDelivery) {
//            payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
//        }
//        if (hasStorePickup) {
//            payNowTotal = payNowTotal.add(consent ? totalStorePickupDeposit : totalStorePickupAmount);
//            if (consent) {
//                respData.put("totalDueAmountForStorePickup",
//                        totalStorePickupAmount.subtract(totalStorePickupDeposit).setScale(2, RoundingMode.HALF_UP));
//            } else {
//                respData.put("totalDueAmountForStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
//            }
//        }
//
//        respData.put("cardOnFileConsent", consent);
//        respData.put("payNowTotalAmount", payNowTotal.setScale(2, RoundingMode.HALF_UP));
//
//        return ResponseBuilder.build(HttpStatus.OK, "Order Summary", respData);
//    }
//
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId,
//            BigDecimal amountPaid,
//            String sessionId,
//            String paymentIntentId,
//            String paymentMethodId,
//            String stripeCustomerId,
//            Boolean cardOnFileConsent,
//            List<ItemRequest> items) {
//
//        boolean consent = Boolean.TRUE.equals(cardOnFileConsent);
//
//        if (rentalOrderRepo.existsByStripeSessionId(sessionId)) {
//            throw new InvalidRequestException("Order already exists for this Stripe session.");
//        }
//
//        Objects.requireNonNull(amountPaid, "amountPaid must not be null");
//
//        if (items == null || items.isEmpty()) {
//            throw new InvalidRequestException("Fulfilment list empty");
//        }
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new UserNotFoundException("User " + userId + " not found"));
//
//        WeeklyRateConfig rateConfig = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config missing"));
//        DeliverySlotConfig slotConfig = getDeliverySlotConfig();
//
//        RentalOrder orderHeader = new RentalOrder();
//        orderHeader.setUser(user);
//        orderHeader.setStripeSessionId(sessionId);
//        orderHeader.setStripePaymentIntentId(paymentIntentId);
//        orderHeader.setStripeCustomerId(stripeCustomerId);
//        orderHeader.setCardOnFileConsent(consent);
//        orderHeader.setStripePaymentMethodId(consent ? paymentMethodId : null);
//
//        orderHeader.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        orderHeader.setCreatedAt(Instant.now());
//        rentalOrderRepo.save(orderHeader);
//
//        BigDecimal totalWeeklyRentalCharge = BigDecimal.ZERO;
//        BigDecimal totalSecurityDepositForOrder = BigDecimal.ZERO;
//        BigDecimal totalDeliveryChargeForOrder = BigDecimal.ZERO;
//
//        BigDecimal totalPayNowForHomeDelivery = BigDecimal.ZERO;
//        BigDecimal totalFinalPriceForStorePickup = BigDecimal.ZERO;
//        BigDecimal totalDepositForStorePickup = BigDecimal.ZERO;
//
//        Map<Long, Product> productByIdCache = new HashMap<>();
//        List<Map<String, Object>> emailSummaryLines = new ArrayList<>();
//
//        StoreLocation firstStorePickupLocation = null;
//        Driver firstAssignedDriver = null;
//
//        for (ItemRequest itemReq : items) {
//
//            Product product = productByIdCache.computeIfAbsent(
//                    itemReq.getProductId(),
//                    pid -> productRepo.findById(pid)
//                            .orElseThrow(() -> new InvalidRequestException("Product " + pid + " missing"))
//            );
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//
//                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate())) {
//                    throw new InvalidDateRangeException("Rental date must be on/before return date");
//                }
//                if (f.getQuantity() <= 0) {
//                    throw new InvalidRequestException("Quantity must be greater than zero");
//                }
//
//                long rentalWeeksForThisFulfillment = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                BigDecimal weeklyChargeForThisPeriod =
//                        calcWeeklyCharge(
//                                rentalWeeksForThisFulfillment,
//                                rateConfig.getBaseWeekAmount(),
//                                rateConfig.getRecursiveAmount()
//                        ).totalForPeriod;
//
//                BigDecimal depositPerUnitForCategory = findDeposit(product.getCategory());
//                BigDecimal deliveryChargePerUnit = BigDecimal.ZERO;
//
//                Driver chosenDriver = null;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    validateSlot(slotConfig, f.getDeliveryTimeSlotLabel());
//
//                    DeliveryAddress address = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() -> new AddressNotFoundException("Address " + f.getDeliveryAddressId()));
//
//                    deliveryChargePerUnit = calculateDeliveryChargeForAddress(address);
//
//                    LocalTime[] timeWindow = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    try {
//                        chosenDriver = findAndAssignDriverForOrder(
//                                f.getRentalDate(), f.getReturnDate(), timeWindow[0], timeWindow[1]);
//                        if (firstAssignedDriver == null) firstAssignedDriver = chosenDriver;
//                    } catch (DriverNotAvailableException ignore) {
//                        log.error("Driver Not Available : {}", ignore.getMessage());
//                    }
//
//                } else {
//                    if (firstStorePickupLocation == null) {
//                        firstStorePickupLocation = storeLocationRepo.findById(f.getStoreLocationId())
//                                .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()));
//                    }
//                }
//
//                BigDecimal finalUnitPriceCappedAtProductPrice = weeklyChargeForThisPeriod
//                        .add(depositPerUnitForCategory)
//                        .add(deliveryChargePerUnit)
//                        .min(product.getPrice());
//
//                int quantity = f.getQuantity();
//                BigDecimal lineFinalPrice = finalUnitPriceCappedAtProductPrice.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal lineSecurityDeposit = depositPerUnitForCategory.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal lineDeliveryCharge = deliveryChargePerUnit.multiply(BigDecimal.valueOf(quantity));
//
//                RentalOrderItem orderItem = new RentalOrderItem();
//                orderItem.setRentalOrder(orderHeader);
//                orderItem.setProduct(product);
//                orderItem.setQuantity(quantity);
//                orderItem.setRentalPrice(lineFinalPrice);
//                orderItem.setSecurityDeposit(lineSecurityDeposit);
//                orderItem.setRentalDate(f.getRentalDate());
//                orderItem.setReturnDate(f.getReturnDate());
//                orderItem.setDeliveryOption(f.getDeliveryOption());
//                orderItem.setDeliveryTimeSlotLabel(f.getDeliveryTimeSlotLabel());
//                orderItem.setDriver(chosenDriver);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    orderItem.setDeliveryAddress(deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId()));
//                    orderItem.setItemStatus(RentalStatus.PENDING_DISPATCH);
//
//                    // Dispatch barcode now (SKU if available)
//                    String dispatch = (product.getSku() != null && !product.getSku().isBlank())
//                            ? product.getSku()
//                            : genBarcodeUnique();
//                    orderItem.setDispatchBarcode(dispatch);
//
//                } else {
//                    StoreLocation store = storeLocationRepo.findById(f.getStoreLocationId())
//                            .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()));
//                    orderItem.setStoreLocation(store);
//                    orderItem.setItemStatus(RentalStatus.PENDING_STORE_PICKUP);
//
//                    String pickup = genBarcodeUnique();
//                    orderItem.setPickupBarcode(pickup);
//                    orderItem.setPickupBarcodeExpiresAt(endOf(f.getReturnDate()));
//                    orderItem.setReturnBarcode(pickup);
//                    orderItem.setReturnBarcodeExpiresAt(endOf(f.getReturnDate()));
//                }
//
//                int qty = f.getQuantity();
//                if (product.getAvailableQuantity() < qty) {
//                    throw new InvalidRequestException("Insufficient stock for product " + product.getId());
//                }
//
//                rentalOrderItemRepo.save(orderItem);
//
//                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
//                productRepo.save(product);
//
//                totalWeeklyRentalCharge = totalWeeklyRentalCharge.add(weeklyChargeForThisPeriod.multiply(BigDecimal.valueOf(quantity)));
//                totalSecurityDepositForOrder = totalSecurityDepositForOrder.add(lineSecurityDeposit);
//                totalDeliveryChargeForOrder = totalDeliveryChargeForOrder.add(lineDeliveryCharge);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalPayNowForHomeDelivery = totalPayNowForHomeDelivery.add(lineFinalPrice);
//                } else {
//                    totalFinalPriceForStorePickup = totalFinalPriceForStorePickup.add(lineFinalPrice);
//                    totalDepositForStorePickup = totalDepositForStorePickup.add(lineSecurityDeposit);
//                }
//
//                String deliveryAddressLine = null;
//                String storeLocationLine = null;
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    DeliveryAddress da = deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId());
//                    deliveryAddressLine = String.format("%s, %s, %s %s",
//                            da.getStreet(), da.getCity(), da.getState(), da.getZipCode());
//                } else {
//                    StoreLocation s = storeLocationRepo.getReferenceById(f.getStoreLocationId());
//                    storeLocationLine = String.format("%s, %s", s.getName(), s.getAddress());
//                }
//                Map<String, Object> line = new LinkedHashMap<>();
//                line.put("productId", product.getId());
//                line.put("productName", product.getName());
//                line.put("quantity", quantity);
//                line.put("rentalDate", f.getRentalDate().toString());
//                line.put("returnDate", f.getReturnDate().toString());
//                line.put("deliveryOption", f.getDeliveryOption().name());
//                line.put("timeSlotLabel", f.getDeliveryTimeSlotLabel() == null ? "" : f.getDeliveryTimeSlotLabel());
//                line.put("deliveryAddressLine", deliveryAddressLine == null ? "" : deliveryAddressLine);
//                line.put("storeLocationLine", storeLocationLine == null ? "" : storeLocationLine);
//                line.put("weeklyPerUnit", weeklyChargeForThisPeriod.setScale(2, RoundingMode.HALF_UP));
//                line.put("depositPerUnit", depositPerUnitForCategory.setScale(2, RoundingMode.HALF_UP));
//                line.put("deliveryPerUnit", deliveryChargePerUnit.setScale(2, RoundingMode.HALF_UP));
//                line.put("lineFinalPrice", lineFinalPrice.setScale(2, RoundingMode.HALF_UP));
//
//                emailSummaryLines.add(line);
//            }
//        }
//
//        BigDecimal amountPaidNow = totalPayNowForHomeDelivery
//                .add(consent ? totalDepositForStorePickup : totalFinalPriceForStorePickup)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        BigDecimal fullOrderValue = totalPayNowForHomeDelivery
//                .add(totalFinalPriceForStorePickup)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        if (amountPaid.setScale(2, RoundingMode.HALF_UP).compareTo(amountPaidNow) != 0) {
//            throw new PaymentAmountMismatchException(
//                    "Stripe amount mismatch. Paid: " + amountPaid.setScale(2, RoundingMode.HALF_UP)
//                            + ", expected: " + amountPaidNow);
//        }
//        orderHeader.setTotalCost(fullOrderValue);
//        orderHeader.setAmountPaidAtCheckout(amountPaidNow);
//
//        aggregateHeaderStatus(orderHeader);
//        rentalOrderRepo.save(orderHeader);
//
//        cartItemRepo.deleteByUser(user);
//
//        try {
//            emailService.sendOrderConfirmationEmail(
//                    user.getEmail(),
//                    orderHeader,
//                    emailSummaryLines,
//                    totalDeliveryChargeForOrder,
//                    totalSecurityDepositForOrder,
//                    null,
//                    null,
//                    null
//            );
//
//            // Send pickup barcode emails for store-pickup items
//            for (RentalOrderItem rio : rentalOrderItemRepo.findByRentalOrder(orderHeader)) {
//                if (rio.getDeliveryOption() == DeliveryOption.STORE_PICKUP && rio.getPickupBarcode() != null) {
//                    emailService.sendStorePickupBarcodeEmail(user, rio);
//                }
//            }
//
//            if (firstAssignedDriver != null) {
//                emailService.sendDriverAssignmentEmail(
//                        firstAssignedDriver.getEmail(),
//                        orderHeader,
//                        user);
//            }
//        } catch (Exception ex) {
//            log.error("E-mail send failed for order {} : {}", orderHeader.getId(), ex.getMessage());
//        }
//
//        return Map.of(
//                "orderId", orderHeader.getId(),
//                "status", orderHeader.getRentalStatus(),
//                "items", orderHeader.getRentalOrderItems().stream()
//                        .map(ri -> Map.of(
//                                "itemId", ri.getId(),
//                                "status", ri.getItemStatus(),
//                                "driverId", ri.getDriver() != null ? ri.getDriver().getId() : null))
//                        .toList()
//        );
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
//        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
//        }
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd = cfg.getDeliveryServicesEndTime();
//        int interval = cfg.getSlotInterval();
//
//        Map<String, Set<LocalTime>> pointsByDate = new LinkedHashMap<>();
//        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//            pointsByDate.put(d.toString(), new TreeSet<>());
//        }
//
//        for (Driver driver : drivers) {
//            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//                LocalTime current = serviceStart;
//                Set<LocalTime> possible = pointsByDate.get(d.toString());
//                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                    LocalTime s = current;
//                    LocalTime e = s.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, d, s, e)) {
//                        possible.add(s);
//                    }
//                    current = e;
//                }
//            }
//        }
//
//        Map<String, List<Map<String, LocalTime>>> finalMap = new LinkedHashMap<>();
//        for (var entry : pointsByDate.entrySet()) {
//            List<Map<String, LocalTime>> list = new ArrayList<>();
//            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
//            if (!sorted.isEmpty()) {
//                List<LocalTime[]> merged = new ArrayList<>();
//                LocalTime cs = sorted.get(0);
//                LocalTime ce = cs.plusMinutes(cfg.getSlotInterval());
//                for (int i = 1; i < sorted.size(); i++) {
//                    LocalTime ns = sorted.get(i);
//                    if (ns.equals(ce)) {
//                        ce = ce.plusMinutes(cfg.getSlotInterval());
//                    } else {
//                        merged.add(new LocalTime[]{cs, ce});
//                        cs = ns;
//                        ce = ns.plusMinutes(cfg.getSlotInterval());
//                    }
//                }
//                merged.add(new LocalTime[]{cs, ce});
//
//                for (LocalTime[] m : merged) {
//                    LocalTime start = m[0];
//                    while (start.isBefore(m[1])) {
//                        LocalTime end = start.plusMinutes(cfg.getSlotInterval());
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
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd = cfg.getDeliveryServicesEndTime();
//        int interval = cfg.getSlotInterval();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            List<Map<String, LocalTime>> slots = new ArrayList<>();
//            LocalTime cur = serviceStart;
//            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
//                LocalTime s = cur;
//                LocalTime e = s.plusMinutes(interval);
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
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots in range for driver.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Driver time slots retrieved.", result);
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
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId,
//            LocalDate rentalDate, LocalDate returnDate) {
//        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sortBy));
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            if (status != null && !status.isEmpty()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            if (userId != null) {
//                preds.add(cb.equal(root.get("user").get("id"), userId));
//            }
//            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
//            if (driverId != null) {
//                preds.add(cb.equal(itemsJoin.get("driver").get("id"), driverId));
//            }
//            if (rentalDate != null) {
//                preds.add(cb.greaterThanOrEqualTo(itemsJoin.get("rentalDate"), rentalDate));
//            }
//            if (returnDate != null) {
//                preds.add(cb.lessThanOrEqualTo(itemsJoin.get("returnDate"), returnDate));
//            }
//            query.distinct(true);
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
//        resp.put("currentPage", pageRes.getNumber());
//        resp.put("totalItems", pageRes.getTotalElements());
//        resp.put("totalPages", pageRes.getTotalPages());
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
//    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
//        List<Map<String, Object>> timings = new ArrayList<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime start = cfg.getDeliveryServicesStartTime();
//        LocalTime end = cfg.getDeliveryServicesEndTime();
//        int interval = cfg.getSlotInterval();
//
//        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
//            for (Driver driver : drivers) {
//                LocalTime cur = start;
//                while (!cur.plusMinutes(interval).isAfter(end)) {
//                    LocalTime s = cur;
//                    LocalTime e = s.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, date, s, e)) {
//                        Map<String, Object> map = new HashMap<>();
//                        map.put("date", date.toString());
//                        map.put("driverId", driver.getId());
//                        map.put("startTime", s);
//                        map.put("endTime", e);
//                        timings.add(map);
//                    }
//                    cur = e;
//                }
//            }
//        }
//
//        timings.sort(Comparator
//                .comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
//                .thenComparing(m -> (LocalTime) m.get("startTime"))
//                .thenComparing(m -> (Long) m.get("driverId"))
//        );
//
//        return timings;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        int interval = cfg.getSlotInterval();
//        LocalTime slotStart = cfg.getDeliveryServicesStartTime();
//        LocalTime slotEnd = cfg.getDeliveryServicesEndTime();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            List<Map<String, LocalTime>> slotList = new ArrayList<>();
//            LocalTime cur = slotStart;
//            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
//                LocalTime s = cur;
//                LocalTime e = s.plusMinutes(interval);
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
//            return ResponseBuilder.build(HttpStatus.OK,
//                    "No slots available in selected range.",
//                    Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Available delivery slots fetched successfully",
//                result);
//    }
//
//    @Override
//    public Map<String, Object> generateReport(LocalDate startDate,
//                                              LocalDate endDate,
//                                              String status) {
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
//            preds.add(cb.between(itemsJoin.get("rentalDate"), startDate, endDate));
//            if (status != null && !status.isBlank()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            query.distinct(true);
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//
//        List<RentalOrder> orders = rentalOrderRepo.findAll(spec);
//        long totalOrders = orders.size();
//        BigDecimal totalRevenue = orders.stream()
//                .map(RentalOrder::getTotalCost)
//                .reduce(BigDecimal.ZERO, BigDecimal::add)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        Map<String, Long> byStatus = orders.stream()
//                .collect(Collectors.groupingBy(o -> o.getRentalStatus().name(), Collectors.counting()));
//
//        return Map.of(
//                "totalOrders", totalOrders,
//                "totalRevenue", totalRevenue,
//                "ordersByStatus", byStatus,
//                "orders", orders.stream()
//                        .map(this::mapEntityToDto)
//                        .collect(Collectors.toList())
//        );
//    }
//
//    @Override
//    @Transactional
//    public void closeRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
//
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(order);
//
//        boolean allReturnOrCancelled = items.stream()
//                .allMatch(i -> i.getItemStatus() == RentalStatus.RETURNED
//                        || i.getItemStatus() == RentalStatus.CANCELLED
//                        || i.getItemStatus() == RentalStatus.CLOSED);
//
//        if (!allReturnOrCancelled) {
//            throw new InvalidRequestException("All items must be RETURNED or CANCELLED before closing the order.");
//        }
//
//        items.stream()
//                .filter(i -> i.getItemStatus() != RentalStatus.CLOSED)
//                .forEach(i -> {
//                    i.setItemStatus(RentalStatus.CLOSED);
//                    rentalOrderItemRepo.save(i);
//                });
//
//        order.setRentalStatus(RentalStatus.CLOSED);
//        rentalOrderRepo.save(order);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId) {
//
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RentalOrderNotFoundException("Rental Order Not Found"));
//
//        List<RentalOrderItem> list = itemsOf(orderId, itemId);
//        if (list.size() != 1) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
//        }
//        RentalOrderItem it = list.get(0);
//
//        if (it.getDeliveryOption() != DeliveryOption.STORE_PICKUP) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a STORE_PICKUP item.", null);
//        }
//        if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item is not in READY_FOR_PICKUP state.", null);
//        }
//
//        if (!Boolean.TRUE.equals(order.getCardOnFileConsent())) {
//            return ResponseBuilder.build(
//                    HttpStatus.OK,
//                    "Nothing left to pay (no card on file; full store-pickup amount collected at checkout).",
//                    Map.of("amountCharged", 0)
//            );
//        }
//
//        BigDecimal deposit = Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);
//        BigDecimal outstanding = it.getRentalPrice().subtract(deposit).setScale(2, RoundingMode.HALF_UP);
//
//        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
//            return ResponseBuilder.build(HttpStatus.OK, "Nothing left to pay.", Map.of("amountCharged", 0));
//        }
//
//        String pmId = order.getStripePaymentMethodId();
//        String customerId = order.getStripeCustomerId();
//        if (pmId == null || pmId.isBlank() || customerId == null || customerId.isBlank()) {
//            return ResponseBuilder.build(
//                    HttpStatus.BAD_REQUEST,
//                    "No saved card on file. Please add a card or set a default card to proceed.",
//                    null
//            );
//        }
//
//        Stripe.apiKey = stripeSecretKey;
//        try {
//            long amountInCents = outstanding
//                    .multiply(BigDecimal.valueOf(100))
//                    .setScale(0, RoundingMode.HALF_UP)
//                    .longValueExact();
//
//            com.stripe.param.PaymentIntentCreateParams params =
//                    com.stripe.param.PaymentIntentCreateParams.builder()
//                            .setAmount(amountInCents)
//                            .setCurrency("usd")
//                            .setCustomer(customerId)
//                            .setPaymentMethod(pmId)
//                            .setConfirm(true)
//                            .setOffSession(true)
//                            .setDescription("Store-pickup balance at pickup")
//                            .putMetadata("orderId", String.valueOf(order.getId()))
//                            .putMetadata("orderItemId", String.valueOf(it.getId()))
//                            .build();
//
//            com.stripe.model.PaymentIntent pi = com.stripe.model.PaymentIntent.create(params);
//
//            if (!"succeeded".equals(pi.getStatus())) {
//                return ResponseBuilder.build(
//                        HttpStatus.PAYMENT_REQUIRED,
//                        "Card was declined. Please try again or update the card on file.",
//                        Map.of("stripeStatus", pi.getStatus())
//                );
//            }
//
//            order.setPaymentMethod(PaymentMethod.CARD_ON_FILE);
//            rentalOrderRepo.save(order);
//
//            return ResponseBuilder.build(
//                    HttpStatus.OK,
//                    "Balance collected successfully for the item.",
//                    Map.of(
//                            "amountCharged", outstanding,
//                            "paymentIntentId", pi.getId()
//                    )
//            );
//
//        } catch (Exception ex) {
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Stripe error while charging the saved card.",
//                    ex.getMessage()
//            );
//        }
//    }
//
//    @Override
//    @Transactional
//    public RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate) {
//        List<RentalOrderItem> list = itemsOf(orderId, itemId);
//        if (list.size() != 1) {
//            throw new InvalidRequestException("Invalid item reference.");
//        }
//        RentalOrderItem it = list.get(0);
//        if (!newReturnDate.isAfter(it.getReturnDate())) {
//            throw new InvalidDateRangeException("New return date must be after the current return date for this item.");
//        }
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
//
//        BigDecimal extraForItem = computeExtraForItem(it, newReturnDate, rateCfg);
//
//        it.setReturnDate(newReturnDate);
//        rentalOrderItemRepo.save(it);
//
//        RentalOrder order = it.getRentalOrder();
//        order.setTotalCost(order.getTotalCost().add(extraForItem));
//        order.setRentalStatus(RentalStatus.EXTENDED);
//        rentalOrderRepo.save(order);
//
//        return mapEntityToDto(order);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> closeRentalItem(Long orderId, Long itemId) {
//        List<RentalOrderItem> list = itemsOf(orderId, itemId);
//        if (list.size() != 1) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
//        }
//        RentalOrderItem it = list.get(0);
//
//        if (it.getItemStatus() != RentalStatus.RETURNED && it.getItemStatus() != RentalStatus.CANCELLED) {
//            return ResponseBuilder.build(
//                    HttpStatus.BAD_REQUEST,
//                    "Only items in RETURNED or CANCELLED status can be closed.",
//                    null
//            );
//        }
//
//        it.setItemStatus(RentalStatus.CLOSED);
//        rentalOrderItemRepo.save(it);
//
//        RentalOrder header = it.getRentalOrder();
//        List<RentalOrderItem> all = rentalOrderItemRepo.findByRentalOrder(header);
//        boolean allClosed = all.stream().allMatch(x -> x.getItemStatus() == RentalStatus.CLOSED);
//        if (allClosed) {
//            header.setRentalStatus(RentalStatus.CLOSED);
//        } else {
//            aggregateHeaderStatus(header);
//        }
//        rentalOrderRepo.save(header);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Item closed.", null);
//    }
//
//    private void updateItemStatus(RentalOrderItem item, RentalStatus newStatus) {
//        item.setItemStatus(newStatus);
//        rentalOrderItemRepo.save(item);
//
//        RentalOrder header = item.getRentalOrder();
//        aggregateHeaderStatus(header);
//        rentalOrderRepo.save(header);
//    }
//
//    private List<RentalOrderItem> itemsOf(Long orderId, Long itemId) {
//        RentalOrder order = rentalOrder(orderId);
//        if (itemId == null) {
//            return rentalOrderItemRepo.findByRentalOrder(order);
//        } else {
//            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
//                    .orElseThrow(() -> new RentalOrderItemNotFoundException(
//                            "Item " + itemId + " not found"));
//            if (!it.getRentalOrder().getId().equals(orderId))
//                throw new InvalidRequestException("Item does not belong to order");
//            return List.of(it);
//        }
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH &&
//                    it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not in a dispatchable state", null);
//
//            RentalStatus next = it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                    ? RentalStatus.OUT_FOR_DELIVERY
//                    : RentalStatus.READY_FOR_PICKUP;
//            updateItemStatus(it, next);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Dispatched", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item is not out for delivery", null);
//            updateItemStatus(it, RentalStatus.DELIVERED);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Delivery confirmed", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not ready for pickup", null);
//            updateItemStatus(it, RentalStatus.PICKED_UP);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Pickup confirmed", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.DELIVERED &&
//                    it.getItemStatus() != RentalStatus.PICKED_UP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Cannot start rental from current status", null);
//
//            updateItemStatus(it, RentalStatus.IN_RENTAL);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Rental started", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.IN_RENTAL &&
//                    it.getItemStatus() != RentalStatus.OVERDUE)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not in-rental / overdue", null);
//
//            it.setActualReturnDate(LocalDate.now(ZONE_ID));
//            it.setLateFee(calculateLateFeeForItem(it));
//            updateItemStatus(it, RentalStatus.RETURNED);
//
//            Product p = it.getProduct();
//            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//            productRepo.save(p);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Returned", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        if (targets.size() != 1) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
//        }
//
//        RentalOrderItem it = targets.get(0);
//        RentalOrder order = it.getRentalOrder();
//        if (it.getItemStatus() == RentalStatus.IN_RENTAL
//                || it.getItemStatus() == RentalStatus.DELIVERED
//                || it.getItemStatus() == RentalStatus.PICKED_UP
//                || it.getItemStatus() == RentalStatus.OVERDUE
//                || it.getItemStatus() == RentalStatus.RETURNED
//                || it.getItemStatus() == RentalStatus.CLOSED) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Item is no longer cancellable at this stage.", null);
//        }
//        ZonedDateTime now = ZonedDateTime.now(ZONE_ID);
//        BigDecimal lineTotal = Optional.ofNullable(it.getRentalPrice()).orElse(BigDecimal.ZERO);
//        BigDecimal paidNowForThisItem = (it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY)
//                ? lineTotal
//                : Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);
//
//        // CreatedAt as LocalDateTime
//        ZonedDateTime createdAt = Optional.ofNullable(order.getCreatedAt())
//                .map(dt -> dt.atZone(ZONE_ID))
//                .orElse(ZonedDateTime.now(ZONE_ID));
//
//        boolean within48hOfCreate = now.isBefore(createdAt.plusHours(48));
//
//        ZonedDateTime pickPlus24h = it.getRentalDate().atStartOfDay(ZONE_ID).plusHours(24);
//        boolean isNoShowAfterPickPlus24 =
//                now.isAfter(pickPlus24h) &&
//                        (it.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP
//                                || it.getItemStatus() == RentalStatus.READY_FOR_PICKUP
//                                || it.getItemStatus() == RentalStatus.PENDING_DISPATCH
//                                || it.getItemStatus() == RentalStatus.OUT_FOR_DELIVERY);
//
//        BigDecimal penalty;
//        BigDecimal refund;
//        String reason;
//
//        if (within48hOfCreate) {
//            penalty = BigDecimal.ZERO;
//            refund = paidNowForThisItem;
//            reason = "WITHIN_48H_FULL_REFUND";
//        } else {
//            BigDecimal nominalPenalty = lineTotal.multiply(CANCELLATION_PENALTY_PERCENT)
//                    .setScale(2, RoundingMode.HALF_UP);
//
//            penalty = nominalPenalty.min(paidNowForThisItem);
//            refund = paidNowForThisItem.subtract(penalty).max(BigDecimal.ZERO);
//
//            reason = isNoShowAfterPickPlus24 ? "NO_SHOW_24H_AFTER_PICKDATE" : "AFTER_48H_15_PERCENT";
//        }
//
//        try {
//            if (refund.compareTo(BigDecimal.ZERO) > 0 && order.getStripePaymentIntentId() != null) {
//                Stripe.apiKey = stripeSecretKey;
//                long refundCents = refund.multiply(BigDecimal.valueOf(100))
//                        .setScale(0, RoundingMode.HALF_UP).longValue();
//
//                RefundCreateParams params = RefundCreateParams.builder()
//                        .setPaymentIntent(order.getStripePaymentIntentId())
//                        .setAmount(refundCents)
//                        .build();
//                Refund.create(params);
//            }
//        } catch (Exception ex) {
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Failed to process refund for cancellation.",
//                    ex.getMessage()
//            );
//        }
//
//        Product p = it.getProduct();
//        p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//        productRepo.save(p);
//
//        updateItemStatus(it, RentalStatus.CANCELLED);
//
//        Map<String, Object> payload = new LinkedHashMap<>();
//        payload.put("itemId", it.getId());
//        payload.put("deliveryOption", it.getDeliveryOption().name());
//        payload.put("reason", reason);
//        payload.put("lineTotal", lineTotal.setScale(2, RoundingMode.HALF_UP));
//        payload.put("paidNowForThisItem", paidNowForThisItem.setScale(2, RoundingMode.HALF_UP));
//        payload.put("penaltyApplied", penalty.setScale(2, RoundingMode.HALF_UP));
//        payload.put("refundAmount", refund.setScale(2, RoundingMode.HALF_UP));
//
//        return ResponseBuilder.build(HttpStatus.OK, "Item cancelled with applied policy.", payload);
//    }
//
//    private static class WeeklyChargeResult {
//        BigDecimal totalForPeriod;
//    }
//
//    private WeeklyChargeResult calcWeeklyCharge(long weeks, BigDecimal base, BigDecimal step) {
//        WeeklyChargeResult res = new WeeklyChargeResult();
//        if (weeks <= 0) {
//            res.totalForPeriod = BigDecimal.ZERO;
//            return res;
//        }
//        BigDecimal total = BigDecimal.ZERO;
//        for (int i = 1; i <= weeks; i++) {
//            BigDecimal amt = base.add(step.multiply(BigDecimal.valueOf(i - 1L)));
//            total = total.add(amt);
//        }
//        res.totalForPeriod = total;
//        return res;
//    }
//
//    private BigDecimal findDeposit(String category) {
//        return costManagementRepo.findByCategoryIn(Set.of(category)).stream()
//                .filter(c -> category.equalsIgnoreCase(c.getCategory()))
//                .map(CostManagement::getSecurityDeposit)
//                .findFirst().orElse(BigDecimal.ZERO);
//    }
//
//    private void validateSlot(DeliverySlotConfig cfg, String label) {
//        if (label == null || label.isBlank()) {
//            throw new InvalidSlotLabelException("Time slot is required for home delivery");
//        }
//
//        LocalTime[] win = SlotLabelUtil.parseSlotLabel(label);
//        if (win[0].isBefore(cfg.getDeliveryServicesStartTime()) ||
//                win[1].isAfter(cfg.getDeliveryServicesEndTime())) {
//            throw new SlotOutOfServiceHoursException("Slot outside service hours");
//        }
//    }
//
//    private void aggregateHeaderStatus(RentalOrder header) {
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(header);
//
//        boolean anyPendingDisp = items.stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_DISPATCH);
//
//        boolean anyPendingPickup = items.stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP);
//
//        boolean anyInRentalPath = items.stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.IN_RENTAL
//                        || i.getItemStatus() == RentalStatus.OUT_FOR_DELIVERY
//                        || i.getItemStatus() == RentalStatus.DELIVERED
//                        || i.getItemStatus() == RentalStatus.PICKED_UP
//                        || i.getItemStatus() == RentalStatus.OVERDUE);
//
//        if (anyPendingDisp) {
//            header.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        } else if (anyPendingPickup) {
//            header.setRentalStatus(RentalStatus.PENDING_STORE_PICKUP);
//        } else if (anyInRentalPath) {
//            header.setRentalStatus(RentalStatus.IN_RENTAL);
//        } else {
//            header.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//    }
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
//        for (Driver d : drivers) {
//            boolean available = true;
//            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
//                if (!isDriverAvailableAtTime(d, day, start, end)) {
//                    available = false;
//                    break;
//                }
//            }
//            if (available) {
//                return d;
//            }
//        }
//        throw new DriverNotAvailableException("No drivers available for full period.");
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasGeneral = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> !date.isBefore(av.getAvailableFrom())
//                        && !date.isAfter(av.getAvailableTo())
//                        && !from.isBefore(av.getStartTime())
//                        && !to.isAfter(av.getEndTime()));
//        if (!hasGeneral) return false;
//
//        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom())
//                        && !date.isAfter(un.getUnavailableTo())
//                        && (un.getUnavailableFromTime() == null
//                        || un.getUnavailableToTime() == null
//                        || !(to.isBefore(un.getUnavailableFromTime())
//                        || from.isAfter(un.getUnavailableToTime()))
//                )
//                );
//        return !hasUnavailOverlap;
//    }
//
//    private BigDecimal calculateLateFeeForItem(RentalOrderItem item) {
//        if (item.getActualReturnDate() == null
//                || item.getActualReturnDate().isBefore(item.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(item.getReturnDate(), item.getActualReturnDate());
//        if (daysLate <= 0) return BigDecimal.ZERO;
//
//        long origDays = ChronoUnit.DAYS.between(item.getRentalDate(), item.getReturnDate()) + 1;
//        long origWeeks = (long) Math.ceil(origDays / 7.0);
//
//        BigDecimal totalBaseCost = Optional.ofNullable(item.getRentalPrice()).orElse(BigDecimal.ZERO);
//
//        BigDecimal weeklyCost = origWeeks > 0
//                ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
//                : totalBaseCost;
//
//        long weeksLate = (long) Math.ceil(daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;
//
//        return weeklyCost
//                .multiply(BigDecimal.valueOf(weeksLate))
//                .multiply(LATE_FEE_PERCENTAGE)
//                .setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private BigDecimal computeExtraForItem(RentalOrderItem it, LocalDate newReturnDate, WeeklyRateConfig rateCfg) {
//        BigDecimal base = rateCfg.getBaseWeekAmount();
//        BigDecimal step = rateCfg.getRecursiveAmount();
//
//        long originalDays = ChronoUnit.DAYS.between(it.getRentalDate(), it.getReturnDate()) + 1;
//        long originalWeeks = (long) Math.ceil(originalDays / 7.0);
//
//        long extraDays = ChronoUnit.DAYS.between(it.getReturnDate(), newReturnDate);
//        long extraWeeks = (long) Math.ceil(extraDays / 7.0);
//
//        BigDecimal extraForItem = BigDecimal.ZERO;
//        for (long w = originalWeeks + 1; w <= originalWeeks + extraWeeks; w++) {
//            BigDecimal weekCharge = base.add(step.multiply(BigDecimal.valueOf(w - 1)));
//            extraForItem = extraForItem.add(weekCharge);
//        }
//
//        BigDecimal cap = it.getProduct()
//                .getPrice()
//                .multiply(BigDecimal.valueOf(it.getQuantity()));
//        if (extraForItem.compareTo(cap) > 0) {
//            extraForItem = cap;
//        }
//        return extraForItem;
//    }
//
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            throw new InvalidRequestException("No store locations found to price delivery.");
//        }
//
//        StoreLocation nearestStore = storeLocations.stream()
//                .min(Comparator.comparingDouble(store ->
//                        calculateDistance(store.getLatitude(), store.getLongitude(),
//                                deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//                ))
//                .orElseThrow(() -> new InvalidRequestException("Cannot locate nearest store."));
//
//        double distance = calculateDistance(
//                nearestStore.getLatitude(), nearestStore.getLongitude(),
//                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//
//        return applicableRate
//                .map(DeliveryDistanceRate::getCharge)
//                .orElseThrow(() -> new InvalidRequestException(
//                        "No delivery rate configured for distance " + String.format(Locale.ROOT, "%.2f", distance) + " miles"));
//    }
//
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//        double a = Math.pow(Math.sin(dLat / 2), 2)
//                + Math.cos(rLat1) * Math.cos(rLat2)
//                * Math.pow(Math.sin(dLon / 2), 2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        return EARTH_RADIUS_MILES * c;
//    }
//
//    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(ro.getId());
//        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setTotalCost(ro.getTotalCost());
//        dto.setDeliveryStatus(ro.getRentalStatus());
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
//
//    /* =========================================================
//       ==                 BARCODE-FIRST ADDITIONS              ==
//       ========================================================= */
//
//    @Override
//    public ResponseEntity<SuccessResponse> getItemByBarcode(String code) {
//        return findByAnyBarcode(code)
//                .map(it -> ResponseBuilder.build(HttpStatus.OK, "Item found", renderItemPayload(it)))
//                .orElseGet(() -> ResponseBuilder.build(HttpStatus.NOT_FOUND, "No item for this barcode", null));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request) {
//        if (request == null || request.getCode() == null || request.getCode().isBlank()) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//        }
//        var opt = rentalOrderItemRepo.findByPickupBarcode(request.getCode().trim());
//        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//
//        RentalOrderItem it = opt.get();
//        if (it.getPickupBarcodeExpiresAt() != null && Instant.now().isAfter(it.getPickupBarcodeExpiresAt()))
//            return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Barcode expired", null);
//
//        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP && it.getItemStatus() != RentalStatus.READY_FOR_PICKUP)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
//
//        User customer = it.getRentalOrder().getUser();
//        if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
//            boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
//                    && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
//                    && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
//            if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
//            it.setPickedUpByName((request.getAltFirstName() == null ? "" : request.getAltFirstName()) + " " + (request.getAltLastName() == null ? "" : request.getAltLastName()));
//            it.setPickedUpByEmail(request.getAltEmail());
//        } else {
//            it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
//            it.setPickedUpByEmail(customer.getEmail());
//        }
//
//        it.setPickupScannedAt(Instant.now());
//        updateItemStatus(it, RentalStatus.PICKED_UP);
//        updateItemStatus(it, RentalStatus.IN_RENTAL);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL", renderItemPayload(it));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> scanDispatchByCode(String code) {
//        if (code == null || code.isBlank())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//
//        var opt = rentalOrderItemRepo.findByDispatchBarcode(code.trim());
//        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//        RentalOrderItem it = opt.get();
//
//        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
//        if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));
//
//        it.setDispatchScannedAt(Instant.now());
//        updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);
//
//        // Create a return barcode and email it to customer
//        String ret = genBarcodeUnique();
//        it.setReturnBarcode(ret);
//        it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
//        rentalOrderItemRepo.save(it);
//
//        try {
//            emailService.sendOutForDeliveryEmailWithBarcode(it.getRentalOrder().getUser(), it);
//        } catch (Exception ex) {
//            log.warn("Out-for-delivery email failed: {}", ex.getMessage());
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature) {
//        if (code == null || code.isBlank())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//
//        var opt = findByAnyBarcode(code);
//        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//        RentalOrderItem it = opt.get();
//
//        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a home-delivery item", renderItemPayload(it));
//        if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be OUT_FOR_DELIVERY for proof", renderItemPayload(it));
//        if (photo == null || photo.isEmpty())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Proof photo required", null);
//
//        try {
//            String photoUrl = s3Service.uploadFile(photo, "delivery-proofs");
//            String sigUrl = (signature != null && !signature.isEmpty()) ? s3Service.uploadFile(signature, "delivery-proofs") : null;
//
//            it.setDeliveryProofPhotoUrl(photoUrl);
//            it.setDeliveryProofSignatureUrl(sigUrl);
//            it.setDeliveredAt(Instant.now());
//            updateItemStatus(it, RentalStatus.DELIVERED);
//            updateItemStatus(it, RentalStatus.IN_RENTAL);
//
//            Map<String, Object> payload = renderItemPayload(it);
//            payload.put("photoUrl", photoUrl);
//            payload.put("signatureUrl", sigUrl);
//            return ResponseBuilder.build(HttpStatus.OK, "Proof saved → DELIVERED → IN_RENTAL", payload);
//        } catch (Exception e) {
//            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR, "S3 upload failed", e.getMessage());
//        }
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> scanReturnByCode(String code) {
//        if (code == null || code.isBlank())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//
//        String c = code.trim();
//        var itOpt = rentalOrderItemRepo.findByReturnBarcode(c);
//        if (itOpt.isEmpty()) itOpt = rentalOrderItemRepo.findByPickupBarcode(c);
//        if (itOpt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//
//        RentalOrderItem it = itOpt.get();
//        Instant now = Instant.now();
//        Instant exp = (it.getReturnBarcode() != null && it.getReturnBarcode().equals(c)) ? it.getReturnBarcodeExpiresAt() : it.getPickupBarcodeExpiresAt();
//        if (exp != null && now.isAfter(exp)) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Barcode expired", null);
//
//        if (it.getItemStatus() != RentalStatus.IN_RENTAL && it.getItemStatus() != RentalStatus.DELIVERED)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be IN_RENTAL/DELIVERED", renderItemPayload(it));
//
//        it.setReturnScannedAt(now);
//        it.setActualReturnDate(LocalDate.now(TZ));
//        it.setLateFee(calculateLateFeeForItem(it));
//        updateItemStatus(it, RentalStatus.RETURNED);
//        updateItemStatus(it, RentalStatus.CLOSED);
//
//        Product p = it.getProduct();
//        p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//        productRepo.save(p);
//
//        it.setReturnBarcodeExpiresAt(now);
//        it.setPickupBarcodeExpiresAt(now);
//        rentalOrderItemRepo.save(it);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Returned → CLOSED", renderItemPayload(it));
//    }
//
//    /* ===================== Driver location & ETA ===================== */
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> updateDriverLocation(Long driverId, Double lat, Double lon) {
//        Driver driver = rentalDriver(driverId);
//        driver.setLastKnownLatitude(lat);
//        driver.setLastKnownLongitude(lon);
//        driver.setLastLocationAt(Instant.now());
//        driverRepo.save(driver);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver location updated", Map.of("driverId", driverId));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> computeEtaByBarcode(String code) {
//        var itOpt = findByAnyBarcode(code);
//        if (itOpt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//        RentalOrderItem it = itOpt.get();
//
//        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY || it.getDeliveryAddress() == null || it.getDriver() == null)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "ETA is only for active home deliveries with driver", renderItemPayload(it));
//
//        Driver d = it.getDriver();
//        Double fromLat = d.getLastKnownLatitude(), fromLon = d.getLastKnownLongitude();
//        if (fromLat == null || fromLon == null) {
//            StoreLocation nearest = storeLocationRepo.findAll().stream().min(
//                    Comparator.comparingDouble(s -> calculateDistance(s.getLatitude(), s.getLongitude(),
//                            it.getDeliveryAddress().getLatitude(), it.getDeliveryAddress().getLongitude())))
//                    .orElse(null);
//            if (nearest == null) return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No origin for ETA", null);
//            fromLat = nearest.getLatitude();
//            fromLon = nearest.getLongitude();
//        }
//
//        double miles = calculateDistance(fromLat, fromLon, it.getDeliveryAddress().getLatitude(), it.getDeliveryAddress().getLongitude());
//        double minutes = (miles / 25.0) * 60.0; // average speed 25 mph
//        Map<String, Object> payload = renderItemPayload(it);
//        payload.put("distanceMiles", String.format("%.2f", miles));
//        payload.put("etaMinutes", Math.round(minutes));
//        return ResponseBuilder.build(HttpStatus.OK, "ETA computed", payload);
//    }

    /* ========================= Admin helpers ========================= */

//    @Override
//    public ResponseEntity<SuccessResponse> resendBarcodeEmailByCode(String code, String type) {
//        var itOpt = findByAnyBarcode(code);
//        if (itOpt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//        RentalOrderItem it = itOpt.get();
//        User user = it.getRentalOrder().getUser();
//
//        if ("pickup".equalsIgnoreCase(type)) {
//            if (it.getPickupBarcode() == null) return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No pickup barcode", null);
//            emailService.sendStorePickupBarcodeEmail(user, it);
//            return ResponseBuilder.build(HttpStatus.OK, "Pickup barcode re-sent", null);
//        }
//        if ("return".equalsIgnoreCase(type)) {
//            if (it.getReturnBarcode() == null) return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "No return barcode", null);
//            emailService.sendOutForDeliveryEmailWithBarcode(user, it);
//            return ResponseBuilder.build(HttpStatus.OK, "Return barcode re-sent", null);
//        }
//        return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "type must be 'pickup' or 'return'", null);
//    }
//}


//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.stripe.model.Refund;
//import com.stripe.param.RefundCreateParams;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.PaymentMethod;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import com.rental.util.SlotLabelUtil;
//import com.stripe.Stripe;
//import jakarta.persistence.criteria.*;
//import jakarta.validation.Valid;
//import org.hibernate.Hibernate;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.data.domain.*;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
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
//    @Autowired private WeeklyRateConfigRepository weeklyRateConfigRepo;
//    @Autowired private CartItemRepository cartItemRepo;
//    @Autowired private UserRepository userRepo;
//    @Autowired private ProductRepository productRepo;
//    @Autowired private RentalOrderRepository rentalOrderRepo;
//    @Autowired private RentalOrderItemRepository rentalOrderItemRepo;
//    @Autowired private DeliveryAddressRepository deliveryAddressRepo;
//    @Autowired private DriverRepository driverRepo;
//    @Autowired private StoreLocationRepository storeLocationRepo;
//    @Autowired private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//    @Autowired private EmailService emailService;
//    @Autowired private CostManagementRepository costManagementRepo;
//    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    private static final BigDecimal LATE_FEE_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
//    
//    private static final BigDecimal CANCELLATION_PENALTY_PERCENT = new BigDecimal("0.15");
//
//
//    @Value("${stripe.secret.key}")
//    private String stripeSecretKey;
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {
//    	
//    	boolean consent = Boolean.TRUE.equals(req.getCardOnFileConsent());
//
//        log.info("Initiating rental order for user {}", req.getUserId());
//
//        if (req.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
//
//        User user = userRepo.findById(req.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//        }
//
//        Map<Long, CartItem> cartMap = cartItems.stream()
//                .collect(Collectors.toMap(ci -> ci.getProduct().getId(), ci -> ci));
//
//        if (req.getItems() == null || req.getItems().isEmpty()) {
//            throw new InvalidRequestException("At least one item is required");
//        }
//        Set<Long> requestedIds = new HashSet<>();
//        for (ItemRequest itemReq : req.getItems()) {
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            if (ci == null) {
//                throw new InvalidRequestException("Product " + itemReq.getProductId() + " not in cart");
//            }
//            int sumQty = itemReq.getFulfillments().stream()
//                    .mapToInt(FulfillmentRequest::getQuantity)
//                    .sum();
//            if (sumQty != ci.getQuantity()) {
//                throw new InvalidRequestException(
//                        "Total fulfillment quantities (" + sumQty +
//                                ") must equal cart quantity (" + ci.getQuantity() +
//                                ") for product " + itemReq.getProductId());
//            }
//            requestedIds.add(itemReq.getProductId());
//        }
//        if (!requestedIds.equals(cartMap.keySet())) {
//            Set<Long> missing = new HashSet<>(cartMap.keySet());
//            missing.removeAll(requestedIds);
//            throw new InvalidRequestException("Missing cart items in request: " + missing);
//        }
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
//        DeliverySlotConfig slotCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot config not found"));
//
//        Set<String> categories = cartItems.stream()
//                .map(ci -> ci.getProduct().getCategory())
//                .collect(Collectors.toSet());
//        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);
//
//        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;
//
//        BigDecimal totalRental = BigDecimal.ZERO;
//        BigDecimal totalDeposit = BigDecimal.ZERO;
//        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;
//
//        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();
//
//        for (ItemRequest itemReq : req.getItems()) {
//
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            Product prod = ci.getProduct();
//
//            BigDecimal depositPerUnit = depositConfigs.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
//                    .map(CostManagement::getSecurityDeposit)
//                    .findFirst()
//                    .orElse(BigDecimal.ZERO);
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//            	
//            	
//            	if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate())) {
//            	    throw new InvalidDateRangeException("Rental date must be on/before return date");
//            	}
//            	if (f.getQuantity() <= 0) {
//            	    throw new InvalidRequestException("Quantity must be greater than zero");
//            	}
//                int qty = f.getQuantity();
//
//                long weeks = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                WeeklyChargeResult wcr = calcWeeklyCharge(
//                        weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//                BigDecimal weeklyCharge = wcr.totalForPeriod;
//
//                BigDecimal deliveryCharge = BigDecimal.ZERO;
//                double distanceMiles = 0D;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                	validateSlot(slotCfg, f.getDeliveryTimeSlotLabel());
//                    LocalTime[] slotTimes = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    if (slotTimes[0].isBefore(slotCfg.getDeliveryServicesStartTime()) ||
//                            slotTimes[1].isAfter(slotCfg.getDeliveryServicesEndTime())) {
//                        throw new InvalidSlotLabelException("Time slot outside service hours");
//                    }
//
//                    DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() ->
//                                    new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//
//                    deliveryCharge = calculateDeliveryChargeForAddress(addr);
//
//                    Optional<StoreLocation> nearest = storeLocationRepo.findAll().stream()
//                            .min(Comparator.comparingDouble(s ->
//                                    calculateDistance(s.getLatitude(), s.getLongitude(),
//                                            addr.getLatitude(), addr.getLongitude())));
//
//                    if (nearest.isPresent()) {
//                        distanceMiles = calculateDistance(
//                                nearest.get().getLatitude(), nearest.get().getLongitude(),
//                                addr.getLatitude(), addr.getLongitude());
//                    }
//                }
//
//                BigDecimal rentalPerUnit = weeklyCharge.add(depositPerUnit).add(deliveryCharge);
//                BigDecimal cappedPerUnit = rentalPerUnit.compareTo(prod.getPrice()) > 0
//                        ? prod.getPrice()
//                        : rentalPerUnit;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalHomeDeliveryAmount = totalHomeDeliveryAmount
//                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
//                } else {
//                    totalStorePickupAmount = totalStorePickupAmount
//                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
//                    totalStorePickupDeposit = totalStorePickupDeposit
//                            .add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//
//                totalRental = totalRental.add(weeklyCharge.multiply(BigDecimal.valueOf(qty)));
//                totalDeposit = totalDeposit.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                totalDeliveryCharge = totalDeliveryCharge.add(deliveryCharge.multiply(BigDecimal.valueOf(qty)));
//
//                String key = prod.getId()
//                        + "|" + f.getRentalDate() + "-" + f.getReturnDate()
//                        + "|" + f.getDeliveryOption()
//                        + "|" + (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                        ? f.getDeliveryAddressId() + "/" + f.getDeliveryTimeSlotLabel()
//                        : f.getStoreLocationId());
//
//                if (!agg.containsKey(key)) {
//
//                    Map<String, Object> row = new LinkedHashMap<>();
//                    row.put("productId", prod.getId());
//                    row.put("productName", prod.getName());
//                    row.put("productImages", prod.getImages());
//                    row.put("productCategory", prod.getCategory());
//                    row.put("productRentalDate", f.getRentalDate());
//                    row.put("productReturnDate", f.getReturnDate());
//                    row.put("productRentalWeeks", weeks);
//                    row.put("productPrice", prod.getPrice());
//                    row.put("productDeliveryOption", f.getDeliveryOption());
//
//                    row.put("productWeeklyCharge", weeklyCharge);
//                    row.put("productSecurityDeposit", depositPerUnit);
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productDeliveryCharge", deliveryCharge);
//                        row.put("productDistanceMiles",
//                                BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
//                    }
//
//                    row.put("productTotalWeeklyCharge",
//                            weeklyCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalSecurityDeposit",
//                            depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productTotalDeliveryCharge",
//                                deliveryCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    	
//                    	DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                    		    .orElseThrow(() -> new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//                    		row.put("productDeliveryAddress", Map.of(
//                    		        "street", addr.getStreet(),
//                    		        "city", addr.getCity(),
//                    		        "state", addr.getState(),
//                    		        "zipCode", addr.getZipCode()));
//                    	
//                        row.put("productDeliveryTimeSlotLabel", f.getDeliveryTimeSlotLabel());
//                    } else {                    	
//                    	StoreLocation sl = storeLocationRepo.findById(f.getStoreLocationId())
//                    		    .orElseThrow(() -> new StoreNotFoundException("Store not found: " + f.getStoreLocationId()));
//                    		row.put("storeLocation", Map.of(
//                    		        "storeName", sl.getName(),
//                    		        "storeAddress", sl.getAddress(),
//                    		        "pickupInstructions", "Collect at " + sl.getName() + ", " + sl.getAddress() + "; pay at pickup"));
//                    	
//                    }
//
//                    row.put("productQuantity", qty);
//
//                    row.put("productTotalAmount",
//                            prod.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalRentalAmount",
//                            rentalPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productRentalFinalPrice",
//                            cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//
//                    
//                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                        if (consent) {
//                            row.put("payNowForProductStorePickup",
//                                depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                            row.put("dueAmountForProductStorePickup",
//                                cappedPerUnit.subtract(depositPerUnit)
//                                    .multiply(BigDecimal.valueOf(qty))
//                                    .setScale(2, RoundingMode.HALF_UP));
//                        } else {
//                            row.put("payNowForProductStorePickup",
//                                cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                            row.put("dueAmountForProductStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
//                        }
//                    }
//
//
//                    agg.put(key, row);
//
//                } else {
//                    Map<String, Object> row = agg.get(key);
//
//                    int prevQty = ((Number) row.get("productQuantity")).intValue();
//                    row.put("productQuantity", prevQty + qty);
//
//                    BigDecimal prevW = new BigDecimal(row.get("productTotalWeeklyCharge").toString());
//                    row.put("productTotalWeeklyCharge",
//                            prevW.add(weeklyCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevDep = new BigDecimal(row.get("productTotalSecurityDeposit").toString());
//                    row.put("productTotalSecurityDeposit",
//                            prevDep.add(depositPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        BigDecimal prevDel = new BigDecimal(row.get("productTotalDeliveryCharge").toString());
//                        row.put("productTotalDeliveryCharge",
//                                prevDel.add(deliveryCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    BigDecimal prevRent = new BigDecimal(row.get("productTotalRentalAmount").toString());
//                    row.put("productTotalRentalAmount",
//                            prevRent.add(rentalPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevFinal = new BigDecimal(row.get("productRentalFinalPrice").toString());
//                    row.put("productRentalFinalPrice",
//                            prevFinal.add(cappedPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//                }
//            }
//        }
//
//        List<Map<String, Object>> rentalItems = new ArrayList<>(agg.values());
//
//        BigDecimal grandTotal = rentalItems.stream()
//                .map(u -> new BigDecimal(u.get("productRentalFinalPrice").toString()))
//                .reduce(BigDecimal.ZERO, BigDecimal::add)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        boolean hasHomeDelivery = totalHomeDeliveryAmount.compareTo(BigDecimal.ZERO) > 0;
//        boolean hasStorePickup = totalStorePickupAmount.compareTo(BigDecimal.ZERO) > 0;
//
//        Map<String, Object> respData = new LinkedHashMap<>();
//        respData.put("rentalItems", rentalItems);
//        respData.put("totalWeeklyCharge", totalRental.setScale(2, RoundingMode.HALF_UP));
//        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));
//
//        if (hasHomeDelivery) {
//            respData.put("totalDeliveryCharge", totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalHomeDeliveryAmount", totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (hasStorePickup) {
//            respData.put("totalStorePickupAmount", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalPayNowForStorePickup", totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalDueAmountForStorePickup",
//                    totalStorePickupAmount.subtract(totalStorePickupDeposit)
//                            .setScale(2, RoundingMode.HALF_UP));
//        }
//        respData.put("totalAmount", grandTotal);
//
//        BigDecimal payNowTotal = BigDecimal.ZERO;
//        if (hasHomeDelivery) {
//            payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
//        }
//        if (hasStorePickup) {
//            payNowTotal = payNowTotal.add(consent ? totalStorePickupDeposit : totalStorePickupAmount);
//            if (consent) {
//                respData.put("totalDueAmountForStorePickup",
//                    totalStorePickupAmount.subtract(totalStorePickupDeposit).setScale(2, RoundingMode.HALF_UP));
//            } else {
//                respData.put("totalDueAmountForStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
//            }
//        }
//
//        respData.put("cardOnFileConsent", consent);
//        respData.put("payNowTotalAmount", payNowTotal.setScale(2, RoundingMode.HALF_UP));
//
//
//        return ResponseBuilder.build(HttpStatus.OK, "Order Summary", respData);
//    }
//    	
//    
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long userId,
//            BigDecimal amountPaid,
//            String sessionId,
//            String paymentIntentId,
//            String paymentMethodId,
//            String stripeCustomerId,        
//            Boolean cardOnFileConsent,     
//            List<ItemRequest> items){
//    	
//    	boolean consent = Boolean.TRUE.equals(cardOnFileConsent);
//
//    	if (rentalOrderRepo.existsByStripeSessionId(sessionId)) {
//    	    throw new InvalidRequestException("Order already exists for this Stripe session.");
//    	}
//    	
//    	
//    	Objects.requireNonNull(amountPaid, "amountPaid must not be null");
//
//
//        if (items == null || items.isEmpty()) {
//            throw new InvalidRequestException("Fulfilment list empty");
//        }
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new UserNotFoundException("User " + userId + " not found"));
//
//        WeeklyRateConfig rateConfig = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config missing"));
//        DeliverySlotConfig slotConfig = getDeliverySlotConfig();
//
//        RentalOrder orderHeader = new RentalOrder();
//        orderHeader.setUser(user);
//        orderHeader.setStripeSessionId(sessionId);
//        orderHeader.setStripePaymentIntentId(paymentIntentId);
//        orderHeader.setStripeCustomerId(stripeCustomerId);
//        orderHeader.setCardOnFileConsent(consent);
//        orderHeader.setStripePaymentMethodId(consent ? paymentMethodId : null);
//
//        orderHeader.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        orderHeader.setCreatedAt(Instant.now());
//        rentalOrderRepo.save(orderHeader);
//
//        BigDecimal totalWeeklyRentalCharge = BigDecimal.ZERO;
//        BigDecimal totalSecurityDepositForOrder = BigDecimal.ZERO;
//        BigDecimal totalDeliveryChargeForOrder = BigDecimal.ZERO;
//
//        BigDecimal totalPayNowForHomeDelivery = BigDecimal.ZERO;
//        BigDecimal totalFinalPriceForStorePickup = BigDecimal.ZERO;
//        BigDecimal totalDepositForStorePickup = BigDecimal.ZERO;
//
//        Map<Long, Product> productByIdCache = new HashMap<>();
//        List<Map<String, Object>> emailSummaryLines = new ArrayList<>();
//
//        StoreLocation firstStorePickupLocation = null;
//        Driver firstAssignedDriver = null;        
//
//        for (ItemRequest itemReq : items) {
//
//            Product product = productByIdCache.computeIfAbsent(
//                    itemReq.getProductId(),
//                    pid -> productRepo.findById(pid)
//                            .orElseThrow(() -> new InvalidRequestException("Product " + pid + " missing"))
//            );
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//            	
//            	if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate())) {
//            	    throw new InvalidDateRangeException("Rental date must be on/before return date");
//            	}
//            	if (f.getQuantity() <= 0) {
//            	    throw new InvalidRequestException("Quantity must be greater than zero");
//            	}
//
//            	
//                long rentalWeeksForThisFulfillment = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                BigDecimal weeklyChargeForThisPeriod =
//                        calcWeeklyCharge(
//                                rentalWeeksForThisFulfillment,
//                                rateConfig.getBaseWeekAmount(),
//                                rateConfig.getRecursiveAmount()
//                        ).totalForPeriod;
//
//                BigDecimal depositPerUnitForCategory = findDeposit(product.getCategory());
//                BigDecimal deliveryChargePerUnit = BigDecimal.ZERO;
//
//                Driver chosenDriver = null;
//                
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    validateSlot(slotConfig, f.getDeliveryTimeSlotLabel());
//
//                    DeliveryAddress address = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() -> new AddressNotFoundException("Address " + f.getDeliveryAddressId()));
//
//                    deliveryChargePerUnit = calculateDeliveryChargeForAddress(address);
//                    
//                    
//
//                    LocalTime[] timeWindow = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    try {
//                        chosenDriver = findAndAssignDriverForOrder(
//                                f.getRentalDate(), f.getReturnDate(), timeWindow[0], timeWindow[1]);
//                        if (firstAssignedDriver == null) firstAssignedDriver = chosenDriver;
//                    } catch (DriverNotAvailableException ignore) {
//                    	log.error("Driver Not Available : {}",ignore.getMessage());
//                    }
//
//                } else {
//                    if (firstStorePickupLocation == null) {
//                        firstStorePickupLocation = storeLocationRepo.findById(f.getStoreLocationId())
//                                .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()));
//                    }
//                }
//
//                BigDecimal finalUnitPriceCappedAtProductPrice = weeklyChargeForThisPeriod
//                        .add(depositPerUnitForCategory)
//                        .add(deliveryChargePerUnit)
//                        .min(product.getPrice());
//
//                int quantity = f.getQuantity();
//                BigDecimal lineFinalPrice = finalUnitPriceCappedAtProductPrice.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal lineSecurityDeposit = depositPerUnitForCategory.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal lineDeliveryCharge = deliveryChargePerUnit.multiply(BigDecimal.valueOf(quantity));
//
//                RentalOrderItem orderItem = new RentalOrderItem();
//                orderItem.setRentalOrder(orderHeader);
//                orderItem.setProduct(product);
//                orderItem.setQuantity(quantity);
//                orderItem.setRentalPrice(lineFinalPrice);
//                orderItem.setSecurityDeposit(lineSecurityDeposit);
//                orderItem.setRentalDate(f.getRentalDate());
//                orderItem.setReturnDate(f.getReturnDate());
//                orderItem.setDeliveryOption(f.getDeliveryOption());
//                orderItem.setDeliveryTimeSlotLabel(f.getDeliveryTimeSlotLabel());
//                orderItem.setDriver(chosenDriver);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    orderItem.setDeliveryAddress(deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId()));
//                    orderItem.setItemStatus(RentalStatus.PENDING_DISPATCH);
//                } else {
//                    StoreLocation store = storeLocationRepo.findById(f.getStoreLocationId())
//                            .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()));
//                    orderItem.setStoreLocation(store);
//                    orderItem.setItemStatus(RentalStatus.PENDING_STORE_PICKUP);
//                }
//                
//                int qty = f.getQuantity();
//                if (product.getAvailableQuantity() < qty) {
//                    throw new InvalidRequestException("Insufficient stock for product " + product.getId());
//                }
//                
//                rentalOrderItemRepo.save(orderItem);
//                
//                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
//                productRepo.save(product);
//
//                totalWeeklyRentalCharge = totalWeeklyRentalCharge.add(weeklyChargeForThisPeriod.multiply(BigDecimal.valueOf(quantity)));
//                totalSecurityDepositForOrder = totalSecurityDepositForOrder.add(lineSecurityDeposit);
//                totalDeliveryChargeForOrder = totalDeliveryChargeForOrder.add(lineDeliveryCharge);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalPayNowForHomeDelivery = totalPayNowForHomeDelivery.add(lineFinalPrice);
//                } else {
//                    totalFinalPriceForStorePickup = totalFinalPriceForStorePickup.add(lineFinalPrice);
//                    totalDepositForStorePickup = totalDepositForStorePickup.add(lineSecurityDeposit);
//                }
//
//                String deliveryAddressLine = null;
//                String storeLocationLine   = null;
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    DeliveryAddress da = deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId());
//                    deliveryAddressLine = String.format("%s, %s, %s %s",
//                            da.getStreet(), da.getCity(), da.getState(), da.getZipCode());
//                } else {
//                    StoreLocation s = storeLocationRepo.getReferenceById(f.getStoreLocationId());
//                    storeLocationLine = String.format("%s, %s", s.getName(), s.getAddress());
//                }
//                Map<String, Object> line = new LinkedHashMap<>();
//                line.put("productId",            product.getId());
//                line.put("productName",          product.getName());
//                line.put("quantity",             quantity);
//                line.put("rentalDate",           f.getRentalDate().toString());
//                line.put("returnDate",           f.getReturnDate().toString());
//                line.put("deliveryOption",       f.getDeliveryOption().name());
//                line.put("timeSlotLabel",        f.getDeliveryTimeSlotLabel() == null ? "" : f.getDeliveryTimeSlotLabel());
//                line.put("deliveryAddressLine",  deliveryAddressLine == null ? "" : deliveryAddressLine);
//                line.put("storeLocationLine",    storeLocationLine == null ? "" : storeLocationLine);
//                line.put("weeklyPerUnit",        weeklyChargeForThisPeriod.setScale(2, RoundingMode.HALF_UP));
//                line.put("depositPerUnit",       depositPerUnitForCategory.setScale(2, RoundingMode.HALF_UP));
//                line.put("deliveryPerUnit",      deliveryChargePerUnit.setScale(2, RoundingMode.HALF_UP));
//                line.put("lineFinalPrice",       lineFinalPrice.setScale(2, RoundingMode.HALF_UP));
//
//                emailSummaryLines.add(line);
//            }
//        }
//
//        
//        BigDecimal amountPaidNow = totalPayNowForHomeDelivery
//                .add(consent ? totalDepositForStorePickup : totalFinalPriceForStorePickup)
//                .setScale(2, RoundingMode.HALF_UP);
//
//
//        BigDecimal fullOrderValue = totalPayNowForHomeDelivery
//                .add(totalFinalPriceForStorePickup)
//                .setScale(2, RoundingMode.HALF_UP);
//        
//        if (amountPaid.setScale(2, RoundingMode.HALF_UP).compareTo(amountPaidNow) != 0) {
//            throw new PaymentAmountMismatchException(
//                "Stripe amount mismatch. Paid: " + amountPaid.setScale(2, RoundingMode.HALF_UP)
//                + ", expected: " + amountPaidNow);
//        }
//        orderHeader.setTotalCost(fullOrderValue);
//        orderHeader.setAmountPaidAtCheckout(amountPaidNow);
//
//        aggregateHeaderStatus(orderHeader);
//        rentalOrderRepo.save(orderHeader);
//
//        cartItemRepo.deleteByUser(user);
//
//        try {
//            emailService.sendOrderConfirmationEmail(
//                    user.getEmail(),
//                    orderHeader,
//                    emailSummaryLines,
//                    totalDeliveryChargeForOrder,
//                    totalSecurityDepositForOrder,
//                    null,
//                    firstStorePickupLocation, 
//                    firstAssignedDriver     
//            );
//
//            if (firstAssignedDriver != null) {
//                emailService.sendDriverAssignmentEmail(
//                        firstAssignedDriver.getEmail(),
//                        orderHeader,
//                        user);
//            }
//        } catch (Exception ex) {
//            log.error("E-mail send failed for order {} : {}", orderHeader.getId(), ex.getMessage());
//        }
//
//        return Map.of(
//                "orderId", orderHeader.getId(),
//                "status", orderHeader.getRentalStatus(),
//                "items", orderHeader.getRentalOrderItems().stream()
//                        .map(ri -> Map.of(
//                                "itemId", ri.getId(),
//                                "status", ri.getItemStatus(),
//                                "driverId", ri.getDriver() != null ? ri.getDriver().getId() : null))
//                        .toList()
//        );
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
//        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
//        }
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd = cfg.getDeliveryServicesEndTime();
//        int interval = cfg.getSlotInterval();
//
//        Map<String, Set<LocalTime>> pointsByDate = new LinkedHashMap<>();
//        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//            pointsByDate.put(d.toString(), new TreeSet<>());
//        }
//
//        for (Driver driver : drivers) {
//            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//                LocalTime current = serviceStart;
//                Set<LocalTime> possible = pointsByDate.get(d.toString());
//                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                    LocalTime s = current;
//                    LocalTime e = s.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, d, s, e)) {
//                        possible.add(s);
//                    }
//                    current = e;
//                }
//            }
//        }
//
//        Map<String, List<Map<String, LocalTime>>> finalMap = new LinkedHashMap<>();
//        for (var entry : pointsByDate.entrySet()) {
//            List<Map<String, LocalTime>> list = new ArrayList<>();
//            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
//            if (!sorted.isEmpty()) {
//                List<LocalTime[]> merged = new ArrayList<>();
//                LocalTime cs = sorted.get(0);
//                LocalTime ce = cs.plusMinutes(cfg.getSlotInterval());
//                for (int i = 1; i < sorted.size(); i++) {
//                    LocalTime ns = sorted.get(i);
//                    if (ns.equals(ce)) {
//                        ce = ce.plusMinutes(cfg.getSlotInterval());
//                    } else {
//                        merged.add(new LocalTime[]{cs, ce});
//                        cs = ns;
//                        ce = ns.plusMinutes(cfg.getSlotInterval());
//                    }
//                }
//                merged.add(new LocalTime[]{cs, ce});
//
//                for (LocalTime[] m : merged) {
//                    LocalTime start = m[0];
//                    while (start.isBefore(m[1])) {
//                        LocalTime end = start.plusMinutes(cfg.getSlotInterval());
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
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd = cfg.getDeliveryServicesEndTime();
//        int interval = cfg.getSlotInterval();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            List<Map<String, LocalTime>> slots = new ArrayList<>();
//            LocalTime cur = serviceStart;
//            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
//                LocalTime s = cur;
//                LocalTime e = s.plusMinutes(interval);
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
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots in range for driver.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Driver time slots retrieved.", result);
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
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId,
//            LocalDate rentalDate, LocalDate returnDate
//    ) {
//        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(direction), sortBy));
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            if (status != null && !status.isEmpty()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            if (userId != null) {
//                preds.add(cb.equal(root.get("user").get("id"), userId));
//            }
//            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
//            if (driverId != null) {
//                preds.add(cb.equal(itemsJoin.get("driver").get("id"), driverId));
//            }
//            if (rentalDate != null) {
//                preds.add(cb.greaterThanOrEqualTo(itemsJoin.get("rentalDate"), rentalDate));
//            }
//            if (returnDate != null) {
//                preds.add(cb.lessThanOrEqualTo(itemsJoin.get("returnDate"), returnDate));
//            }
//            query.distinct(true);
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
//        resp.put("currentPage", pageRes.getNumber());
//        resp.put("totalItems", pageRes.getTotalElements());
//        resp.put("totalPages", pageRes.getTotalPages());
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
//    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
//        List<Map<String, Object>> timings = new ArrayList<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime start = cfg.getDeliveryServicesStartTime();
//        LocalTime end = cfg.getDeliveryServicesEndTime();
//        int interval = cfg.getSlotInterval();
//
//        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
//            for (Driver driver : drivers) {
//                LocalTime cur = start;
//                while (!cur.plusMinutes(interval).isAfter(end)) {
//                    LocalTime s = cur;
//                    LocalTime e = s.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, date, s, e)) {
//                        Map<String, Object> map = new HashMap<>();
//                        map.put("date", date.toString());
//                        map.put("driverId", driver.getId());
//                        map.put("startTime", s);
//                        map.put("endTime", e);
//                        timings.add(map);
//                    }
//                    cur = e;
//                }
//            }
//        }
//
//        timings.sort(Comparator
//                .comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
//                .thenComparing(m -> (LocalTime) m.get("startTime"))
//                .thenComparing(m -> (Long) m.get("driverId"))
//        );
//
//        return timings;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        int interval = cfg.getSlotInterval();
//        LocalTime slotStart = cfg.getDeliveryServicesStartTime();
//        LocalTime slotEnd = cfg.getDeliveryServicesEndTime();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            List<Map<String, LocalTime>> slotList = new ArrayList<>();
//            LocalTime cur = slotStart;
//            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
//                LocalTime s = cur;
//                LocalTime e = s.plusMinutes(interval);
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
//            return ResponseBuilder.build(HttpStatus.OK,
//                    "No slots available in selected range.",
//                    Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Available delivery slots fetched successfully",
//                result);
//    }
//
//    @Override
//    public Map<String, Object> generateReport(LocalDate startDate,
//                                              LocalDate endDate,
//                                              String status) {
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
//            preds.add(cb.between(itemsJoin.get("rentalDate"), startDate, endDate));
//            if (status != null && !status.isBlank()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            query.distinct(true);
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//
//        List<RentalOrder> orders = rentalOrderRepo.findAll(spec);
//        long totalOrders = orders.size();
//        BigDecimal totalRevenue = orders.stream()
//                .map(RentalOrder::getTotalCost)
//                .reduce(BigDecimal.ZERO, BigDecimal::add)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        Map<String, Long> byStatus = orders.stream()
//                .collect(Collectors.groupingBy(o -> o.getRentalStatus().name(), Collectors.counting()));
//
//        return Map.of(
//                "totalOrders", totalOrders,
//                "totalRevenue", totalRevenue,
//                "ordersByStatus", byStatus,
//                "orders", orders.stream()
//                        .map(this::mapEntityToDto)
//                        .collect(Collectors.toList())
//        );
//    }
//
//    @Override
//    @Transactional
//    public void closeRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
//
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(order);
//
//        boolean allReturnOrCancelled = items.stream()
//                .allMatch(i -> i.getItemStatus() == RentalStatus.RETURNED
//                        || i.getItemStatus() == RentalStatus.CANCELLED
//                        || i.getItemStatus() == RentalStatus.CLOSED);
//
//        if (!allReturnOrCancelled) {
//            throw new InvalidRequestException("All items must be RETURNED or CANCELLED before closing the order.");
//        }
//
//        items.stream()
//                .filter(i -> i.getItemStatus() != RentalStatus.CLOSED)
//                .forEach(i -> {
//                    i.setItemStatus(RentalStatus.CLOSED);
//                    rentalOrderItemRepo.save(i);
//                });
//
//        order.setRentalStatus(RentalStatus.CLOSED);
//        rentalOrderRepo.save(order);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId) {
//
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RentalOrderNotFoundException("Rental Order Not Found"));
//
//        List<RentalOrderItem> list = itemsOf(orderId, itemId);
//        if (list.size() != 1) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
//        }
//        RentalOrderItem it = list.get(0);
//
//        if (it.getDeliveryOption() != DeliveryOption.STORE_PICKUP) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a STORE_PICKUP item.", null);
//        }
//        if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item is not in READY_FOR_PICKUP state.", null);
//        }
//
//        if (!Boolean.TRUE.equals(order.getCardOnFileConsent())) {
//            return ResponseBuilder.build(
//                    HttpStatus.OK,
//                    "Nothing left to pay (no card on file; full store-pickup amount collected at checkout).",
//                    Map.of("amountCharged", 0)
//            );
//        }
//
//        BigDecimal deposit = Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);
//        BigDecimal outstanding = it.getRentalPrice().subtract(deposit).setScale(2, RoundingMode.HALF_UP);
//
//        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
//            return ResponseBuilder.build(HttpStatus.OK, "Nothing left to pay.", Map.of("amountCharged", 0));
//        }
//
//        String pmId = order.getStripePaymentMethodId();
//        String customerId = order.getStripeCustomerId();
//        if (pmId == null || pmId.isBlank() || customerId == null || customerId.isBlank()) {
//            return ResponseBuilder.build(
//                    HttpStatus.BAD_REQUEST,
//                    "No saved card on file. Please add a card or set a default card to proceed.",
//                    null
//            );
//        }
//
//        Stripe.apiKey = stripeSecretKey;
//        try {
//            long amountInCents = outstanding
//                    .multiply(BigDecimal.valueOf(100))
//                    .setScale(0, RoundingMode.HALF_UP)
//                    .longValueExact();
//
//            com.stripe.param.PaymentIntentCreateParams params =
//                    com.stripe.param.PaymentIntentCreateParams.builder()
//                            .setAmount(amountInCents)
//                            .setCurrency("usd")
//                            .setCustomer(customerId)   
//                            .setPaymentMethod(pmId)  
//                            .setConfirm(true)
//                            .setOffSession(true)
//                            .setDescription("Store-pickup balance at pickup")
//                            .putMetadata("orderId", String.valueOf(order.getId()))
//                            .putMetadata("orderItemId", String.valueOf(it.getId()))
//                            .build();
//
//            com.stripe.model.PaymentIntent pi = com.stripe.model.PaymentIntent.create(params);
//
//            if (!"succeeded".equals(pi.getStatus())) {
//                return ResponseBuilder.build(
//                        HttpStatus.PAYMENT_REQUIRED,
//                        "Card was declined. Please try again or update the card on file.",
//                        Map.of("stripeStatus", pi.getStatus())
//                );
//            }
//
//            order.setPaymentMethod(PaymentMethod.CARD_ON_FILE);
//            rentalOrderRepo.save(order);
//
//            return ResponseBuilder.build(
//                    HttpStatus.OK,
//                    "Balance collected successfully for the item.",
//                    Map.of(
//                            "amountCharged", outstanding,
//                            "paymentIntentId", pi.getId()
//                    )
//            );
//
//        } catch (Exception ex) {
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Stripe error while charging the saved card.",
//                    ex.getMessage()
//            );
//        }
//    }
//
//
//    @Override
//    @Transactional
//    public RentalOrderDTO extendRentalItem(Long orderId, Long itemId, LocalDate newReturnDate) {
//        List<RentalOrderItem> list = itemsOf(orderId, itemId);
//        if (list.size() != 1) {
//            throw new InvalidRequestException("Invalid item reference.");
//        }
//        RentalOrderItem it = list.get(0);
//        if (!newReturnDate.isAfter(it.getReturnDate())) {
//            throw new InvalidDateRangeException("New return date must be after the current return date for this item.");
//        }
//
//        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
//
//        BigDecimal extraForItem = computeExtraForItem(it, newReturnDate, rateCfg);
//
//        it.setReturnDate(newReturnDate);
//        rentalOrderItemRepo.save(it);
//
//        RentalOrder order = it.getRentalOrder();
//        order.setTotalCost(order.getTotalCost().add(extraForItem));
//        order.setRentalStatus(RentalStatus.EXTENDED);
//        rentalOrderRepo.save(order);
//
//        return mapEntityToDto(order);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> closeRentalItem(Long orderId, Long itemId) {
//        List<RentalOrderItem> list = itemsOf(orderId, itemId);
//        if (list.size() != 1) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
//        }
//        RentalOrderItem it = list.get(0);
//
//        if (it.getItemStatus() != RentalStatus.RETURNED && it.getItemStatus() != RentalStatus.CANCELLED) {
//            return ResponseBuilder.build(
//                    HttpStatus.BAD_REQUEST,
//                    "Only items in RETURNED or CANCELLED status can be closed.",
//                    null
//            );
//        }
//
//        it.setItemStatus(RentalStatus.CLOSED);
//        rentalOrderItemRepo.save(it);
//
//        RentalOrder header = it.getRentalOrder();
//        List<RentalOrderItem> all = rentalOrderItemRepo.findByRentalOrder(header);
//        boolean allClosed = all.stream().allMatch(x -> x.getItemStatus() == RentalStatus.CLOSED);
//        if (allClosed) {
//            header.setRentalStatus(RentalStatus.CLOSED);
//        } else {
//            aggregateHeaderStatus(header);
//        }
//        rentalOrderRepo.save(header);
//
//        return ResponseBuilder.build(HttpStatus.OK, "Item closed.", null);
//    }
//    
//    private void updateItemStatus(RentalOrderItem item, RentalStatus newStatus) {
//        item.setItemStatus(newStatus);
//        rentalOrderItemRepo.save(item);
//
//        RentalOrder header = item.getRentalOrder();
//        aggregateHeaderStatus(header);
//        rentalOrderRepo.save(header);
//    }
//
//    private List<RentalOrderItem> itemsOf(Long orderId, Long itemId) {
//        RentalOrder order = rentalOrder(orderId);
//        if (itemId == null) {
//            return rentalOrderItemRepo.findByRentalOrder(order);
//        } else {
//            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
//                    .orElseThrow(() -> new RentalOrderItemNotFoundException(
//                            "Item " + itemId + " not found"));
//            if (!it.getRentalOrder().getId().equals(orderId))
//                throw new InvalidRequestException("Item does not belong to order");
//            return List.of(it);
//        }
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH &&
//                    it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not in a dispatchable state", null);
//
//            RentalStatus next = it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                    ? RentalStatus.OUT_FOR_DELIVERY
//                    : RentalStatus.READY_FOR_PICKUP;
//            updateItemStatus(it, next);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Dispatched", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item is not out for delivery", null);
//            updateItemStatus(it, RentalStatus.DELIVERED);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Delivery confirmed", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not ready for pickup", null);
//            updateItemStatus(it, RentalStatus.PICKED_UP);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Pickup confirmed", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.DELIVERED &&
//                    it.getItemStatus() != RentalStatus.PICKED_UP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Cannot start rental from current status", null);
//
//            updateItemStatus(it, RentalStatus.IN_RENTAL);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Rental started", null);
//    }
//
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.IN_RENTAL &&
//                    it.getItemStatus() != RentalStatus.OVERDUE)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not in-rental / overdue", null);
//
//            it.setActualReturnDate(LocalDate.now(ZONE_ID));
//            it.setLateFee(calculateLateFeeForItem(it));
//            updateItemStatus(it, RentalStatus.RETURNED);
//
//            Product p = it.getProduct();
//            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//            productRepo.save(p);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Returned", null);
//    }
//
//    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId) {
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        if (targets.size() != 1) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", null);
//        }
//
//        RentalOrderItem it = targets.get(0);
//        RentalOrder order = it.getRentalOrder();
//        if (it.getItemStatus() == RentalStatus.IN_RENTAL
//                || it.getItemStatus() == RentalStatus.DELIVERED
//                || it.getItemStatus() == RentalStatus.PICKED_UP
//                || it.getItemStatus() == RentalStatus.OVERDUE
//                || it.getItemStatus() == RentalStatus.RETURNED
//                || it.getItemStatus() == RentalStatus.CLOSED) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Item is no longer cancellable at this stage.", null);
//        }
//        ZonedDateTime now = ZonedDateTime.now(ZONE_ID);
//        BigDecimal lineTotal = Optional.ofNullable(it.getRentalPrice()).orElse(BigDecimal.ZERO);
//        BigDecimal paidNowForThisItem = (it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY)
//                ? lineTotal
//                : Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);
//
////        ZonedDateTime createdAt = ZonedDateTime.ofInstant(
////                Optional.ofNullable(order.getCreatedAt()).orElse(Instant.now()), ZONE_ID);
//        
//     // BEFORE (Instant):
//     // ZonedDateTime createdAt = ZonedDateTime.ofInstant(
////              Optional.ofNullable(order.getCreatedAt()).orElse(Instant.now()), ZONE_ID);
//
//     // AFTER (LocalDateTime):
//     ZonedDateTime createdAt = Optional.ofNullable(order.getCreatedAt())
//             .map(dt -> dt.atZone(ZONE_ID))
//             .orElse(ZonedDateTime.now(ZONE_ID));
//
//        
//
//        boolean within48hOfCreate = now.isBefore(createdAt.plusHours(48));
//
//        ZonedDateTime pickPlus24h = it.getRentalDate().atStartOfDay(ZONE_ID).plusHours(24);
//        boolean isNoShowAfterPickPlus24 =
//                now.isAfter(pickPlus24h) &&
//                (it.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP
//                 || it.getItemStatus() == RentalStatus.READY_FOR_PICKUP
//                 || it.getItemStatus() == RentalStatus.PENDING_DISPATCH
//                 || it.getItemStatus() == RentalStatus.OUT_FOR_DELIVERY);
//
//        BigDecimal penalty;
//        BigDecimal refund;
//        String reason;
//
//        if (within48hOfCreate) {
//            penalty = BigDecimal.ZERO;
//            refund  = paidNowForThisItem;
//            reason  = "WITHIN_48H_FULL_REFUND";
//        } else {
//            BigDecimal nominalPenalty = lineTotal.multiply(CANCELLATION_PENALTY_PERCENT)
//                    .setScale(2, RoundingMode.HALF_UP);
//
//            penalty = nominalPenalty.min(paidNowForThisItem);
//            refund  = paidNowForThisItem.subtract(penalty).max(BigDecimal.ZERO);
//
//            reason = isNoShowAfterPickPlus24 ? "NO_SHOW_24H_AFTER_PICKDATE" : "AFTER_48H_15_PERCENT";
//        }
//
//        try {
//            if (refund.compareTo(BigDecimal.ZERO) > 0 && order.getStripePaymentIntentId() != null) {
//                Stripe.apiKey = stripeSecretKey;
//                long refundCents = refund.multiply(BigDecimal.valueOf(100))
//                        .setScale(0, RoundingMode.HALF_UP).longValue();
//
//                RefundCreateParams params = RefundCreateParams.builder()
//                        .setPaymentIntent(order.getStripePaymentIntentId())
//                        .setAmount(refundCents)
//                        .build();
//                Refund.create(params);
//            }
//        } catch (Exception ex) {
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Failed to process refund for cancellation.",
//                    ex.getMessage()
//            );
//        }
//
//        Product p = it.getProduct();
//        p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//        productRepo.save(p);
//
//        updateItemStatus(it, RentalStatus.CANCELLED);
//
//        Map<String, Object> payload = new LinkedHashMap<>();
//        payload.put("itemId", it.getId());
//        payload.put("deliveryOption", it.getDeliveryOption().name());
//        payload.put("reason", reason);
//        payload.put("lineTotal", lineTotal.setScale(2, RoundingMode.HALF_UP));
//        payload.put("paidNowForThisItem", paidNowForThisItem.setScale(2, RoundingMode.HALF_UP));
//        payload.put("penaltyApplied", penalty.setScale(2, RoundingMode.HALF_UP));
//        payload.put("refundAmount", refund.setScale(2, RoundingMode.HALF_UP));
//
//        return ResponseBuilder.build(HttpStatus.OK, "Item cancelled with applied policy.", payload);
//    }
//
//
//    private static class WeeklyChargeResult {
//        BigDecimal totalForPeriod;
//    }
//
//    private WeeklyChargeResult calcWeeklyCharge(long weeks, BigDecimal base, BigDecimal step) {
//        WeeklyChargeResult res = new WeeklyChargeResult();
//        if (weeks <= 0) {
//            res.totalForPeriod = BigDecimal.ZERO;
//            return res;
//        }
//        BigDecimal total = BigDecimal.ZERO;
//        for (int i = 1; i <= weeks; i++) {
//            BigDecimal amt = base.add(step.multiply(BigDecimal.valueOf(i - 1L)));
//            total = total.add(amt);
//        }
//        res.totalForPeriod = total;
//        return res;
//    }
//
//    private BigDecimal findDeposit(String category) {
//        return costManagementRepo.findByCategoryIn(Set.of(category)).stream()
//                .filter(c -> category.equalsIgnoreCase(c.getCategory()))
//                .map(CostManagement::getSecurityDeposit)
//                .findFirst().orElse(BigDecimal.ZERO);
//    }
//
//    private void validateSlot(DeliverySlotConfig cfg, String label) {
//    	if (label == null || label.isBlank()) {
//    	    throw new InvalidSlotLabelException("Time slot is required for home delivery");
//    	}
//
//        LocalTime[] win = SlotLabelUtil.parseSlotLabel(label);
//        if (win[0].isBefore(cfg.getDeliveryServicesStartTime()) ||
//                win[1].isAfter(cfg.getDeliveryServicesEndTime())) {
//            throw new SlotOutOfServiceHoursException("Slot outside service hours");
//        }
//    }
//    
//
//    private void aggregateHeaderStatus(RentalOrder header) {
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(header);
//
//        boolean anyPendingDisp = items.stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_DISPATCH);
//
//        boolean anyPendingPickup = items.stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP);
//
//        boolean anyInRentalPath = items.stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.IN_RENTAL
//                        || i.getItemStatus() == RentalStatus.OUT_FOR_DELIVERY
//                        || i.getItemStatus() == RentalStatus.DELIVERED
//                        || i.getItemStatus() == RentalStatus.PICKED_UP
//                        || i.getItemStatus() == RentalStatus.OVERDUE);
//
//        if (anyPendingDisp) {
//            header.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        } else if (anyPendingPickup) {
//            header.setRentalStatus(RentalStatus.PENDING_STORE_PICKUP);
//        } else if (anyInRentalPath) {
//            header.setRentalStatus(RentalStatus.IN_RENTAL);
//        } else {
//            header.setRentalStatus(RentalStatus.CONFIRMED);
//        }
//    }
//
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
//        for (Driver d : drivers) {
//            boolean available = true;
//            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
//                if (!isDriverAvailableAtTime(d, day, start, end)) {
//                    available = false;
//                    break;
//                }
//            }
//            if (available) {
//                return d;
//            }
//        }
//        throw new DriverNotAvailableException("No drivers available for full period.");
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasGeneral = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> !date.isBefore(av.getAvailableFrom())
//                        && !date.isAfter(av.getAvailableTo())
//                        && !from.isBefore(av.getStartTime())
//                        && !to.isAfter(av.getEndTime()));
//        if (!hasGeneral) return false;
//
//        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom())
//                        && !date.isAfter(un.getUnavailableTo())
//                        && (un.getUnavailableFromTime() == null
//                        || un.getUnavailableToTime() == null
//                        || !(to.isBefore(un.getUnavailableFromTime())
//                        || from.isAfter(un.getUnavailableToTime()))
//                )
//                );
//        return !hasUnavailOverlap;
//    }
//
//    private BigDecimal calculateLateFeeForItem(RentalOrderItem item) {
//        if (item.getActualReturnDate() == null
//                || item.getActualReturnDate().isBefore(item.getReturnDate())) {
//            return BigDecimal.ZERO;
//        }
//        long daysLate = ChronoUnit.DAYS.between(item.getReturnDate(), item.getActualReturnDate());
//        if (daysLate <= 0) return BigDecimal.ZERO;
//
//        long origDays = ChronoUnit.DAYS.between(item.getRentalDate(), item.getReturnDate()) + 1;
//        long origWeeks = (long) Math.ceil(origDays / 7.0);
//
//        BigDecimal totalBaseCost = Optional.ofNullable(item.getRentalPrice()).orElse(BigDecimal.ZERO);
//
//        BigDecimal weeklyCost = origWeeks > 0
//                ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
//                : totalBaseCost;
//
//        long weeksLate = (long) Math.ceil(daysLate / 7.0);
//        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;
//
//        return weeklyCost
//                .multiply(BigDecimal.valueOf(weeksLate))
//                .multiply(LATE_FEE_PERCENTAGE)
//                .setScale(2, RoundingMode.HALF_UP);
//    }
//
//    private BigDecimal computeExtraForItem(RentalOrderItem it, LocalDate newReturnDate, WeeklyRateConfig rateCfg) {
//        BigDecimal base = rateCfg.getBaseWeekAmount();
//        BigDecimal step = rateCfg.getRecursiveAmount();
//
//        long originalDays = ChronoUnit.DAYS.between(it.getRentalDate(), it.getReturnDate()) + 1;
//        long originalWeeks = (long) Math.ceil(originalDays / 7.0);
//
//        long extraDays = ChronoUnit.DAYS.between(it.getReturnDate(), newReturnDate);
//        long extraWeeks = (long) Math.ceil(extraDays / 7.0);
//
//        BigDecimal extraForItem = BigDecimal.ZERO;
//        for (long w = originalWeeks + 1; w <= originalWeeks + extraWeeks; w++) {
//            BigDecimal weekCharge = base.add(step.multiply(BigDecimal.valueOf(w - 1)));
//            extraForItem = extraForItem.add(weekCharge);
//        }
//
//        BigDecimal cap = it.getProduct()
//                .getPrice()
//                .multiply(BigDecimal.valueOf(it.getQuantity()));
//        if (extraForItem.compareTo(cap) > 0) {
//            extraForItem = cap;
//        }
//        return extraForItem;
//    }
//
//
//    private BigDecimal calculateDeliveryChargeForAddress(DeliveryAddress deliveryAddress) {
//        List<StoreLocation> storeLocations = storeLocationRepo.findAll();
//        if (storeLocations.isEmpty()) {
//            throw new InvalidRequestException("No store locations found to price delivery.");
//        }
//
//        StoreLocation nearestStore = storeLocations.stream()
//                .min(Comparator.comparingDouble(store ->
//                        calculateDistance(store.getLatitude(), store.getLongitude(),
//                                deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//                ))
//                .orElseThrow(() -> new InvalidRequestException("Cannot locate nearest store."));
//
//        double distance = calculateDistance(
//                nearestStore.getLatitude(), nearestStore.getLongitude(),
//                deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//                .filter(rate -> distance <= rate.getMaxMiles())
//                .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//
//        return applicableRate
//                .map(DeliveryDistanceRate::getCharge)
//                .orElseThrow(() -> new InvalidRequestException(
//                        "No delivery rate configured for distance " + String.format(Locale.ROOT, "%.2f", distance) + " miles"));
//    }
//
//
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//        double a = Math.pow(Math.sin(dLat / 2), 2)
//                + Math.cos(rLat1) * Math.cos(rLat2)
//                * Math.pow(Math.sin(dLon / 2), 2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        return EARTH_RADIUS_MILES * c;
//    }
//
//    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(ro.getId());
//        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setTotalCost(ro.getTotalCost());
//        dto.setDeliveryStatus(ro.getRentalStatus());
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


//=====================ABOVE ONE IS OK============================

//
//package com.rental.serviceimpl;
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.PaymentMethod;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.DeliveryAddressService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import com.rental.util.SlotLabelUtil;
//import com.stripe.Stripe;
//
//import jakarta.persistence.criteria.Predicate;
//import jakarta.validation.Valid;
//import org.hibernate.Hibernate;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.beans.factory.annotation.Value;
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
//    @Autowired private WeeklyRateConfigRepository weeklyRateConfigRepo;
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
//    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
//    
//    @Value("${stripe.secret.key}") 
//    private String stripeSecretKey;
//    
//    
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {
//
//        log.info("Initiating rental order for user {}", req.getUserId());
//
//        if (req.getUserId() == null) {
//            throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//        }
//
//        User user = userRepo.findById(req.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) {
//            throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//        }
//
//        Map<Long, CartItem> cartMap = cartItems.stream()
//                .collect(Collectors.toMap(ci -> ci.getProduct().getId(), ci -> ci));
//
//        if (req.getItems() == null || req.getItems().isEmpty()) {
//            throw new InvalidRequestException("At least one item is required");
//        }
//        Set<Long> requestedIds = new HashSet<>();
//        for (ItemRequest itemReq : req.getItems()) {
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            if (ci == null) {
//                throw new InvalidRequestException("Product " + itemReq.getProductId() + " not in cart");
//            }
//            int sumQty = itemReq.getFulfillments().stream()
//                                .mapToInt(FulfillmentRequest::getQuantity)
//                                .sum();
//            if (sumQty != ci.getQuantity()) {
//                throw new InvalidRequestException(
//                        "Total fulfillment quantities (" + sumQty +
//                        ") must equal cart quantity (" + ci.getQuantity() +
//                        ") for product " + itemReq.getProductId());
//            }
//            requestedIds.add(itemReq.getProductId());
//        }
//        if (!requestedIds.equals(cartMap.keySet())) {
//            Set<Long> missing = new HashSet<>(cartMap.keySet());
//            missing.removeAll(requestedIds);
//            throw new InvalidRequestException("Missing cart items in request: " + missing);
//        }
//        WeeklyRateConfig   rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
//        DeliverySlotConfig slotCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot config not found"));
//
//        Set<String> categories = cartItems.stream()
//                .map(ci -> ci.getProduct().getCategory())
//                .collect(Collectors.toSet());
//        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);
//
//        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupAmount  = BigDecimal.ZERO;
//        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;
//
//        BigDecimal totalRental         = BigDecimal.ZERO;
//        BigDecimal totalDeposit        = BigDecimal.ZERO;
//        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;
//
//        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();
//
//        for (ItemRequest itemReq : req.getItems()) {
//
//            CartItem ci   = cartMap.get(itemReq.getProductId());
//            Product  prod = ci.getProduct();
//
//            BigDecimal depositPerUnit = depositConfigs.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
//                    .map(CostManagement::getSecurityDeposit)
//                    .findFirst()
//                    .orElse(BigDecimal.ZERO);
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//
//                int qty = f.getQuantity();
//
//                long weeks = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                WeeklyChargeResult wcr = calcWeeklyCharge(
//                        weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//                BigDecimal weeklyCharge = wcr.totalForPeriod;
//
//                BigDecimal deliveryCharge = BigDecimal.ZERO;   
//                double     distanceMiles  = 0D;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//
//                    LocalTime[] slotTimes = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    if (slotTimes[0].isBefore(slotCfg.getDeliveryServicesStartTime()) ||
//                        slotTimes[1].isAfter(slotCfg.getDeliveryServicesEndTime())) {
//                        throw new InvalidSlotLabelException("Time slot outside service hours");
//                    }
//
//                    DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() ->
//                                    new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//
//                    deliveryCharge = calculateDeliveryChargeForAddress(addr);
//
//                    Optional<StoreLocation> nearest = storeLocationRepo.findAll().stream()
//                            .min(Comparator.comparingDouble(s ->
//                                    calculateDistance(s.getLatitude(), s.getLongitude(),
//                                                      addr.getLatitude(), addr.getLongitude())));
//                    
//                    System.out.println("Nearest Store in HomeDelivery :"+nearest.get());
//                    if (nearest.isPresent()) {
//                        distanceMiles = calculateDistance(
//                                nearest.get().getLatitude(),  nearest.get().getLongitude(),
//                                addr.getLatitude(),           addr.getLongitude());
//                        System.out.println("DistanceMiles for HomeDelivery :"+distanceMiles);
//                    }
//                }
//
//                BigDecimal rentalPerUnit = weeklyCharge.add(depositPerUnit).add(deliveryCharge); 
//                BigDecimal cappedPerUnit = rentalPerUnit.compareTo(prod.getPrice()) > 0
//                        ? prod.getPrice()
//                        : rentalPerUnit;                                                           
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalHomeDeliveryAmount = totalHomeDeliveryAmount
//                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
//                } else {
//                    totalStorePickupAmount = totalStorePickupAmount
//                            .add(cappedPerUnit.multiply(BigDecimal.valueOf(qty)));
//                    totalStorePickupDeposit = totalStorePickupDeposit
//                            .add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                }
//
//                totalRental         = totalRental.add(weeklyCharge.multiply(BigDecimal.valueOf(qty)));
//                totalDeposit        = totalDeposit.add(depositPerUnit.multiply(BigDecimal.valueOf(qty)));
//                totalDeliveryCharge = totalDeliveryCharge.add(deliveryCharge.multiply(BigDecimal.valueOf(qty)));
//
//                String key = prod.getId()
//                        + "|" + f.getRentalDate() + "-" + f.getReturnDate()
//                        + "|" + f.getDeliveryOption()
//                        + "|" + (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                                 ? f.getDeliveryAddressId() + "/" + f.getDeliveryTimeSlotLabel()
//                                 : f.getStoreLocationId());
//
//                if (!agg.containsKey(key)) {
//
//                    Map<String, Object> row = new LinkedHashMap<>();
//                    row.put("productId",               prod.getId());
//                    row.put("productName",             prod.getName());
//                    row.put("productImages",           prod.getImages());
//                    row.put("productCategory",         prod.getCategory());
//                    row.put("productRentalDate",       f.getRentalDate());
//                    row.put("productReturnDate",       f.getReturnDate());
//                    row.put("productRentalWeeks",      weeks);
//                    row.put("productPrice",            prod.getPrice());
//                    row.put("productDeliveryOption",   f.getDeliveryOption());
//
//                    row.put("productWeeklyCharge",     weeklyCharge);
//                    row.put("productSecurityDeposit",  depositPerUnit);
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productDeliveryCharge",   deliveryCharge);
//                        row.put("productDistanceMiles",
//                                BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
//                    }
//
//                    row.put("productTotalWeeklyCharge",
//                            weeklyCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalSecurityDeposit",
//                            depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productTotalDeliveryCharge",
//                                deliveryCharge.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId()).get();
//                        row.put("productDeliveryAddress", Map.of(
//                                "street",  addr.getStreet(),
//                                "city",    addr.getCity(),
//                                "state",   addr.getState(),
//                                "zipCode", addr.getZipCode()));
//                        row.put("productDeliveryTimeSlotLabel", f.getDeliveryTimeSlotLabel());
//                    } else {
//                        StoreLocation sl = storeLocationRepo.findById(f.getStoreLocationId()).get();
//                        row.put("storeLocation", Map.of(
//                                "storeName",        sl.getName(),
//                                "storeAddress",     sl.getAddress(),
//                                "pickupInstructions",
//                                "Collect at " + sl.getName() + ", " + sl.getAddress() + "; pay at pickup"));
//                    }
//
//                    row.put("productQuantity", qty);
//
//                    row.put("productTotalAmount",
//                            prod.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalRentalAmount",
//                            rentalPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                    row.put("productRentalFinalPrice",
//                            cappedPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                        row.put("payNowForProductStorePickup",
//                                depositPerUnit.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//                        row.put("dueAmountForProductStorePickup",
//                                cappedPerUnit.subtract(depositPerUnit)
//                                             .multiply(BigDecimal.valueOf(qty))
//                                             .setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    agg.put(key, row);
//
//                } else {
//                    Map<String, Object> row = agg.get(key);
//
//                    int prevQty = ((Number) row.get("productQuantity")).intValue();
//                    row.put("productQuantity", prevQty + qty);
//
//                    BigDecimal prevW = new BigDecimal(row.get("productTotalWeeklyCharge").toString());
//                    row.put("productTotalWeeklyCharge",
//                            prevW.add(weeklyCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevDep = new BigDecimal(row.get("productTotalSecurityDeposit").toString());
//                    row.put("productTotalSecurityDeposit",
//                            prevDep.add(depositPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        BigDecimal prevDel = new BigDecimal(row.get("productTotalDeliveryCharge").toString());
//                        row.put("productTotalDeliveryCharge",
//                                prevDel.add(deliveryCharge.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    BigDecimal prevRent = new BigDecimal(row.get("productTotalRentalAmount").toString());
//                    row.put("productTotalRentalAmount",
//                            prevRent.add(rentalPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevFinal = new BigDecimal(row.get("productRentalFinalPrice").toString());
//                    row.put("productRentalFinalPrice",
//                            prevFinal.add(cappedPerUnit.multiply(BigDecimal.valueOf(qty))).setScale(2, RoundingMode.HALF_UP));
//                }
//            }
//        }
//
//        List<Map<String, Object>> rentalItems = new ArrayList<>(agg.values());
//
//        BigDecimal grandTotal = rentalItems.stream()
//                .map(u -> new BigDecimal(u.get("productRentalFinalPrice").toString()))
//                .reduce(BigDecimal.ZERO, BigDecimal::add)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        boolean hasHomeDelivery = totalHomeDeliveryAmount.compareTo(BigDecimal.ZERO) > 0;
//        boolean hasStorePickup  = totalStorePickupAmount.compareTo(BigDecimal.ZERO) > 0;
//
//        Map<String, Object> respData = new LinkedHashMap<>();
//        respData.put("rentalItems",          rentalItems);
//        respData.put("totalWeeklyCharge",    totalRental.setScale(2, RoundingMode.HALF_UP));
//        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));
//
//        if (hasHomeDelivery) {
//            respData.put("totalDeliveryCharge",      totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalHomeDeliveryAmount",  totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (hasStorePickup) {
//            respData.put("totalStorePickupAmount",   totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalPayNowForStorePickup",totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalDueAmountForStorePickup",
//                         totalStorePickupAmount.subtract(totalStorePickupDeposit)
//                                               .setScale(2, RoundingMode.HALF_UP));
//        }
//        respData.put("totalAmount",          grandTotal);
//        BigDecimal payNowTotal = BigDecimal.ZERO;
//        if (hasHomeDelivery) payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
//        if (hasStorePickup)  payNowTotal = payNowTotal.add(totalStorePickupDeposit);
//        respData.put("payNowTotalAmount", payNowTotal.setScale(2, RoundingMode.HALF_UP));
//
//        return ResponseBuilder.build(HttpStatus.OK, "Order Summary", respData);
//    }
//    private BigDecimal findDeposit(String category) {
//        return costManagementRepo.findByCategoryIn(Set.of(category)).stream()
//                .filter(c -> category.equalsIgnoreCase(c.getCategory()))
//                .map(CostManagement::getSecurityDeposit)
//                .findFirst().orElse(BigDecimal.ZERO);
//    }
//
//    private void validateSlot(DeliverySlotConfig cfg, String label) {
//        LocalTime[] win = SlotLabelUtil.parseSlotLabel(label);
//        if (win[0].isBefore(cfg.getDeliveryServicesStartTime()) ||
//            win[1].isAfter(cfg.getDeliveryServicesEndTime())) {
//            throw new SlotOutOfServiceHoursException("Slot outside service hours");
//        }
//    }
//
//    private void aggregateHeaderStatus(RentalOrder header) {
//        boolean anyPendingDisp   = header.getRentalOrderItems().stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_DISPATCH);
//        boolean anyPendingPickup = header.getRentalOrderItems().stream()
//                .anyMatch(i -> i.getItemStatus() == RentalStatus.PENDING_STORE_PICKUP);
//
//        if (anyPendingDisp)      header.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        else if (anyPendingPickup) header.setRentalStatus(RentalStatus.PENDING_STORE_PICKUP);
//        else                       header.setRentalStatus(RentalStatus.CONFIRMED);
//    }
//
//    
//    @Override
//    @Transactional
//    public Map<String, Object> createAndConfirmRentalOrderAfterPayment(
//            Long              userId,
//            BigDecimal        amountPaid,
//            String            sessionId,
//            String            paymentIntentId,
//            String            paymentMethodId,
//            List<ItemRequest> items) {
//
//        if (items == null || items.isEmpty()) {
//            throw new InvalidRequestException("Fulfilment list empty");
//        }
//
//        User user = userRepo.findById(userId)
//                .orElseThrow(() -> new UserNotFoundException("User " + userId + " not found"));
//
//        WeeklyRateConfig rateConfig = weeklyRateConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config missing"));
//        DeliverySlotConfig slotConfig = getDeliverySlotConfig();
//
//        RentalOrder orderHeader = new RentalOrder();
//        orderHeader.setUser(user);
//        orderHeader.setStripeSessionId(sessionId);
//        orderHeader.setStripePaymentIntentId(paymentIntentId);
//        orderHeader.setStripePaymentMethodId(paymentMethodId);
//        orderHeader.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        rentalOrderRepo.save(orderHeader);
//
//        BigDecimal totalWeeklyRentalCharge          = BigDecimal.ZERO;
//        BigDecimal totalSecurityDepositForOrder     = BigDecimal.ZERO;
//        BigDecimal totalDeliveryChargeForOrder      = BigDecimal.ZERO;
//
//        BigDecimal totalPayNowForHomeDelivery       = BigDecimal.ZERO; 
//        BigDecimal totalFinalPriceForStorePickup    = BigDecimal.ZERO; 
//        BigDecimal totalDepositForStorePickup       = BigDecimal.ZERO; 
//
//        Map<Long, Product> productByIdCache = new HashMap<>();
//        List<Map<String, Object>> emailSummaryLines = new ArrayList<>();
//
//        StoreLocation firstStorePickupLocation = null;
//        Driver firstAssignedDriver      = null;
//
//        for (ItemRequest itemReq : items) {
//
//            Product product = productByIdCache.computeIfAbsent(
//                    itemReq.getProductId(),
//                    pid -> productRepo.findById(pid)
//                            .orElseThrow(() -> new InvalidRequestException("Product " + pid + " missing"))
//            );
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//                long rentalWeeksForThisFulfillment = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                BigDecimal weeklyChargeForThisPeriod =
//                        calcWeeklyCharge(
//                                rentalWeeksForThisFulfillment,
//                                rateConfig.getBaseWeekAmount(),
//                                rateConfig.getRecursiveAmount()
//                        ).totalForPeriod;
//
//                BigDecimal depositPerUnitForCategory = findDeposit(product.getCategory());
//                BigDecimal deliveryChargePerUnit     = BigDecimal.ZERO;
//
//                Driver chosenDriver = null;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    validateSlot(slotConfig, f.getDeliveryTimeSlotLabel());
//
//                    DeliveryAddress address = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() -> new AddressNotFoundException("Address " + f.getDeliveryAddressId()));
//                    deliveryChargePerUnit = calculateDeliveryChargeForAddress(address);
//
//                    LocalTime[] timeWindow = SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    try {
//                        chosenDriver = findAndAssignDriverForOrder(
//                                f.getRentalDate(), f.getReturnDate(), timeWindow[0], timeWindow[1]);
//                        if (firstAssignedDriver == null) firstAssignedDriver = chosenDriver;
//                    } catch (DriverNotAvailableException ignore) {
//                        log.info("No driver available for {}–{} {}. Item will remain PENDING_DISPATCH.",
//                                 f.getRentalDate(), f.getReturnDate(), f.getDeliveryTimeSlotLabel());
//                    }
//
//                } else {
//                    firstStorePickupLocation = (firstStorePickupLocation == null)
//                            ? storeLocationRepo.findById(f.getStoreLocationId())
//                                .orElseThrow(() -> new StoreNotFoundException("Store " + f.getStoreLocationId()))
//                            : firstStorePickupLocation;
//                }
//
//                BigDecimal finalUnitPriceCappedAtProductPrice = weeklyChargeForThisPeriod
//                        .add(depositPerUnitForCategory)
//                        .add(deliveryChargePerUnit)
//                        .min(product.getPrice());
//
//                int       quantity          = f.getQuantity();
//                BigDecimal lineFinalPrice   = finalUnitPriceCappedAtProductPrice.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal lineSecurityDeposit = depositPerUnitForCategory.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal lineDeliveryCharge  = deliveryChargePerUnit.multiply(BigDecimal.valueOf(quantity));
//
//                RentalOrderItem orderItem = new RentalOrderItem();
//                orderItem.setRentalOrder(orderHeader);
//                orderItem.setProduct(product);
//                orderItem.setQuantity(quantity);
//                orderItem.setRentalPrice(lineFinalPrice);
//                orderItem.setSecurityDeposit(lineSecurityDeposit);
//                orderItem.setRentalDate(f.getRentalDate());
//                orderItem.setReturnDate(f.getReturnDate());
//                orderItem.setDeliveryOption(f.getDeliveryOption());
//                orderItem.setDeliveryTimeSlotLabel(f.getDeliveryTimeSlotLabel());
//                orderItem.setDriver(chosenDriver);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    orderItem.setDeliveryAddress(deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId()));
//                    orderItem.setItemStatus(chosenDriver == null
//                            ? RentalStatus.PENDING_DISPATCH
//                            : RentalStatus.CONFIRMED);
//                } else {
//                    orderItem.setStoreLocation(firstStorePickupLocation);
//                    orderItem.setItemStatus(RentalStatus.PENDING_STORE_PICKUP);
//                }
//                rentalOrderItemRepo.save(orderItem);
//
//                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
//                productRepo.save(product);
//
//                totalWeeklyRentalCharge       = totalWeeklyRentalCharge.add(weeklyChargeForThisPeriod.multiply(BigDecimal.valueOf(quantity)));
//                totalSecurityDepositForOrder  = totalSecurityDepositForOrder.add(lineSecurityDeposit);
//                totalDeliveryChargeForOrder   = totalDeliveryChargeForOrder.add(lineDeliveryCharge);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalPayNowForHomeDelivery    = totalPayNowForHomeDelivery.add(lineFinalPrice);     
//                } else {
//                    totalFinalPriceForStorePickup = totalFinalPriceForStorePickup.add(lineFinalPrice);   
//                    totalDepositForStorePickup    = totalDepositForStorePickup.add(lineSecurityDeposit); 
//                }
//
//                emailSummaryLines.add(Map.of(
//                        "productName", product.getName(),
//                        "quantity",    quantity,
//                        "productTotalWeeklyCostPerItem", weeklyChargeForThisPeriod.setScale(2, RoundingMode.HALF_UP),
//                        "productTotalCost",              lineFinalPrice.setScale(2, RoundingMode.HALF_UP)
//                ));
//            }
//        }
//        BigDecimal amountPaidNow = totalPayNowForHomeDelivery
//                .add(totalDepositForStorePickup)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        BigDecimal fullOrderValue = totalPayNowForHomeDelivery
//                .add(totalFinalPriceForStorePickup)
//                .setScale(2, RoundingMode.HALF_UP);
//
//        if (amountPaid.setScale(2, RoundingMode.HALF_UP).compareTo(amountPaidNow) != 0) {
//            throw new PaymentAmountMismatchException("Stripe amount mismatch");
//        }
//
////        orderHeader.setSecurityDeposit(totalSecurityDepositForOrder);
//        orderHeader.setTotalCost(fullOrderValue);       
//        orderHeader.setAmountPaidAtCheckout(amountPaidNow);
//        aggregateHeaderStatus(orderHeader);
//        rentalOrderRepo.save(orderHeader);
//
//        cartItemRepo.deleteByUser(user);
//        try {
//            emailService.sendOrderConfirmationEmail(
//                    user.getEmail(),
//                    orderHeader,
//                    emailSummaryLines,
//                    totalDeliveryChargeForOrder,
//                    totalSecurityDepositForOrder,
//                    null,                                 
//                    firstStorePickupLocation,
//                    firstAssignedDriver
//            );
//
//            if (firstAssignedDriver != null) {
//                emailService.sendDriverAssignmentEmail(
//                        firstAssignedDriver.getEmail(),
//                        orderHeader,
//                        user);
//            }
//        } catch (Exception ex) {
//            log.error("E-mail send failed for order {} : {}", orderHeader.getId(), ex.getMessage());
//        }
//        return Map.of(
//                "orderId",  orderHeader.getId(),
//                "status",   orderHeader.getRentalStatus(),
//                "items",    orderHeader.getRentalOrderItems().stream()
//                        .map(ri -> Map.of(
//                                "itemId",   ri.getId(),
//                                "status",   ri.getItemStatus(),
//                                "driverId", ri.getDriver() != null ? ri.getDriver().getId() : null))
//                        .toList()
//        );
//    }
//
//
//    
//    
//    @Override
//    public ResponseEntity<SuccessResponse> getConsolidatedAvailableTimeSlots(LocalDate startDate, LocalDate endDate) {
//        if (startDate == null || endDate == null || startDate.isAfter(endDate)) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid date range.", Collections.emptyMap());
//        }
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int interval           = cfg.getSlotInterval();
//
//        Map<String, Set<LocalTime>> pointsByDate = new LinkedHashMap<>();
//        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//            pointsByDate.put(d.toString(), new TreeSet<>());
//        }
//
//        for (Driver driver : drivers) {
//            for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
//                LocalTime current = serviceStart;
//                Set<LocalTime> possible = pointsByDate.get(d.toString());
//                while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                    LocalTime s = current;
//                    LocalTime e = s.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, d, s, e)) {
//                        possible.add(s);
//                    }
//                    current = e;
//                }
//            }
//        }
//
//        Map<String, List<Map<String, LocalTime>>> finalMap = new LinkedHashMap<>();
//        for (var entry : pointsByDate.entrySet()) {
//            List<Map<String, LocalTime>> list = new ArrayList<>();
//            List<LocalTime> sorted = new ArrayList<>(entry.getValue());
//            if (!sorted.isEmpty()) {
//                List<LocalTime[]> merged = new ArrayList<>();
//                LocalTime cs = sorted.get(0);
//                LocalTime ce = cs.plusMinutes(cfg.getSlotInterval());
//                for (int i = 1; i < sorted.size(); i++) {
//                    LocalTime ns = sorted.get(i);
//                    if (ns.equals(ce)) {
//                        ce = ce.plusMinutes(cfg.getSlotInterval());
//                    } else {
//                        merged.add(new LocalTime[]{cs, ce});
//                        cs = ns;
//                        ce = ns.plusMinutes(cfg.getSlotInterval());
//                    }
//                }
//                merged.add(new LocalTime[]{cs, ce});
//
//                for (LocalTime[] m : merged) {
//                    LocalTime start = m[0];
//                    while (start.isBefore(m[1])) {
//                        LocalTime end = start.plusMinutes(cfg.getSlotInterval());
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
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        int interval           = cfg.getSlotInterval();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            List<Map<String, LocalTime>> slots = new ArrayList<>();
//            LocalTime cur = serviceStart;
//            while (!cur.plusMinutes(interval).isAfter(serviceEnd)) {
//                LocalTime s = cur;
//                LocalTime e = s.plusMinutes(interval);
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
//        if (result.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No slots in range for driver.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Driver time slots retrieved.", result);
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
//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId, Long driverId,
//            LocalDate rentalDate, LocalDate returnDate
//    ) {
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
//        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);
//        Map<String, Object> resp = new HashMap<>();
//        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
//        resp.put("currentPage", pageRes.getNumber());
//        resp.put("totalItems", pageRes.getTotalElements());
//        resp.put("totalPages", pageRes.getTotalPages());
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
//
//    @Override
//    public List<Map<String, Object>> getAllDriverAvailableTimings(LocalDate from, LocalDate to) {
//        List<Map<String, Object>> timings = new ArrayList<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        DeliverySlotConfig cfg = getDeliverySlotConfig();
//        LocalTime start = cfg.getDeliveryServicesStartTime();
//        LocalTime end   = cfg.getDeliveryServicesEndTime();
//        int interval    = cfg.getSlotInterval();
//
//        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
//            for (Driver driver : drivers) {
//                LocalTime cur = start;
//                while (!cur.plusMinutes(interval).isAfter(end)) {
//                    LocalTime s = cur;
//                    LocalTime e = s.plusMinutes(interval);
//                    if (isDriverAvailableAtTime(driver, date, s, e)) {
//                        Map<String, Object> map = new HashMap<>();
//                        map.put("date", date.toString());
//                        map.put("driverId", driver.getId());
//                        map.put("startTime", s);
//                        map.put("endTime", e);
//                        timings.add(map);
//                    }
//                    cur = e;
//                }
//            }
//        }
//
//        timings.sort(Comparator
//            .comparing((Map<String, Object> m) -> LocalDate.parse((String) m.get("date")))
//            .thenComparing(m -> (LocalTime) m.get("startTime"))
//            .thenComparing(m -> (Long) m.get("driverId"))
//        );
//
//        return timings;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg      = getDeliverySlotConfig();
//        int               interval = cfg.getSlotInterval();
//        LocalTime         slotStart = cfg.getDeliveryServicesStartTime();
//        LocalTime         slotEnd   = cfg.getDeliveryServicesEndTime();
//
//        Map<String, List<Map<String, LocalTime>>> result = new LinkedHashMap<>();
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;  
//            List<Map<String, LocalTime>> slotList = new ArrayList<>();
//            LocalTime cur = slotStart;
//            while (!cur.plusMinutes(interval).isAfter(slotEnd)) {
//                LocalTime s = cur;
//                LocalTime e = s.plusMinutes(interval);
//                boolean available = drivers.stream()
//                    .anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, s, e));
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
//            return ResponseBuilder.build(HttpStatus.OK,
//                                        "No slots available in selected range.",
//                                        Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK,
//                                    "Available delivery slots fetched successfully",
//                                     result);
//    }
//
//
//    @Override
//    public Map<String, Object> generateReport(LocalDate startDate,
//                                              LocalDate endDate,
//                                              String status) {
//        Specification<RentalOrder> spec = (root, query, cb) -> {
//            List<Predicate> preds = new ArrayList<>();
//            preds.add(cb.between(root.get("rentalDate"), startDate, endDate));
//            if (status != null && !status.isBlank()) {
//                preds.add(cb.equal(root.get("rentalStatus"), RentalStatus.valueOf(status.toUpperCase())));
//            }
//            return cb.and(preds.toArray(new Predicate[0]));
//        };
//
//        List<RentalOrder> orders = rentalOrderRepo.findAll(spec);
//        long totalOrders = orders.size();
//        BigDecimal totalRevenue = orders.stream()
//            .map(RentalOrder::getTotalCost)
//            .reduce(BigDecimal.ZERO, BigDecimal::add)
//            .setScale(2, RoundingMode.HALF_UP);
//
//        Map<String, Long> byStatus = orders.stream()
//            .collect(Collectors.groupingBy(o -> o.getRentalStatus().name(), Collectors.counting()));
//
//        return Map.of(
//            "totalOrders", totalOrders,
//            "totalRevenue", totalRevenue,
//            "ordersByStatus", byStatus,
//            "orders", orders.stream()
//                            .map(this::mapEntityToDto)
//                            .collect(Collectors.toList())
//        );
//    }
//
////    @Override
////    @Transactional
////    public RentalOrderDTO extendRentalOrder(Long orderId, LocalDate newReturnDate) {
////        RentalOrder order = rentalOrderRepo.findById(orderId)
////            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
////
////        if (!newReturnDate.isAfter(order.getReturnDate())) {
////            throw new InvalidDateRangeException("New return date must be after current return date");
////        }
////        long extraDays   = ChronoUnit.DAYS.between(order.getReturnDate(), newReturnDate);
////        long extraWeeks  = (long) Math.ceil(extraDays / 7.0);
////
////        WeeklyRateConfig rateCfg = weeklyRateConfigRepo.findAll().stream().findFirst()
////            .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config not found"));
////
////        BigDecimal base  = rateCfg.getBaseWeekAmount();    
////        BigDecimal step  = rateCfg.getRecursiveAmount();    
////
////        long originalDays  = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
////        long originalWeeks = (long) Math.ceil(originalDays / 7.0);
////        BigDecimal extraCharge = BigDecimal.ZERO;
////        for (long w = originalWeeks + 1; w <= originalWeeks + extraWeeks; w++) {
////            BigDecimal weekCharge = base.add(step.multiply(BigDecimal.valueOf(w - 1)));
////            extraCharge = extraCharge.add(weekCharge);
////        }
////        BigDecimal cap = order.getRentalOrderItems().stream()
////                .map(i -> i.getProduct()
////                           .getPrice()
////                           .multiply(BigDecimal.valueOf(i.getQuantity())))
////                .reduce(BigDecimal.ZERO, BigDecimal::add);
////
////        if (extraCharge.compareTo(cap) > 0) {
////            extraCharge = cap;
////        }
////        order.setReturnDate(newReturnDate);
////        order.setTotalCost(order.getTotalCost().add(extraCharge));
////        order.setRentalStatus(RentalStatus.EXTENDED);
////        rentalOrderRepo.save(order);
////
////        return mapEntityToDto(order);
////    }
//
//    @Override
//    @Transactional
//    public void closeRentalOrder(Long orderId) {
//        RentalOrder order = rentalOrderRepo.findById(orderId)
//            .orElseThrow(() -> new RentalOrderNotFoundException("Order not found"));
//
//        if (order.getRentalStatus() != RentalStatus.RETURNED) {
//            throw new InvalidRequestException("Only RETURNED orders can be closed");
//        }
//        order.setRentalStatus(RentalStatus.CLOSED);
//        rentalOrderRepo.save(order);
//    }
//    
////    
////    @Override @Transactional
////    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId) {
////
////        RentalOrder order = rentalOrder(orderId);
////
////        if (order.getDeliveryOption() != DeliveryOption.STORE_PICKUP)
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
////                    "Not a STORE_PICKUP order.", null);
////
////        if (order.getRentalStatus() != RentalStatus.READY_FOR_PICKUP)
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
////                    "Order is not in READY_FOR_PICKUP state.", null);
////
////        BigDecimal outstanding = order.getTotalCost().subtract(order.getSecurityDeposit())
////                                        .setScale(2, RoundingMode.HALF_UP);
////        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
////            return ResponseBuilder.build(HttpStatus.OK,
////                    "Nothing left to pay.", Map.of("amountCharged", 0));
////        }
////
////        Stripe.apiKey = stripeSecretKey;
////        try {
////            com.stripe.param.PaymentIntentCreateParams params =
////                    com.stripe.param.PaymentIntentCreateParams.builder()
////                        .setAmount(outstanding.multiply(BigDecimal.valueOf(100)).longValue())
////                        .setCurrency("usd")
////                        .setPaymentMethod(order.getStripePaymentMethodId())
////                        .setConfirm(true)
////                        .setOffSession(true)      
////                        .build();
////
////            com.stripe.model.PaymentIntent pi = com.stripe.model.PaymentIntent.create(params);
////
////            if (!"succeeded".equals(pi.getStatus())) {
////                order.setRentalStatus(RentalStatus.PAYMENT_FAILED);
////                rentalOrderRepo.save(order);
////                return ResponseBuilder.build(HttpStatus.PAYMENT_REQUIRED,
////                        "Card declined. Order not released.", Map.of("stripeStatus", pi.getStatus()));
////            }            order.setPaymentMethod(PaymentMethod.CARD_ON_FILE);
////            rentalOrderRepo.save(order);
////
////            return ResponseBuilder.build(HttpStatus.OK,
////                    "Balance collected.",
////                    Map.of("amountCharged", outstanding));
////
////        } catch (Exception ex) {
////            order.setRentalStatus(RentalStatus.PAYMENT_FAILED);
////            rentalOrderRepo.save(order);
////            return ResponseBuilder.build(HttpStatus.INTERNAL_SERVER_ERROR,
////                    "Stripe error while charging card.", ex.getMessage());
////        }
////    }
//
//    
//    private static class WeeklyChargeResult {
//        BigDecimal totalForPeriod;
//    }
//
//    private WeeklyChargeResult calcWeeklyCharge(long weeks, BigDecimal base, BigDecimal step) {
//        if (weeks <= 0) {
//            WeeklyChargeResult r = new WeeklyChargeResult();
//            r.totalForPeriod = BigDecimal.ZERO;
//            return r;
//        }
//        List<Map<String, Object>> list = new ArrayList<>();
//        BigDecimal total = BigDecimal.ZERO;
//        for (int i = 1; i <= weeks; i++) {
//            BigDecimal amt = base.add(step.multiply(BigDecimal.valueOf(i - 1L)));
//            total = total.add(amt);
//            Map<String, Object> m = new HashMap<>();
//            m.put("weekNumber", i);
//            m.put("rate", amt.setScale(2, RoundingMode.HALF_UP));
//            list.add(m);
//        }
//        WeeklyChargeResult res = new WeeklyChargeResult();
//        res.totalForPeriod = total;
//        return res;
//    }
//
//    private DeliverySlotConfig getDeliverySlotConfig() {
//        return deliverySlotConfigRepo.findAll().stream()
//            .findFirst()
//            .orElseThrow(() -> new InvalidDeliverySlotConfigException("Delivery slot configuration not found."));
//    }
//
//    private Driver findAndAssignDriverForOrder(LocalDate rentalDate, LocalDate returnDate, LocalTime start, LocalTime end) {
//        List<Driver> drivers = driverRepo.findAll();
//        drivers.forEach(d -> {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        });
//        for (Driver d : drivers) {
//            boolean available = true;
//            for (LocalDate day = rentalDate; !day.isAfter(returnDate); day = day.plusDays(1)) {
//                if (!isDriverAvailableAtTime(d, day, start, end)) {
//                    available = false;
//                    break;
//                }
//            }
//            if (available) {
//                return d;
//            }
//        }
//        throw new DriverNotAvailableException("No drivers available for full period.");
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasGeneral = driver.getDriverAvailabilities().stream()
//            .anyMatch(av -> !date.isBefore(av.getAvailableFrom())
//                         && !date.isAfter(av.getAvailableTo())
//                         && !from.isBefore(av.getStartTime())
//                         && !to.isAfter(av.getEndTime()));
//        if (!hasGeneral) return false;
//
//        boolean hasUnavailOverlap = driver.getDriverUnavailabilities().stream()
//            .anyMatch(un -> !date.isBefore(un.getUnavailableFrom())
//                         && !date.isAfter(un.getUnavailableTo())
//                         && (un.getUnavailableFromTime() == null
//                             || un.getUnavailableToTime() == null
//                             || !(to.isBefore(un.getUnavailableFromTime())
//                                  || from.isAfter(un.getUnavailableToTime()))
//                            )
//            );
//        return !hasUnavailOverlap;
//    }
//
////    private BigDecimal calculateLateFee(RentalOrder order) {
////        if (order.getActualReturnDate() == null
////                || order.getActualReturnDate().isBefore(order.getReturnDate())) {
////            return BigDecimal.ZERO;
////        }
////        long daysLate = ChronoUnit.DAYS.between(order.getReturnDate(), order.getActualReturnDate());
////        if (daysLate <= 0) return BigDecimal.ZERO;
////
////        long origDays  = ChronoUnit.DAYS.between(order.getRentalDate(), order.getReturnDate()) + 1;
////        long origWeeks = (long) Math.ceil(origDays / 7.0);
////        BigDecimal totalBaseCost = rentalOrderItemRepo.findByRentalOrder(order).stream()
////            .map(RentalOrderItem::getRentalPrice)
////            .reduce(BigDecimal.ZERO, BigDecimal::add);
////
////        BigDecimal weeklyCost = origWeeks > 0
////            ? totalBaseCost.divide(BigDecimal.valueOf(origWeeks), 2, RoundingMode.HALF_UP)
////            : totalBaseCost;
////
////        long weeksLate = (long) Math.ceil(daysLate / 7.0);
////        if (weeksLate == 0 && daysLate > 0) weeksLate = 1;
////
////        return weeklyCost
////            .multiply(BigDecimal.valueOf(weeksLate))
////            .multiply(LATE_FEE_PER_DAY_PERCENTAGE)
////            .setScale(2, RoundingMode.HALF_UP);
////    }
//
//    private void updateItemStatus(RentalOrderItem item, RentalStatus newStatus) {
//        item.setItemStatus(newStatus);
//        rentalOrderItemRepo.save(item);
//
//        RentalOrder header = item.getRentalOrder();
//        aggregateHeaderStatus(header);      
//        rentalOrderRepo.save(header);
//    }
//
//    private List<RentalOrderItem> itemsOf(Long orderId, Long itemId) {
//        RentalOrder order = rentalOrder(orderId);    
//        if (itemId == null) {
//            return rentalOrderItemRepo.findByRentalOrder(order);
//        } else {
//            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
//                    .orElseThrow(() -> new RentalOrderItemNotFoundException(
//                            "Item " + itemId + " not found"));
//            if (!it.getRentalOrder().getId().equals(orderId))
//                throw new InvalidRequestException("Item does not belong to order");
//            return List.of(it);
//        }
//    }
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> dispatch(Long orderId, Long itemId) {
//
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH &&
//                it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not in a dispatchable state", null);
//
//            RentalStatus next = it.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                                ? RentalStatus.OUT_FOR_DELIVERY
//                                : RentalStatus.READY_FOR_PICKUP;
//            updateItemStatus(it, next);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Dispatched", null);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markDelivered(Long orderId, Long itemId) {
//
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item is not out for delivery", null);
//            updateItemStatus(it, RentalStatus.DELIVERED);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Delivery confirmed", null);
//    }
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markPickedUp(Long orderId, Long itemId) {
//
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.READY_FOR_PICKUP)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item not ready for pickup", null);
//            updateItemStatus(it, RentalStatus.PICKED_UP);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Pickup confirmed", null);
//    }
//
////    @Override
////    @Transactional
////    public ResponseEntity<SuccessResponse> startRental(Long orderId, Long itemId) {
////
////        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
////        for (RentalOrderItem it : targets) {
////            if (it.getItemStatus() != RentalStatus.DELIVERED &&
////                it.getItemStatus() != RentalStatus.PICKED_UP)
////                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
////                        "Cannot start rental from current status", null);
////
////            updateItemStatus(it, RentalStatus.IN_RENTAL);
////            if (it.getRentalOrder().getRentalDate() == null)
////                it.getRentalOrder().setRentalDate(LocalDate.now(ZoneId.of("America/New_York")));
////        }
////        return ResponseBuilder.build(HttpStatus.OK, "Rental started", null);
////    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> markOverdue(Long orderId, Long itemId) {
//
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.IN_RENTAL)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Only active rentals can be marked overdue", null);
//
//            if (!LocalDate.now(ZoneId.of("America/New_York")).isAfter(it.getReturnDate()))
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Return date not yet passed", null);
//
//            updateItemStatus(it, RentalStatus.OVERDUE);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Marked overdue", null);
//    }
//
////    @Override
////    @Transactional
////    public ResponseEntity<SuccessResponse> returnRental(Long orderId, Long itemId) {
////
////        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
////        for (RentalOrderItem it : targets) {
////            if (it.getItemStatus() != RentalStatus.IN_RENTAL &&
////                it.getItemStatus() != RentalStatus.OVERDUE)
////                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
////                        "Item not in-rental / overdue", null);
////
////            it.setActualReturnDate(LocalDate.now(ZoneId.of("America/New_York")));
////            it.setLateFee(calculateLateFee(it.getRentalOrder()));
////            updateItemStatus(it, RentalStatus.RETURNED);
////
////            Product p = it.getProduct();
////            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
////            productRepo.save(p);
////        }
////        return ResponseBuilder.build(HttpStatus.OK, "Returned", null);
////    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> cancelOrder(Long orderId, Long itemId) {
//
//        List<RentalOrderItem> targets = itemsOf(orderId, itemId);
//        for (RentalOrderItem it : targets) {
//            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH &&
//                it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP &&
//                it.getItemStatus() != RentalStatus.PENDING_PAYMENT)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Item cannot be cancelled at this stage", null);
//
//            Product p = it.getProduct();
//            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//            productRepo.save(p);
//
//            updateItemStatus(it, RentalStatus.CANCELLED);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Cancelled", null);
//    }
//
//    
//    
//    private BigDecimal calculateSecurityDepositForCart(List<CartItem> cartItems) {
//        Set<String> categories = cartItems.stream()
//            .map(i -> i.getProduct().getCategory())
//            .collect(Collectors.toSet());
//        BigDecimal total = BigDecimal.ZERO;
//        List<CostManagement> configs = costManagementRepo.findByCategoryIn(categories);
//        if (configs.isEmpty()) {
//            log.warn("No security deposit config found. Defaulting to 0.");
//            return BigDecimal.ZERO;
//        }
//        for (String cat : categories) {
//            BigDecimal dep = configs.stream()
//                .filter(c -> c.getCategory().equalsIgnoreCase(cat))
//                .map(CostManagement::getSecurityDeposit)
//                .findFirst()
//                .orElse(BigDecimal.ZERO);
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
//            .min(Comparator.comparingDouble(store ->
//                calculateDistance(store.getLatitude(), store.getLongitude(),
//                                  deliveryAddress.getLatitude(), deliveryAddress.getLongitude())
//            ));
//        
//        System.out.println("NearestStore in calculateDeliveryChargeForAddress :"+nearestStore);
//        if (nearestStore.isEmpty()) {
//            return BigDecimal.valueOf(-1);
//        }
//
//        double distance = calculateDistance(
//            nearestStore.get().getLatitude(), nearestStore.get().getLongitude(),
//            deliveryAddress.getLatitude(), deliveryAddress.getLongitude()
//        );
//        
//        System.out.println("Distance in calculateDeliveryChargeForAddress :"+distance);
//        Optional<DeliveryDistanceRate> applicableRate = deliveryDistanceRateRepo.findAll().stream()
//            .filter(rate -> distance <= rate.getMaxMiles())
//            .min(Comparator.comparingInt(DeliveryDistanceRate::getMaxMiles));
//        
//        System.out.println("GetMaxMiles in calculateDeliveryChargeForAddress:"+applicableRate);
//        System.out.println("MaxCharge in calculateDeliveryChargeForAddress:"+applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1)));
//        return applicableRate.map(DeliveryDistanceRate::getCharge).orElse(BigDecimal.valueOf(-1));
//       
//    }
//
//    private double calculateDistance(Double lat1, Double lon1, BigDecimal lat2, BigDecimal lon2) {
//    	
//    	System.out.print("lat1 :"+lat1+" long1 :"+lon1+" lat2: "+lat2+" long2 :"+lon2);
//    	
//        double rLat1 = Math.toRadians(lat1);
//        double rLon1 = Math.toRadians(lon1);
//        double rLat2 = Math.toRadians(lat2.doubleValue());
//        double rLon2 = Math.toRadians(lon2.doubleValue());
//        double dLat = rLat2 - rLat1;
//        double dLon = rLon2 - rLon1;
//        double a = Math.pow(Math.sin(dLat / 2), 2)
//                 + Math.cos(rLat1) * Math.cos(rLat2)
//                 * Math.pow(Math.sin(dLon / 2), 2);
//        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
//        System.out.println("Distance In Radius :"+c);
//        System.out.println("Distance In Miles :"+EARTH_RADIUS_MILES * c);
//        
//        return EARTH_RADIUS_MILES * c;
//    }
//
//    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(ro.getId());
//        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setTotalCost(ro.getTotalCost());
//        dto.setDeliveryStatus(ro.getRentalStatus());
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
//            .orElseThrow(() -> new RentalOrderNotFoundException("Rental order not found with ID: " + orderId));
//    }
//
//    private Driver rentalDriver(Long driverId) {
//        Driver driver = driverRepo.findById(driverId)
//            .orElseThrow(() -> new DriverNotAvailableException("Driver not found with ID: " + driverId));
//        Hibernate.initialize(driver.getDriverAvailabilities());
//        Hibernate.initialize(driver.getDriverUnavailabilities());
//        return driver;
//    }
//	
//    private RentalOrderItem item(Long id) {
//        return rentalOrderItemRepo.findById(id)
//            .orElseThrow(() -> new RentalOrderItemNotFoundException("Item "+id+" not found"));
//    }
//
//    @Override 
//    @Transactional
//    public ResponseEntity<SuccessResponse> assignDriverToItem(Long itemId, Long driverId) {
//
//        RentalOrderItem it = item(itemId);
//
//        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Driver assignment only for HOME_DELIVERY items.", null);
//
//        Driver driver = rentalDriver(driverId);
//
//        LocalTime[] win = SlotLabelUtil.parseSlotLabel(it.getDeliveryTimeSlotLabel());
//        for (LocalDate d = it.getRentalDate(); !d.isAfter(it.getReturnDate()); d = d.plusDays(1)) {
//            if (!isDriverAvailableAtTime(driver, d, win[0], win[1])) {
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Driver not available for entire period.", null);
//            }
//        }
//
//        it.setDriver(driver);
//        it.setItemStatus(RentalStatus.CONFIRMED);
//        rentalOrderItemRepo.save(it);
//        aggregateHeaderStatus(it.getRentalOrder());
//        rentalOrderRepo.save(it.getRentalOrder());
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Driver "+driver.getFirstName()+" assigned to item "+itemId+".", null);
//    }
//}