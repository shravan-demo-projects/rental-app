package com.rental.serviceimpl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
import org.springframework.web.multipart.MultipartFile;
import com.rental.dto.BarcodeScanRequest;
import com.rental.dto.DeliveryAddressDTO;
import com.rental.dto.FulfillmentRequest;
import com.rental.dto.ItemRequest;
import com.rental.dto.RentalOrderDTO;
import com.rental.dto.RentalOrderRequest;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.StoreLocationDTO;
import com.rental.dto.SuccessResponse;
import com.rental.entity.CartItem;
import com.rental.entity.CostManagement;
import com.rental.entity.DeliveryAddress;
import com.rental.entity.DeliveryDistanceRate;
import com.rental.entity.DeliverySlotConfig;
import com.rental.entity.Driver;
import com.rental.entity.Product;
import com.rental.entity.RentalOrder;
import com.rental.entity.RentalOrderItem;
import com.rental.entity.StoreLocation;
import com.rental.entity.User;
import com.rental.entity.WeeklyRateConfig;
import com.rental.enums.DeliveryOption;
import com.rental.enums.PaymentMethod;
import com.rental.enums.RentalStatus;
import com.rental.globalexception.AddressNotFoundException;
import com.rental.globalexception.CartEmptyException;
import com.rental.globalexception.DriverNotAvailableException;
import com.rental.globalexception.InvalidDateRangeException;
import com.rental.globalexception.InvalidDeliverySlotConfigException;
import com.rental.globalexception.InvalidRequestException;
import com.rental.globalexception.InvalidSlotLabelException;
import com.rental.globalexception.PaymentAmountMismatchException;
import com.rental.globalexception.RentalOrderItemNotFoundException;
import com.rental.globalexception.RentalOrderNotFoundException;
import com.rental.globalexception.SlotOutOfServiceHoursException;
import com.rental.globalexception.StoreNotFoundException;
import com.rental.globalexception.UnauthorizedException;
import com.rental.globalexception.UserNotFoundException;
import com.rental.globalexception.WeeklyRateConfigNotFoundException;
import com.rental.repository.CartItemRepository;
import com.rental.repository.CostManagementRepository;
import com.rental.repository.DeliveryAddressRepository;
import com.rental.repository.DeliveryDistanceRateRepository;
import com.rental.repository.DeliverySlotConfigRepository;
import com.rental.repository.DriverRepository;
import com.rental.repository.ProductRepository;
import com.rental.repository.RentalOrderItemRepository;
import com.rental.repository.RentalOrderRepository;
import com.rental.repository.StoreLocationRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.WeeklyRateConfigRepository;
import com.rental.service.BarcodeService;
import com.rental.service.EmailService;
import com.rental.service.RentalService;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.model.Refund;
import com.stripe.param.PaymentIntentCreateParams;
import com.stripe.param.RefundCreateParams;

import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;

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
    @Autowired private S3Service s3Service;
    @Autowired private BarcodeService barcodeService;

    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    @Value("${stripe.secret.key:}")
    private String stripeSecretKey;

    private static final BigDecimal LATE_FEE_PERCENTAGE = BigDecimal.valueOf(0.10);
    private static final double EARTH_RADIUS_MILES = 3958.8;
    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
    private static final BigDecimal CANCELLATION_PENALTY_PERCENT = new BigDecimal("0.15");
    private static final int BARCODE_LEN = 14;
    private final java.security.SecureRandom rng = new java.security.SecureRandom();

    private static final int BRC_WIDTH      = 1400;
    private static final int BRC_BAR_HEIGHT = 300;
    private static final int BRC_FONT_SIZE  = 28;
    private static final int BRC_SCALE      = 3;
    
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
    	 return d.atTime(23, 59, 59).atZone(ZONE_ID).toInstant();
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
        m.put("productCategory", it.getProduct() != null ? it.getProduct().getCategory() : null);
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

    private Optional<Long> parseItemIdFromScanUrl(String raw, String expectedAction) {
        if (raw == null || raw.isBlank()) return Optional.empty();
        String s = raw.trim();
        int idx = s.indexOf("/scan/");
        if (idx < 0) return Optional.empty();
        String tail = s.substring(idx + "/scan/".length());
        String[] parts = tail.split("[/?#]", 3);
        if (parts.length < 2) return Optional.empty();
        String action = parts[0];
        String idStr  = parts[1];
        if (!expectedAction.equalsIgnoreCase(action)) return Optional.empty();
        try {
            return Optional.of(Long.parseLong(idStr));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static String extOf(String name) {
        if (name == null) return ".jpg";
        int dot = name.lastIndexOf('.');
        return dot > -1 ? name.substring(dot) : ".jpg";
    }

    private RentalOrder rentalOrder(Long orderId) {
        return rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RentalOrderNotFoundException("Rental order not found with ID: " + orderId));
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

    private static class WeeklyChargeResult { BigDecimal totalForPeriod; }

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
        LocalTime[] win = com.rental.util.SlotLabelUtil.parseSlotLabel(label);
        if (win[0].isBefore(cfg.getDeliveryServicesStartTime()) ||
                win[1].isAfter(cfg.getDeliveryServicesEndTime())) {
            throw new SlotOutOfServiceHoursException("Time Slot outside service hours");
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
            header.setRentalStatus(RentalStatus.CLOSED);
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

        BigDecimal cap = it.getProduct().getPrice().multiply(BigDecimal.valueOf(it.getQuantity()));
        if (extraForItem.compareTo(cap) > 0) extraForItem = cap;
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

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {
        boolean consent = Boolean.TRUE.equals(req.getCardOnFileConsent());

        if (req.getUserId() == null) throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");

        User user = userRepo.findById(req.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));

        List<CartItem> cartItems = cartItemRepo.findByUser(user);
        if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty. Cannot initiate an order.");

        Map<Long, CartItem> cartMap = cartItems.stream()
                .collect(Collectors.toMap(ci -> ci.getProduct().getId(), ci -> ci));

        if (req.getItems() == null || req.getItems().isEmpty()) throw new InvalidRequestException("At least one item is required");

        Set<Long> requestedIds = new HashSet<>();
        for (ItemRequest itemReq : req.getItems()) {
            CartItem ci = cartMap.get(itemReq.getProductId());
            if (ci == null) throw new InvalidRequestException("Product " + itemReq.getProductId() + " not in cart");
            int sumQty = itemReq.getFulfillments().stream().mapToInt(FulfillmentRequest::getQuantity).sum();
            if (sumQty != ci.getQuantity())
                throw new InvalidRequestException("Total fulfillment quantities must equal cart quantity for product " + itemReq.getProductId());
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

        Set<String> categories = cartItems.stream().map(ci -> ci.getProduct().getCategory()).collect(Collectors.toSet());
        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);

        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
        BigDecimal totalStorePickupAmount = BigDecimal.ZERO;
        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;

        BigDecimal totalWeeklyCharge = BigDecimal.ZERO;
        BigDecimal totalDeposit = BigDecimal.ZERO;
        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;

        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();

        for (ItemRequest itemReq : req.getItems()) {
            CartItem ci = cartMap.get(itemReq.getProductId());
            Product prod = ci.getProduct();

            BigDecimal depositPerUnit = depositConfigs.stream()
                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
                    .map(CostManagement::getSecurityDeposit)
                    .findFirst().orElse(BigDecimal.ZERO);

            for (FulfillmentRequest f : itemReq.getFulfillments()) {
                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate()))
                    throw new InvalidDateRangeException("Rental date must be on/before return date");
                if (f.getQuantity() <= 0) throw new InvalidRequestException("Quantity must be greater than zero");

                int qty = f.getQuantity();
                long weeks = (long) Math.ceil((ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);

                WeeklyChargeResult wcr = calcWeeklyCharge(weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());

                BigDecimal deliveryPerUnit = BigDecimal.ZERO;
                double distanceMiles = 0D;

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    validateSlot(slotCfg, f.getDeliveryTimeSlotLabel());
                    LocalTime[] slotTimes = com.rental.util.SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
                    if (slotTimes[0].isBefore(slotCfg.getDeliveryServicesStartTime()) ||
                            slotTimes[1].isAfter(slotCfg.getDeliveryServicesEndTime())) {
                        throw new InvalidSlotLabelException("Time slot outside service hours");
                    }

                    DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
                            .orElseThrow(() -> new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));

                    deliveryPerUnit = calculateDeliveryChargeForAddress(addr);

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

                BigDecimal weeklyPerUnit = wcr.totalForPeriod; // per-unit weekly for the period
                BigDecimal weeklyTotal   = weeklyPerUnit.multiply(BigDecimal.valueOf(qty));

                BigDecimal depositTotal  = depositPerUnit.multiply(BigDecimal.valueOf(qty));
                BigDecimal deliveryTotal = deliveryPerUnit.multiply(BigDecimal.valueOf(qty));

                BigDecimal productTotalRentalAmount = weeklyTotal.add(depositTotal).add(deliveryTotal);

                BigDecimal productRentalFinalPrice = productTotalRentalAmount.compareTo(prod.getPrice().multiply(BigDecimal.valueOf(qty))) > 0
                        ? prod.getPrice().multiply(BigDecimal.valueOf(qty))
                        : productTotalRentalAmount;

                totalWeeklyCharge   = totalWeeklyCharge.add(weeklyTotal);
                totalDeposit        = totalDeposit.add(depositTotal);
                totalDeliveryCharge = totalDeliveryCharge.add(deliveryTotal);

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    totalHomeDeliveryAmount = totalHomeDeliveryAmount.add(productRentalFinalPrice);
                } else {
                    totalStorePickupAmount = totalStorePickupAmount.add(productRentalFinalPrice);
                    totalStorePickupDeposit = totalStorePickupDeposit.add(depositTotal);
                }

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

                    row.put("productWeeklyCharge", weeklyPerUnit);
                    row.put("productSecurityDeposit", depositPerUnit);
                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        row.put("productDeliveryCharge", deliveryPerUnit);
                        row.put("productDistanceMiles",
                                BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
                    }

                    row.put("productTotalWeeklyCharge",   weeklyTotal.setScale(2, RoundingMode.HALF_UP));
                    row.put("productTotalSecurityDeposit", depositTotal.setScale(2, RoundingMode.HALF_UP));
                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        row.put("productTotalDeliveryCharge", deliveryTotal.setScale(2, RoundingMode.HALF_UP));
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

                    row.put("productTotalRentalAmount", productTotalRentalAmount.setScale(2, RoundingMode.HALF_UP));
                    row.put("productRentalFinalPrice",  productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));

                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
                        if (consent) {
                            row.put("payNowForProductStorePickup",  depositTotal.setScale(2, RoundingMode.HALF_UP));
                            row.put("dueAmountForProductStorePickup",
                                    productRentalFinalPrice.subtract(depositTotal).setScale(2, RoundingMode.HALF_UP));
                        } else {
                            row.put("payNowForProductStorePickup",  productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));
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
                            prevW.add(weeklyTotal).setScale(2, RoundingMode.HALF_UP));

                    BigDecimal prevDep = new BigDecimal(row.get("productTotalSecurityDeposit").toString());
                    row.put("productTotalSecurityDeposit",
                            prevDep.add(depositTotal).setScale(2, RoundingMode.HALF_UP));

                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                        BigDecimal prevDel = new BigDecimal(row.get("productTotalDeliveryCharge").toString());
                        row.put("productTotalDeliveryCharge",
                                prevDel.add(deliveryTotal).setScale(2, RoundingMode.HALF_UP));
                    }

                    BigDecimal prevRent = new BigDecimal(row.get("productTotalRentalAmount").toString());
                    row.put("productTotalRentalAmount",
                            prevRent.add(productTotalRentalAmount).setScale(2, RoundingMode.HALF_UP));

                    BigDecimal prevFinal = new BigDecimal(row.get("productRentalFinalPrice").toString());
                    row.put("productRentalFinalPrice",
                            prevFinal.add(productRentalFinalPrice).setScale(2, RoundingMode.HALF_UP));

                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
                        BigDecimal prevPayNow = new BigDecimal(row.get("payNowForProductStorePickup").toString());
                        BigDecimal prevDue    = new BigDecimal(row.get("dueAmountForProductStorePickup").toString());
                        if (consent) {
                            row.put("payNowForProductStorePickup",
                                    prevPayNow.add(depositTotal).setScale(2, RoundingMode.HALF_UP));
                            row.put("dueAmountForProductStorePickup",
                                    prevDue.add(productRentalFinalPrice.subtract(depositTotal)).setScale(2, RoundingMode.HALF_UP));
                        } else {
                            row.put("payNowForProductStorePickup",
                                    prevPayNow.add(productRentalFinalPrice).setScale(2, RoundingMode.HALF_UP));
                        }
                    }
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
        respData.put("totalWeeklyCharge",   totalWeeklyCharge.setScale(2, RoundingMode.HALF_UP));
        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));

        if (hasHomeDelivery) {
            respData.put("totalDeliveryCharge", totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
            respData.put("totalHomeDeliveryAmount", totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
        }
        if (hasStorePickup) {
            respData.put("totalStorePickupAmount", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));

            if (consent) {
                respData.put("totalPayNowForStorePickup", totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
                respData.put("totalDueAmountForStorePickup",
                        totalStorePickupAmount.subtract(totalStorePickupDeposit).setScale(2, RoundingMode.HALF_UP));
            } else {
                respData.put("totalPayNowForStorePickup", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
                respData.put("totalDueAmountForStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
        }
        respData.put("totalAmount", grandTotal);

        BigDecimal payNowTotal = BigDecimal.ZERO;
        if (hasHomeDelivery) payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
        if (hasStorePickup)   payNowTotal = payNowTotal.add(consent ? totalStorePickupDeposit : totalStorePickupAmount);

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
        if (consent && (paymentMethodId == null || paymentMethodId.isBlank()
                || stripeCustomerId == null || stripeCustomerId.isBlank())) {
            throw new InvalidRequestException(
                    "Card-on-file consent requires a saved Stripe payment method and customer ID.");
        }

        if (rentalOrderRepo.existsByStripeSessionId(sessionId)) {
            throw new InvalidRequestException("Order already exists for this Stripe session.");
        }

        Objects.requireNonNull(amountPaid, "amountPaid must not be null");
        if (items == null || items.isEmpty()) throw new InvalidRequestException("Fulfilment list empty");

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User " + userId + " not found"));

        WeeklyRateConfig rateConfig = weeklyRateConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate config missing"));
        DeliverySlotConfig slotConfig = getDeliverySlotConfig();

        RentalOrder orderHeader = new RentalOrder();
        orderHeader.setUser(user);
        orderHeader.setUserFullName(user.getFirstName()+" "+user.getLastName());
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
        Map<Driver, List<RentalOrderItem>> itemsByDriver = new LinkedHashMap<>();

        for (ItemRequest itemReq : items) {

            Product product = productByIdCache.computeIfAbsent(
                    itemReq.getProductId(),
                    pid -> productRepo.findById(pid)
                            .orElseThrow(() -> new InvalidRequestException("Product " + pid + " missing"))
            );

            for (FulfillmentRequest f : itemReq.getFulfillments()) {
                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate()))
                    throw new InvalidDateRangeException("Rental date must be on/before return date");
                if (f.getQuantity() <= 0) throw new InvalidRequestException("Quantity must be greater than zero");

                long rentalWeeksForThisFulfillment = (long) Math.ceil(
                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);

                BigDecimal weeklyPerUnitForThisPeriod =
                        calcWeeklyCharge(rentalWeeksForThisFulfillment,
                                rateConfig.getBaseWeekAmount(),
                                rateConfig.getRecursiveAmount()
                        ).totalForPeriod;

                BigDecimal depositPerUnitForCategory = findDeposit(product.getCategory());
                BigDecimal deliveryPerUnit = BigDecimal.ZERO;

                Driver chosenDriver = null;
                double distanceMiles = 0D;
                Long nearestStoreId = null;

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    validateSlot(slotConfig, f.getDeliveryTimeSlotLabel());

                    DeliveryAddress address = deliveryAddressRepo.findById(f.getDeliveryAddressId())
                            .orElseThrow(() -> new AddressNotFoundException("Address " + f.getDeliveryAddressId()));

                    deliveryPerUnit = calculateDeliveryChargeForAddress(address);

                    Optional<StoreLocation> nearest = storeLocationRepo.findAll().stream()
                            .min(Comparator.comparingDouble(s ->
                                    calculateDistance(s.getLatitude(), s.getLongitude(),
                                            address.getLatitude(), address.getLongitude())));
                    if (nearest.isPresent()) {
                        distanceMiles = calculateDistance(
                                nearest.get().getLatitude(), nearest.get().getLongitude(),
                                address.getLatitude(), address.getLongitude());
                        nearestStoreId = nearest.get().getId();
                    }

                    LocalTime[] timeWindow = com.rental.util.SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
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

                int quantity = f.getQuantity();

                BigDecimal weeklyTotal  = weeklyPerUnitForThisPeriod.multiply(BigDecimal.valueOf(quantity));
                BigDecimal depositTotal = depositPerUnitForCategory.multiply(BigDecimal.valueOf(quantity));
                BigDecimal deliveryTotal= deliveryPerUnit.multiply(BigDecimal.valueOf(quantity));

                BigDecimal productTotalRentalAmount = weeklyTotal.add(depositTotal).add(deliveryTotal);

                BigDecimal productRentalFinalPrice = productTotalRentalAmount.compareTo(product.getPrice().multiply(BigDecimal.valueOf(quantity))) > 0
                        ? product.getPrice().multiply(BigDecimal.valueOf(quantity))
                        : productTotalRentalAmount;

                RentalOrderItem orderItem = new RentalOrderItem();
                orderItem.setRentalOrder(orderHeader);
                orderItem.setProduct(product);
                orderItem.setProductCategory(product.getCategory());
                orderItem.setQuantity(quantity);
                orderItem.setRentalPrice(productRentalFinalPrice);
                orderItem.setSecurityDeposit(depositTotal);
                orderItem.setRentalDate(f.getRentalDate());
                orderItem.setReturnDate(f.getReturnDate());
                orderItem.setDeliveryOption(f.getDeliveryOption());
                orderItem.setDeliveryTimeSlotLabel(f.getDeliveryTimeSlotLabel());
                orderItem.setDriver(chosenDriver);

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    orderItem.setDeliveryAddress(deliveryAddressRepo.getReferenceById(f.getDeliveryAddressId()));
                    orderItem.setItemStatus(RentalStatus.PENDING_DISPATCH);

                    String dispatch = genBarcodeUnique();
                    orderItem.setDispatchBarcode(dispatch);

                    if (nearestStoreId != null) {
                        orderItem.setStoreLocation(storeLocationRepo.getReferenceById(nearestStoreId));
                    }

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

                if (product.getAvailableQuantity() < quantity) {
                    throw new InvalidRequestException("Insufficient stock for product " + product.getId());
                }

                rentalOrderItemRepo.save(orderItem);

                if (orderItem.getDeliveryOption() == DeliveryOption.HOME_DELIVERY && orderItem.getDriver() != null) {
                    itemsByDriver.computeIfAbsent(orderItem.getDriver(), d -> new ArrayList<>()).add(orderItem);
                }

                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
                productRepo.save(product);

                totalWeeklyRentalCharge      = totalWeeklyRentalCharge.add(weeklyTotal);
                totalSecurityDepositForOrder = totalSecurityDepositForOrder.add(depositTotal);
                totalDeliveryChargeForOrder  = totalDeliveryChargeForOrder.add(deliveryTotal);

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    totalPayNowForHomeDelivery = totalPayNowForHomeDelivery.add(productRentalFinalPrice);
                } else {
                    totalFinalPriceForStorePickup = totalFinalPriceForStorePickup.add(productRentalFinalPrice);
                    totalDepositForStorePickup    = totalDepositForStorePickup.add(depositTotal);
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
                line.put("productCategory", product.getCategory());
                line.put("quantity", quantity);
                line.put("rentalDate", f.getRentalDate().toString());
                line.put("returnDate", f.getReturnDate().toString());
                line.put("deliveryOption", f.getDeliveryOption().name());
                line.put("timeSlotLabel", f.getDeliveryTimeSlotLabel() == null ? "" : f.getDeliveryTimeSlotLabel());
                line.put("deliveryAddressLine", deliveryAddressLine == null ? "" : deliveryAddressLine);
                line.put("storeLocationLine",  storeLocationLine  == null ? "" : storeLocationLine);

                line.put("productWeeklyCharge",    weeklyPerUnitForThisPeriod.setScale(2, RoundingMode.HALF_UP));
                line.put("productSecurityDeposit", depositPerUnitForCategory.setScale(2, RoundingMode.HALF_UP));
                line.put("productDeliveryCharge",  deliveryPerUnit.setScale(2, RoundingMode.HALF_UP));

                line.put("productTotalWeeklyCharge",   weeklyTotal.setScale(2, RoundingMode.HALF_UP));
                line.put("productTotalSecurityDeposit",depositTotal.setScale(2, RoundingMode.HALF_UP));
                line.put("productTotalDeliveryCharge", deliveryTotal.setScale(2, RoundingMode.HALF_UP));

                line.put("productTotalRentalAmount", productTotalRentalAmount.setScale(2, RoundingMode.HALF_UP));
                line.put("productPrice",             product.getPrice().setScale(2, RoundingMode.HALF_UP));
                line.put("productTotalAmount",       product.getPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP));

                line.put("productRentalFinalPrice", productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));
                line.put("FinalPrice", productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));

                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
                    line.put("productDistanceMiles",
                            BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
                }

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
            for (RentalOrderItem rio : rentalOrderItemRepo.findByRentalOrder(orderHeader)) {
                if (rio.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
                    try {
                        String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
                        String longUrl  = base + "/scan/pickup/" + rio.getId();

                        String hri = (longUrl.length() <= 72)
                                ? longUrl
                                : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));

                        byte[] png = barcodeService.toCode128PngWithText(
                                longUrl, BRC_WIDTH, BRC_BAR_HEIGHT, BRC_FONT_SIZE, hri, BRC_SCALE
                        );

                        String s3key = "pickup-link-" + rio.getId() + ".png";
                        String url   = s3Service.uploadBytes(png, "barcodes", "image/png", s3key);

                        emailService.sendStorePickupBarcodeEmailToCustomer(user, rio, url, png);
                    } catch (Exception ex) {
                        log.warn("Failed to send pickup barcode email for item {}: {}", rio.getId(), ex.getMessage());
                    }
                }
            }

            if (!itemsByDriver.isEmpty()) {
                for (Map.Entry<Driver, List<RentalOrderItem>> e : itemsByDriver.entrySet()) {
                    Driver d = e.getKey();
                    List<RentalOrderItem> driverItems = e.getValue();
                    try {
                        emailService.sendDriverAssignmentEmail(d, orderHeader, driverItems);
                    } catch (Exception ex) {
                        log.warn("Failed to send driver assignment email to {} for order {}: {}",
                                d != null ? d.getEmail() : "unknown", orderHeader.getId(), ex.getMessage());
                    }
                }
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
    @Transactional(readOnly = true)
    public ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId) {
        RentalOrder order = rentalOrder(orderId);
        return ResponseBuilder.build(HttpStatus.OK, "Order fetched successfully", mapEntityToDto(order));
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<SuccessResponse> getRentalOrdersByUser(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
        List<RentalOrderDTO> dtos = rentalOrderRepo.findByUser(user).stream()
                .map(this::mapEntityToDto)
                .collect(Collectors.toList());
        return ResponseBuilder.build(HttpStatus.OK, "Orders fetched successfully", dtos);
    }

//    public ResponseEntity<SuccessResponse> getAllRentalOrders(
//            int page, int size, String sortBy, String direction,
//            String status, Long userId,String userName,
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

    @Override
    public ResponseEntity<SuccessResponse> getAllRentalOrders(
            int page, int size, String sortBy, String direction,
            String status, Long userId, String userName,
            LocalDate rentalDate, LocalDate returnDate) {

        // defensive sort whitelist (adjust as your entity fields allow)
        Set<String> allowedSort = Set.of("id", "createdAt", "totalCost", "rentalStatus");
        if (sortBy == null || !allowedSort.contains(sortBy)) {
            sortBy = "id";
        }

        Sort.Direction sortDir = Sort.Direction.fromOptionalString(direction).orElse(Sort.Direction.ASC);
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDir, sortBy));

        Specification<RentalOrder> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();

            // status filter (defensive against bad enum values)
            if (status != null && !status.isBlank()) {
                try {
                    preds.add(cb.equal(root.get("rentalStatus"),
                            RentalStatus.valueOf(status.trim().toUpperCase())));
                } catch (IllegalArgumentException ignore) {
                    // invalid status -> force empty result
                    preds.add(cb.disjunction()); // always FALSE
                }
            }

            // userId filter
            if (userId != null) {
                preds.add(cb.equal(root.get("user").get("id"), userId));
            }

            // userName filter: case-insensitive, matches first, last, or "first last"
            if (userName != null && !userName.isBlank()) {
                String q = "%" + userName.trim().toLowerCase() + "%";
                Join<RentalOrder, ?> userJoin = root.join("user", JoinType.LEFT);

                // COALESCE to avoid null issues with lower/concat/like
                Expression<String> fn = cb.lower(
                        cb.coalesce(userJoin.get("firstName"), cb.literal("")));
                Expression<String> ln = cb.lower(
                        cb.coalesce(userJoin.get("lastName"), cb.literal("")));
                Expression<String> full = cb.concat(cb.concat(fn, cb.literal(" ")), ln);

                preds.add(cb.or(
                        cb.like(fn, q),
                        cb.like(ln, q),
                        cb.like(full, q)
                ));
            }

            // date filters on items (LEFT join since not all orders may have items yet)
            Join<RentalOrder, RentalOrderItem> itemsJoin = root.join("rentalOrderItems", JoinType.LEFT);
            if (rentalDate != null) {
                preds.add(cb.greaterThanOrEqualTo(itemsJoin.get("rentalDate"), rentalDate));
            }
            if (returnDate != null) {
                preds.add(cb.lessThanOrEqualTo(itemsJoin.get("returnDate"), returnDate));
            }

            query.distinct(true); // avoid duplicates due to join
            return preds.isEmpty() ? cb.conjunction() : cb.and(preds.toArray(new Predicate[0]));
        };

        Page<RentalOrder> pageRes = rentalOrderRepo.findAll(spec, pageable);

        Map<String, Object> resp = new HashMap<>();
        resp.put("orders", pageRes.getContent().stream().map(this::mapEntityToDto).collect(Collectors.toList()));
        resp.put("currentPage", pageRes.getNumber());
        resp.put("totalItems", pageRes.getTotalElements());
        resp.put("totalPages", pageRes.getTotalPages());

        return ResponseBuilder.build(HttpStatus.OK, "Orders retrieved successfully", resp);
    }

    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId) {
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
//        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item is in PENDING_STORE_PICKUP state.", null);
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
//            PaymentIntentCreateParams params =
//                    PaymentIntentCreateParams.builder()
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
//            PaymentIntent pi = PaymentIntent.create(params);
//
//            if (!"succeeded".equals(pi.getStatus())) {
//                return ResponseBuilder.build(
//                        HttpStatus.PAYMENT_REQUIRED,
//                        "Card charge did not succeed.",
//                        Map.of(
//                                "stripeStatus", pi.getStatus(),
//                                "paymentIntentId", pi.getId()
//                        )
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
//        } catch (StripeException ex) {
//            log.error("Stripe charge failed: {}", ex.getMessage(), ex);
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Stripe error while charging the saved card.",
//                    ex.getMessage()
//            );
//        } catch (Exception ex) {
//            log.error("Unexpected error during Stripe charge: {}", ex.getMessage(), ex);
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Unexpected error while charging the saved card.",
//                    ex.getMessage()
//            );
//        }
//    }
    
    
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId) {
        RentalOrder order = rentalOrderRepo.findById(orderId)
                .orElseThrow(() -> new RentalOrderNotFoundException("Rental Order Not Found"));

        // --- Start: Build base response data upfront ---
        Map<String, Object> responseData = new HashMap<>();
        responseData.put("orderId", orderId);
        responseData.put("itemId", itemId);

        User user = order.getUser();
        if (user != null) {
            String fullName = (user.getFirstName() + " " + user.getLastName()).trim();
            if (!fullName.isBlank()) {
                responseData.put("userFullName", fullName);
            }
        }
        // --- End: Build base response data upfront ---

        List<RentalOrderItem> list = itemsOf(orderId, itemId);
        if (list.size() != 1) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Invalid item reference.", responseData);
        }
        RentalOrderItem it = list.get(0);

        if (it.getDeliveryOption() != DeliveryOption.STORE_PICKUP) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a STORE_PICKUP item.", responseData);
        }
        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item is not in PENDING_STORE_PICKUP state.", responseData);
        }

        if (!Boolean.TRUE.equals(order.getCardOnFileConsent())) {
            responseData.put("amountCharged", 0);
            return ResponseBuilder.build(
                    HttpStatus.OK,
                    "Nothing left to pay (no card on file; full store-pickup amount collected at checkout).",
                    responseData
            );
        }

        BigDecimal deposit = Optional.ofNullable(it.getSecurityDeposit()).orElse(BigDecimal.ZERO);
        BigDecimal outstanding = it.getRentalPrice().subtract(deposit).setScale(2, RoundingMode.HALF_UP);

        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            responseData.put("amountCharged", 0);
            return ResponseBuilder.build(HttpStatus.OK, "Nothing left to pay.", responseData);
        }

        String pmId = order.getStripePaymentMethodId();
        String customerId = order.getStripeCustomerId();
        if (pmId == null || pmId.isBlank() || customerId == null || customerId.isBlank()) {
            return ResponseBuilder.build(
                    HttpStatus.BAD_REQUEST,
                    "No saved card on file. Please add a card or set a default card to proceed.",
                    responseData
            );
        }

        Stripe.apiKey = stripeSecretKey;
        try {
            long amountInCents = outstanding
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();

            PaymentIntentCreateParams params =
                    PaymentIntentCreateParams.builder()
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

            PaymentIntent pi = PaymentIntent.create(params);

            responseData.put("paymentIntentId", pi.getId());

            if (!"succeeded".equals(pi.getStatus())) {
                responseData.put("stripeStatus", pi.getStatus());
                return ResponseBuilder.build(
                        HttpStatus.PAYMENT_REQUIRED,
                        "Card charge did not succeed.",
                        responseData
                );
            }

            order.setPaymentMethod(PaymentMethod.CARD_ON_FILE);
            rentalOrderRepo.save(order);

            responseData.put("amountCharged", outstanding);
            return ResponseBuilder.build(
                    HttpStatus.OK,
                    "Balance collected successfully for the item.",
                    responseData
            );

        } catch (StripeException ex) {
            log.error("Stripe charge failed: {}", ex.getMessage(), ex);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Stripe error while charging the saved card.",
                    ex.getMessage()
            );
        } catch (Exception ex) {
            log.error("Unexpected error during Stripe charge: {}", ex.getMessage(), ex);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unexpected error while charging the saved card.",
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
                        .setScale(0, RoundingMode.HALF_UP).longValueExact();

                RefundCreateParams params = RefundCreateParams.builder()
                        .setPaymentIntent(order.getStripePaymentIntentId())
                        .setAmount(refundCents)
                        .build();
                Refund.create(params);
            }
        } catch (StripeException ex) {
            log.error("Stripe refund failed: {}", ex.getMessage(), ex);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to process refund for cancellation.",
                    ex.getMessage()
            );
        } catch (Exception ex) {
            log.error("Unexpected error refunding: {}", ex.getMessage(), ex);
            return ResponseBuilder.build(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unexpected error while refunding for cancellation.",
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

    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
        RentalOrderDTO dto = new RentalOrderDTO();
        dto.setId(ro.getId());
        
        if (ro.getUser() != null) {
            String fn = ro.getUser().getFirstName();
            String ln = ro.getUser().getLastName();
            dto.setUserFirstName(fn);
            dto.setUserLastName(ln);
            dto.setUserFullName(joinNames(fn, ln)); // "First Last" or null if both missing
        }
        
        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setUserFullName(ro.getUser() != null ? ro.getUserFullName() : null);
        dto.setTotalCost(ro.getTotalCost());
        dto.setDeliveryStatus(ro.getRentalStatus());
        dto.setAmountPaidAtCheckout(ro.getAmountPaidAtCheckout());
        dto.setCreatedAt(ro.getCreatedAt());

        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(ro);

        dto.setOrderItems(
                items.stream()
                        .map(i -> {
                            String category = i.getProductCategory();
                            if (category == null && i.getProduct() != null) {
                                Object pc = i.getProduct().getCategory();
                                if (pc != null) {
                                    if (pc instanceof String s) category = s;
                                    else {
                                        try { category = (String) pc.getClass().getMethod("getName").invoke(pc); }
                                        catch (Exception ignore) {}
                                    }
                                }
                            }

                            DeliveryAddressDTO daDto = null;
                            if (i.getDeliveryAddress() != null) {
                                daDto = new DeliveryAddressDTO(
                                        i.getDeliveryAddress().getStreet(),
                                        i.getDeliveryAddress().getCity(),
                                        i.getDeliveryAddress().getState(),
                                        i.getDeliveryAddress().getZipCode()
                                );
                            }

                            StoreLocationDTO slDto = null;
                            if (i.getStoreLocation() != null) {
                                slDto = new StoreLocationDTO(i.getStoreLocation().getName(),
                                        i.getStoreLocation().getAddress()
                                );
                            }

                            return new RentalOrderDTO.OrderItemDTO(
                                    i.getId(),
                                    i.getProduct() != null ? i.getProduct().getId() : null,
                                    i.getProduct() != null ? i.getProduct().getName() : null,
                                    category,
                                    daDto,
                                    slDto,
                                    i.getQuantity(),
                                    i.getRentalPrice(),
                                    i.getSecurityDeposit(),
                                    i.getRentalDate(),
                                    i.getReturnDate(),
                                    i.getActualReturnDate(),
                                    i.getLateFee(),
                                    i.getDeliveryOption() != null ? i.getDeliveryOption().name() : null,
                                    i.getItemStatus() != null ? i.getItemStatus().name() : null,
                                    i.getDeliveryTimeSlotLabel(),
                                    i.getDispatchBarcode(),
                                    i.getDispatchScannedAt(),
                                    i.getPickupBarcode(),
                                    i.getPickupScannedAt(),
                                    i.getPickupBarcodeExpiresAt(),
                                    i.getReturnBarcode(),
                                    i.getReturnScannedAt(),
                                    i.getReturnBarcodeExpiresAt(),
                                    i.getDeliveryProofPhotoUrl(),
                                    i.getDeliveryProofSignatureUrl(),
                                    i.getDeliveredAt(),
                                    i.getPickedUpByName(),
                                    i.getPickedUpByEmail(),
                                    i.getReminder3dSentAt(),
                                    i.getReminder1dSentAt(),
                                    i.getReturnPickupSlotLabel(),
                                    i.getReturnPickupAssignedAt()
                            );
                        })
                        .toList()
        );

        return dto;
    }

    
    private static String joinNames(String first, String last) {
        String f = first == null ? "" : first.trim();
        String l = last == null ? "" : last.trim();
        String full = (f + " " + l).trim();
        return full.isEmpty() ? null : full;
    }
    
    @Override
    public ResponseEntity<SuccessResponse> getItemByBarcode(String code) {
        return findByAnyBarcode(code)
                .map(it -> ResponseBuilder.build(HttpStatus.OK, "Item found", renderItemPayload(it)))
                .orElseGet(() -> ResponseBuilder.build(HttpStatus.NOT_FOUND, "No item for this barcode", null));
    }

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> scanDispatchByCode(String code) {
        if (code == null || code.isBlank())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);

        Optional<Long> idOpt = parseItemIdFromScanUrl(code, "dispatch");
        if (idOpt.isPresent()) {
            Long itemId = idOpt.get();
            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));
            if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));

            it.setDispatchScannedAt(Instant.now());
            updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);

            if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
                String ret = genBarcodeUnique();
                it.setReturnBarcode(ret);
                it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
                rentalOrderItemRepo.save(it);
            }

            try {
                String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
                String longUrl = base + "/scan/return/" + it.getId();
                String hri = (longUrl.length() <= 72)
                        ? longUrl
                        : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length()-36));
                byte[] png = barcodeService.toCode128PngWithText(longUrl, BRC_WIDTH, BRC_BAR_HEIGHT, BRC_FONT_SIZE, hri, BRC_SCALE);

                String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
                emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);

            } catch (Exception ex) {
                log.warn("Out-for-delivery email (with return link) failed for item {}: {}", it.getId(), ex.getMessage());
            }

            return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
        }

        var opt = rentalOrderItemRepo.findByDispatchBarcode(code.trim());
        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
        RentalOrderItem it = opt.get();

        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
        if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));

        it.setDispatchScannedAt(Instant.now());
        updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);

        if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
            String ret = genBarcodeUnique();
            it.setReturnBarcode(ret);
            it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
            rentalOrderItemRepo.save(it);
        }

        try {
            String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
            String longUrl = base + "/scan/return/" + it.getId();
            String hri = (longUrl.length() <= 72)
                    ? longUrl
                    : longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length()-36);
            byte[] png = barcodeService.toCode128PngWithText(longUrl, BRC_WIDTH, BRC_BAR_HEIGHT, BRC_FONT_SIZE, hri, BRC_SCALE);

            String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);

        } catch (Exception ex) {
            log.warn("Out-for-delivery email (with return link) failed for item {}: {}", it.getId(), ex.getMessage());
        }

        return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
    }
    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature) {
        if (code == null || code.isBlank())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);

        Optional<RentalOrderItem> optItem = Optional.empty();

        var idOpt = parseItemIdFromScanUrl(code.trim(), "proof");
        if (idOpt.isPresent()) {
            optItem = rentalOrderItemRepo.findById(idOpt.get());
        }
        if (optItem.isEmpty()) optItem = findByAnyBarcode(code);
        if (optItem.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);

        RentalOrderItem it = optItem.get();

        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a home-delivery item", renderItemPayload(it));
        if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be OUT_FOR_DELIVERY for proof", renderItemPayload(it));
        if (photo == null || photo.isEmpty())
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Proof photo required", null);

        try {
            byte[] photoBytes = photo.getBytes();
            String photoKey = "delivery-proof-" + it.getId() + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID() + extOf(photo.getOriginalFilename());
            String photoUrl = s3Service.uploadBytes(
                    photoBytes,
                    "delivery-proofs",
                    photo.getContentType() != null ? photo.getContentType() : "image/jpeg",
                    photoKey
            );

            String sigUrl = null;
            byte[] sigBytes = null;
            if (signature != null && !signature.isEmpty()) {
                sigBytes = signature.getBytes();
                String sigKey = "delivery-proof-sign-" + it.getId() + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID() + extOf(signature.getOriginalFilename());
                sigUrl = s3Service.uploadBytes(
                        sigBytes,
                        "delivery-proofs",
                        signature.getContentType() != null ? signature.getContentType() : "image/jpeg",
                        sigKey
                );
            }

            it.setDeliveryProofPhotoUrl(photoUrl);
            it.setDeliveryProofSignatureUrl(sigUrl);
            it.setDeliveredAt(Instant.now());
            updateItemStatus(it, RentalStatus.IN_RENTAL);

            try {
                List<String> urls = new ArrayList<>();
                urls.add(photoUrl);
                if (sigUrl != null) urls.add(sigUrl);

                List<byte[]> inlines = new ArrayList<>();
                inlines.add(photoBytes);
                if (sigBytes != null) inlines.add(sigBytes);

                emailService.sendDeliveryProofEmail(
                        it.getRentalOrder().getUser(),
                        it,
                        urls,
                        inlines
                );
            } catch (Exception ex) {
                log.warn("Failed to send delivery proof email for item {}: {}", it.getId(), ex.getMessage());
            }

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
        var idOpt = parseItemIdFromScanUrl(c, "return");
        if (idOpt.isPresent()) {
            RentalOrderItem it = rentalOrderItemRepo.findById(idOpt.get())
                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));

            if (it.getItemStatus() != RentalStatus.IN_RENTAL)
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be IN_RENTAL", renderItemPayload(it));

            Instant now = Instant.now();
            it.setReturnScannedAt(now);
            it.setActualReturnDate(LocalDate.now(ZONE_ID));
            it.setLateFee(calculateLateFeeForItem(it));
            updateItemStatus(it, RentalStatus.CLOSED);

            Product p = it.getProduct();
            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
            productRepo.save(p);

            it.setReturnBarcodeExpiresAt(now);
            it.setPickupBarcodeExpiresAt(now);
            rentalOrderItemRepo.save(it);

            return ResponseBuilder.build(HttpStatus.OK, "Returned → CLOSED", renderItemPayload(it));
        }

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
        it.setActualReturnDate(LocalDate.now(ZONE_ID));
        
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

    @Override
    @Transactional
    public ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request) {
        if (request == null || request.getCode() == null || request.getCode().isBlank()) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
        }
        String raw = request.getCode().trim();

        var idOpt = parseItemIdFromScanUrl(raw, "pickup");
        if (idOpt.isPresent()) {
            RentalOrderItem it = rentalOrderItemRepo.findById(idOpt.get())
                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));

            if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
            }

            User customer = it.getRentalOrder().getUser();
            if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
                boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
                        && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
                        && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
                if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
                it.setPickedUpByName((request.getAltFirstName()==null?"":request.getAltFirstName())+" "+(request.getAltLastName()==null?"":request.getAltLastName()));
                it.setPickedUpByEmail(request.getAltEmail());
            } else {
                it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
                it.setPickedUpByEmail(customer.getEmail());
            }

            it.setPickupScannedAt(Instant.now());
            updateItemStatus(it, RentalStatus.IN_RENTAL);

            if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
                String ret = (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank())
                        ? it.getPickupBarcode()
                        : genBarcodeUnique();
                it.setReturnBarcode(ret);
                it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
                rentalOrderItemRepo.save(it);
            }

            try {
                String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
                String longUrl  = base + "/scan/return/" + it.getId();

                String hri = (longUrl.length() <= 72)
                        ? longUrl
                        : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));

                byte[] png = barcodeService.toCode128PngWithText(longUrl, BRC_WIDTH, BRC_BAR_HEIGHT, BRC_FONT_SIZE, hri, BRC_SCALE);

                String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
                emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
            } catch (Exception ex) {
                log.warn("Failed to send URL-backed RETURN barcode after pickup for item {}: {}", it.getId(), ex.getMessage());
            }

            return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL (return link barcode emailed)", renderItemPayload(it));
        }

        var opt = rentalOrderItemRepo.findByPickupBarcode(raw);
        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);

        RentalOrderItem it = opt.get();

        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP &&
            it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
        }

        User customer = it.getRentalOrder().getUser();
        if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
            boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
                    && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
                    && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
            if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
            it.setPickedUpByName((request.getAltFirstName()==null?"":request.getAltFirstName())+" "+(request.getAltLastName()==null?"":request.getAltLastName()));
            it.setPickedUpByEmail(request.getAltEmail());
        } else {
            it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
            it.setPickedUpByEmail(customer.getEmail());
        }

        it.setPickupScannedAt(Instant.now());
        updateItemStatus(it, RentalStatus.IN_RENTAL);

        if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
            String ret = (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank())
                    ? it.getPickupBarcode()
                    : genBarcodeUnique();
            it.setReturnBarcode(ret);
            it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
            rentalOrderItemRepo.save(it);
        }

        try {
            String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
            String longUrl  = base + "/scan/return/" + it.getId();

            String hri = (longUrl.length() <= 72)
                    ? longUrl
                    : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));

            byte[] png = barcodeService.toCode128PngWithText(longUrl, BRC_WIDTH, BRC_BAR_HEIGHT, BRC_FONT_SIZE, hri, BRC_SCALE);

            String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
        } catch (Exception ex) {
            log.warn("Failed to send URL-backed RETURN barcode after pickup for item {}: {}", it.getId(), ex.getMessage());
        }

        return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL (return link barcode emailed)", renderItemPayload(it));
    }

	@Override
	public ResponseEntity<SuccessResponse> getRentalItemByItemId(Long itemId) {
	 	
        return rentalOrderItemRepo.findById(itemId)
                .map(it -> ResponseBuilder.build(HttpStatus.OK, "Item fetched successfully", renderItemPayload(it)))
                .orElseGet(() -> ResponseBuilder.build(HttpStatus.NOT_FOUND, "Item not found: " + itemId, null));

	}

	@Override
	public ResponseEntity<SuccessResponse> getRentalItemByOrderAndItem(Long orderId, Long itemId) {
		return rentalOrderItemRepo.findById(itemId)
                .map(it -> {
                    if (it.getRentalOrder() == null || !it.getRentalOrder().getId().equals(orderId)) {
                        return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item does not belong to order", null);
                    }
                    return ResponseBuilder.build(HttpStatus.OK, "Item fetched successfully", renderItemPayload(it));
                })
                .orElseGet(() -> ResponseBuilder.build(HttpStatus.NOT_FOUND, "Item not found: " + itemId, null));

	}

}


//================================================================

//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.enums.DeliveryOption;
//import com.rental.enums.PaymentMethod;
//import com.rental.enums.RentalStatus;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.BarcodeService;
//import com.rental.service.EmailService;
//import com.rental.service.RentalService;
//import jakarta.persistence.criteria.Join;
//import jakarta.persistence.criteria.JoinType;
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
//import org.springframework.web.multipart.MultipartFile;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.*;
//import java.time.temporal.ChronoUnit;
//import java.util.*;
//import java.util.stream.Collectors;
//
//// Stripe
//import com.stripe.Stripe;
//import com.stripe.exception.StripeException;
//import com.stripe.model.PaymentIntent;
//import com.stripe.model.Refund;
//import com.stripe.param.PaymentIntentCreateParams;
//import com.stripe.param.RefundCreateParams;
//
///**
// * RentalServiceImpl
// * - Only Code128 barcodes; each barcode encodes a full path URL like:
// *   /scan/dispatch/{itemId}, /scan/pickup/{itemId}, /scan/return/{itemId}, /scan/proof/{itemId}
// * - Scanning opens those URLs (handled by controllers) and invokes this service.
// * - Includes Stripe charge (collect balance) & refund (cancel) logic.
// */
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
//    @Autowired private S3Service s3Service;
//    @Autowired private BarcodeService barcodeService;
//
//    @Value("${app.public-base-url:}")
//    private String publicBaseUrl;
//
//    @Value("${stripe.secret.key:}")
//    private String stripeSecretKey;
//
//    private static final BigDecimal LATE_FEE_PERCENTAGE = BigDecimal.valueOf(0.10);
//    private static final double EARTH_RADIUS_MILES = 3958.8;
//    private static final ZoneId TZ = ZoneId.of("America/New_York");
//    private static final ZoneId ZONE_ID = ZoneId.of("America/New_York");
//    private static final BigDecimal CANCELLATION_PENALTY_PERCENT = new BigDecimal("0.15");
//
//    private static final int BARCODE_LEN = 14;
//    private final java.security.SecureRandom rng = new java.security.SecureRandom();
//
//    // ======================================================================
//    // Helpers
//    // ======================================================================
//
//    private String genBarcodeUnique() {
//        final char[] alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ".toCharArray();
//        while (true) {
//            StringBuilder sb = new StringBuilder(BARCODE_LEN);
//            for (int i = 0; i < BARCODE_LEN; i++)
//                sb.append(alphabet[rng.nextInt(alphabet.length)]);
//            String code = sb.toString();
//            boolean exists =
//                    rentalOrderItemRepo.findByDispatchBarcode(code).isPresent()
//                            || rentalOrderItemRepo.findByPickupBarcode(code).isPresent()
//                            || rentalOrderItemRepo.findByReturnBarcode(code).isPresent();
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
//        m.put("productCategory", it.getProduct() != null ? it.getProduct().getCategory() : null);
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
//    /** Extract itemId from URLs like ".../scan/{action}/{id}" */
//    private Optional<Long> parseItemIdFromScanUrl(String raw, String expectedAction) {
//        if (raw == null || raw.isBlank()) return Optional.empty();
//        String s = raw.trim();
//        int idx = s.indexOf("/scan/");
//        if (idx < 0) return Optional.empty();
//        String tail = s.substring(idx + "/scan/".length()); // "{action}/{id}[?...]", etc.
//        String[] parts = tail.split("[/?#]", 3);
//        if (parts.length < 2) return Optional.empty();
//        String action = parts[0];
//        String idStr  = parts[1];
//        if (!expectedAction.equalsIgnoreCase(action)) return Optional.empty();
//        try {
//            return Optional.of(Long.parseLong(idStr));
//        } catch (NumberFormatException e) {
//            return Optional.empty();
//        }
//    }
//
//    private static String extOf(String name) {
//        if (name == null) return ".jpg";
//        int dot = name.lastIndexOf('.');
//        return dot > -1 ? name.substring(dot) : ".jpg";
//    }
//
//    private RentalOrder rentalOrder(Long orderId) {
//        return rentalOrderRepo.findById(orderId)
//                .orElseThrow(() -> new RentalOrderNotFoundException("Rental order not found with ID: " + orderId));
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
//    private static class WeeklyChargeResult { BigDecimal totalForPeriod; }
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
//        LocalTime[] win = com.rental.util.SlotLabelUtil.parseSlotLabel(label);
//        if (win[0].isBefore(cfg.getDeliveryServicesStartTime()) ||
//                win[1].isAfter(cfg.getDeliveryServicesEndTime())) {
//            throw new SlotOutOfServiceHoursException("Time Slot outside service hours");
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
//        BigDecimal cap = it.getProduct().getPrice().multiply(BigDecimal.valueOf(it.getQuantity()));
//        if (extraForItem.compareTo(cap) > 0) extraForItem = cap;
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
//    // ======================================================================
//    // RentalService API
//    // ======================================================================
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> initiateRentalOrder(@Valid RentalOrderRequest req) {
//        boolean consent = Boolean.TRUE.equals(req.getCardOnFileConsent());
//
//        if (req.getUserId() == null) throw new UnauthorizedException("User ID is required to initiate a rental order. Please log in.");
//
//        User user = userRepo.findById(req.getUserId())
//                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + req.getUserId()));
//
//        List<CartItem> cartItems = cartItemRepo.findByUser(user);
//        if (cartItems.isEmpty()) throw new CartEmptyException("Cart is empty. Cannot initiate an order.");
//
//        Map<Long, CartItem> cartMap = cartItems.stream()
//                .collect(Collectors.toMap(ci -> ci.getProduct().getId(), ci -> ci));
//
//        if (req.getItems() == null || req.getItems().isEmpty()) throw new InvalidRequestException("At least one item is required");
//
//        Set<Long> requestedIds = new HashSet<>();
//        for (ItemRequest itemReq : req.getItems()) {
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            if (ci == null) throw new InvalidRequestException("Product " + itemReq.getProductId() + " not in cart");
//            int sumQty = itemReq.getFulfillments().stream().mapToInt(FulfillmentRequest::getQuantity).sum();
//            if (sumQty != ci.getQuantity())
//                throw new InvalidRequestException("Total fulfillment quantities must equal cart quantity for product " + itemReq.getProductId());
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
//        Set<String> categories = cartItems.stream().map(ci -> ci.getProduct().getCategory()).collect(Collectors.toSet());
//        List<CostManagement> depositConfigs = costManagementRepo.findByCategoryIn(categories);
//
//        BigDecimal totalHomeDeliveryAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupAmount = BigDecimal.ZERO;
//        BigDecimal totalStorePickupDeposit = BigDecimal.ZERO;
//
//        BigDecimal totalWeeklyCharge = BigDecimal.ZERO;
//        BigDecimal totalDeposit = BigDecimal.ZERO;
//        BigDecimal totalDeliveryCharge = BigDecimal.ZERO;
//
//        Map<String, Map<String, Object>> agg = new LinkedHashMap<>();
//
//        for (ItemRequest itemReq : req.getItems()) {
//            CartItem ci = cartMap.get(itemReq.getProductId());
//            Product prod = ci.getProduct();
//
//            BigDecimal depositPerUnit = depositConfigs.stream()
//                    .filter(c -> c.getCategory().equalsIgnoreCase(prod.getCategory()))
//                    .map(CostManagement::getSecurityDeposit)
//                    .findFirst().orElse(BigDecimal.ZERO);
//
//            for (FulfillmentRequest f : itemReq.getFulfillments()) {
//                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate()))
//                    throw new InvalidDateRangeException("Rental date must be on/before return date");
//                if (f.getQuantity() <= 0) throw new InvalidRequestException("Quantity must be greater than zero");
//
//                int qty = f.getQuantity();
//                long weeks = (long) Math.ceil((ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                WeeklyChargeResult wcr = calcWeeklyCharge(weeks, rateCfg.getBaseWeekAmount(), rateCfg.getRecursiveAmount());
//
//                BigDecimal deliveryPerUnit = BigDecimal.ZERO;
//                double distanceMiles = 0D;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    validateSlot(slotCfg, f.getDeliveryTimeSlotLabel());
//                    LocalTime[] slotTimes = com.rental.util.SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
//                    if (slotTimes[0].isBefore(slotCfg.getDeliveryServicesStartTime()) ||
//                            slotTimes[1].isAfter(slotCfg.getDeliveryServicesEndTime())) {
//                        throw new InvalidSlotLabelException("Time slot outside service hours");
//                    }
//
//                    DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() -> new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//
//                    deliveryPerUnit = calculateDeliveryChargeForAddress(addr);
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
//                BigDecimal weeklyPerUnit = wcr.totalForPeriod; // per-unit weekly for the period
//                BigDecimal weeklyTotal   = weeklyPerUnit.multiply(BigDecimal.valueOf(qty));
//
//                BigDecimal depositTotal  = depositPerUnit.multiply(BigDecimal.valueOf(qty));
//                BigDecimal deliveryTotal = deliveryPerUnit.multiply(BigDecimal.valueOf(qty));
//
//                BigDecimal productTotalRentalAmount = weeklyTotal.add(depositTotal).add(deliveryTotal);
//
//                BigDecimal productRentalFinalPrice = productTotalRentalAmount.compareTo(prod.getPrice().multiply(BigDecimal.valueOf(qty))) > 0
//                        ? prod.getPrice().multiply(BigDecimal.valueOf(qty))
//                        : productTotalRentalAmount;
//
//                totalWeeklyCharge   = totalWeeklyCharge.add(weeklyTotal);
//                totalDeposit        = totalDeposit.add(depositTotal);
//                totalDeliveryCharge = totalDeliveryCharge.add(deliveryTotal);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalHomeDeliveryAmount = totalHomeDeliveryAmount.add(productRentalFinalPrice);
//                } else {
//                    totalStorePickupAmount = totalStorePickupAmount.add(productRentalFinalPrice);
//                    totalStorePickupDeposit = totalStorePickupDeposit.add(depositTotal);
//                }
//
//                String key = prod.getId()
//                        + "|" + f.getRentalDate() + "-" + f.getReturnDate()
//                        + "|" + f.getDeliveryOption()
//                        + "|" + (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY
//                        ? f.getDeliveryAddressId() + "/" + f.getDeliveryTimeSlotLabel()
//                        : f.getStoreLocationId());
//
//                if (!agg.containsKey(key)) {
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
//                    row.put("productWeeklyCharge", weeklyPerUnit);
//                    row.put("productSecurityDeposit", depositPerUnit);
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productDeliveryCharge", deliveryPerUnit);
//                        row.put("productDistanceMiles",
//                                BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
//                    }
//
//                    row.put("productTotalWeeklyCharge",   weeklyTotal.setScale(2, RoundingMode.HALF_UP));
//                    row.put("productTotalSecurityDeposit", depositTotal.setScale(2, RoundingMode.HALF_UP));
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        row.put("productTotalDeliveryCharge", deliveryTotal.setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        DeliveryAddress addr = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                                .orElseThrow(() -> new AddressNotFoundException("Address not found: " + f.getDeliveryAddressId()));
//                        row.put("productDeliveryAddress", Map.of(
//                                "street", addr.getStreet(),
//                                "city", addr.getCity(),
//                                "state", addr.getState(),
//                                "zipCode", addr.getZipCode()));
//                        row.put("productDeliveryTimeSlotLabel", f.getDeliveryTimeSlotLabel());
//                    } else {
//                        StoreLocation sl = storeLocationRepo.findById(f.getStoreLocationId())
//                                .orElseThrow(() -> new StoreNotFoundException("Store not found: " + f.getStoreLocationId()));
//                        row.put("storeLocation", Map.of(
//                                "storeName", sl.getName(),
//                                "storeAddress", sl.getAddress(),
//                                "pickupInstructions", "Collect at " + sl.getName() + ", " + sl.getAddress() + "; pay at pickup"));
//                    }
//
//                    row.put("productQuantity", qty);
//
//                    row.put("productTotalAmount",
//                            prod.getPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP));
//
//                    row.put("productTotalRentalAmount", productTotalRentalAmount.setScale(2, RoundingMode.HALF_UP));
//                    row.put("productRentalFinalPrice",  productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                        if (consent) {
//                            row.put("payNowForProductStorePickup",  depositTotal.setScale(2, RoundingMode.HALF_UP));
//                            row.put("dueAmountForProductStorePickup",
//                                    productRentalFinalPrice.subtract(depositTotal).setScale(2, RoundingMode.HALF_UP));
//                        } else {
//                            row.put("payNowForProductStorePickup",  productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));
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
//                            prevW.add(weeklyTotal).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevDep = new BigDecimal(row.get("productTotalSecurityDeposit").toString());
//                    row.put("productTotalSecurityDeposit",
//                            prevDep.add(depositTotal).setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                        BigDecimal prevDel = new BigDecimal(row.get("productTotalDeliveryCharge").toString());
//                        row.put("productTotalDeliveryCharge",
//                                prevDel.add(deliveryTotal).setScale(2, RoundingMode.HALF_UP));
//                    }
//
//                    BigDecimal prevRent = new BigDecimal(row.get("productTotalRentalAmount").toString());
//                    row.put("productTotalRentalAmount",
//                            prevRent.add(productTotalRentalAmount).setScale(2, RoundingMode.HALF_UP));
//
//                    BigDecimal prevFinal = new BigDecimal(row.get("productRentalFinalPrice").toString());
//                    row.put("productRentalFinalPrice",
//                            prevFinal.add(productRentalFinalPrice).setScale(2, RoundingMode.HALF_UP));
//
//                    if (f.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                        BigDecimal prevPayNow = new BigDecimal(row.get("payNowForProductStorePickup").toString());
//                        BigDecimal prevDue    = new BigDecimal(row.get("dueAmountForProductStorePickup").toString());
//                        if (consent) {
//                            row.put("payNowForProductStorePickup",
//                                    prevPayNow.add(depositTotal).setScale(2, RoundingMode.HALF_UP));
//                            row.put("dueAmountForProductStorePickup",
//                                    prevDue.add(productRentalFinalPrice.subtract(depositTotal)).setScale(2, RoundingMode.HALF_UP));
//                        } else {
//                            row.put("payNowForProductStorePickup",
//                                    prevPayNow.add(productRentalFinalPrice).setScale(2, RoundingMode.HALF_UP));
//                        }
//                    }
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
//        respData.put("totalWeeklyCharge",   totalWeeklyCharge.setScale(2, RoundingMode.HALF_UP));
//        respData.put("totalSecurityDeposit", totalDeposit.setScale(2, RoundingMode.HALF_UP));
//
//        if (hasHomeDelivery) {
//            respData.put("totalDeliveryCharge", totalDeliveryCharge.setScale(2, RoundingMode.HALF_UP));
//            respData.put("totalHomeDeliveryAmount", totalHomeDeliveryAmount.setScale(2, RoundingMode.HALF_UP));
//        }
//        if (hasStorePickup) {
//            respData.put("totalStorePickupAmount", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
//
//            if (consent) {
//                respData.put("totalPayNowForStorePickup", totalStorePickupDeposit.setScale(2, RoundingMode.HALF_UP));
//                respData.put("totalDueAmountForStorePickup",
//                        totalStorePickupAmount.subtract(totalStorePickupDeposit).setScale(2, RoundingMode.HALF_UP));
//            } else {
//                respData.put("totalPayNowForStorePickup", totalStorePickupAmount.setScale(2, RoundingMode.HALF_UP));
//                respData.put("totalDueAmountForStorePickup", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
//            }
//        }
//        respData.put("totalAmount", grandTotal);
//
//        BigDecimal payNowTotal = BigDecimal.ZERO;
//        if (hasHomeDelivery) payNowTotal = payNowTotal.add(totalHomeDeliveryAmount);
//        if (hasStorePickup)   payNowTotal = payNowTotal.add(consent ? totalStorePickupDeposit : totalStorePickupAmount);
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
//        if (consent && (paymentMethodId == null || paymentMethodId.isBlank()
//                || stripeCustomerId == null || stripeCustomerId.isBlank())) {
//            throw new InvalidRequestException(
//                    "Card-on-file consent requires a saved Stripe payment method and customer ID.");
//        }
//
//        if (rentalOrderRepo.existsByStripeSessionId(sessionId)) {
//            throw new InvalidRequestException("Order already exists for this Stripe session.");
//        }
//
//        Objects.requireNonNull(amountPaid, "amountPaid must not be null");
//        if (items == null || items.isEmpty()) throw new InvalidRequestException("Fulfilment list empty");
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
//        orderHeader.setRentalStatus(RentalStatus.PENDING_DISPATCH);
//        orderHeader.setCreatedAt(Instant.now());
//
//        rentalOrderRepo.save(orderHeader);
//
//        BigDecimal totalWeeklyRentalCharge = BigDecimal.ZERO;
//        BigDecimal totalSecurityDepositForOrder = BigDecimal.ZERO;
//        BigDecimal totalDeliveryChargeForOrder = BigDecimal.ZERO;
//        BigDecimal totalPayNowForHomeDelivery = BigDecimal.ZERO;
//        BigDecimal totalFinalPriceForStorePickup = BigDecimal.ZERO;
//        BigDecimal totalDepositForStorePickup = BigDecimal.ZERO;
//
//        Map<Long, Product> productByIdCache = new HashMap<>();
//        List<Map<String, Object>> emailSummaryLines = new ArrayList<>();
//        StoreLocation firstStorePickupLocation = null;
//        Driver firstAssignedDriver = null;
//        Map<Driver, List<RentalOrderItem>> itemsByDriver = new LinkedHashMap<>();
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
//                if (f.getRentalDate() == null || f.getReturnDate() == null || f.getRentalDate().isAfter(f.getReturnDate()))
//                    throw new InvalidDateRangeException("Rental date must be on/before return date");
//                if (f.getQuantity() <= 0) throw new InvalidRequestException("Quantity must be greater than zero");
//
//                long rentalWeeksForThisFulfillment = (long) Math.ceil(
//                        (ChronoUnit.DAYS.between(f.getRentalDate(), f.getReturnDate()) + 1) / 7.0);
//
//                BigDecimal weeklyPerUnitForThisPeriod =
//                        calcWeeklyCharge(rentalWeeksForThisFulfillment,
//                                rateConfig.getBaseWeekAmount(),
//                                rateConfig.getRecursiveAmount()
//                        ).totalForPeriod;
//
//                BigDecimal depositPerUnitForCategory = findDeposit(product.getCategory());
//                BigDecimal deliveryPerUnit = BigDecimal.ZERO;
//
//                Driver chosenDriver = null;
//                double distanceMiles = 0D;
//                Long nearestStoreId = null;
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    validateSlot(slotConfig, f.getDeliveryTimeSlotLabel());
//
//                    DeliveryAddress address = deliveryAddressRepo.findById(f.getDeliveryAddressId())
//                            .orElseThrow(() -> new AddressNotFoundException("Address " + f.getDeliveryAddressId()));
//
//                    deliveryPerUnit = calculateDeliveryChargeForAddress(address);
//
//                    Optional<StoreLocation> nearest = storeLocationRepo.findAll().stream()
//                            .min(Comparator.comparingDouble(s ->
//                                    calculateDistance(s.getLatitude(), s.getLongitude(),
//                                            address.getLatitude(), address.getLongitude())));
//                    if (nearest.isPresent()) {
//                        distanceMiles = calculateDistance(
//                                nearest.get().getLatitude(), nearest.get().getLongitude(),
//                                address.getLatitude(), address.getLongitude());
//                        nearestStoreId = nearest.get().getId();
//                    }
//
//                    LocalTime[] timeWindow = com.rental.util.SlotLabelUtil.parseSlotLabel(f.getDeliveryTimeSlotLabel());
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
//                int quantity = f.getQuantity();
//
//                BigDecimal weeklyTotal  = weeklyPerUnitForThisPeriod.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal depositTotal = depositPerUnitForCategory.multiply(BigDecimal.valueOf(quantity));
//                BigDecimal deliveryTotal= deliveryPerUnit.multiply(BigDecimal.valueOf(quantity));
//
//                BigDecimal productTotalRentalAmount = weeklyTotal.add(depositTotal).add(deliveryTotal);
//
//                BigDecimal productRentalFinalPrice = productTotalRentalAmount.compareTo(product.getPrice().multiply(BigDecimal.valueOf(quantity))) > 0
//                        ? product.getPrice().multiply(BigDecimal.valueOf(quantity))
//                        : productTotalRentalAmount;
//
//                RentalOrderItem orderItem = new RentalOrderItem();
//                orderItem.setRentalOrder(orderHeader);
//                orderItem.setProduct(product);
//                orderItem.setProductCategory(product.getCategory());
//                orderItem.setQuantity(quantity);
//                orderItem.setRentalPrice(productRentalFinalPrice);
//                orderItem.setSecurityDeposit(depositTotal);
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
//                    String dispatch = genBarcodeUnique();
//                    orderItem.setDispatchBarcode(dispatch);
//
//                    if (nearestStoreId != null) {
//                        orderItem.setStoreLocation(storeLocationRepo.getReferenceById(nearestStoreId));
//                    }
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
//                if (product.getAvailableQuantity() < quantity) {
//                    throw new InvalidRequestException("Insufficient stock for product " + product.getId());
//                }
//
//                rentalOrderItemRepo.save(orderItem);
//
//                if (orderItem.getDeliveryOption() == DeliveryOption.HOME_DELIVERY && orderItem.getDriver() != null) {
//                    itemsByDriver.computeIfAbsent(orderItem.getDriver(), d -> new ArrayList<>()).add(orderItem);
//                }
//
//                product.setAvailableQuantity(product.getAvailableQuantity() - quantity);
//                productRepo.save(product);
//
//                totalWeeklyRentalCharge      = totalWeeklyRentalCharge.add(weeklyTotal);
//                totalSecurityDepositForOrder = totalSecurityDepositForOrder.add(depositTotal);
//                totalDeliveryChargeForOrder  = totalDeliveryChargeForOrder.add(deliveryTotal);
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    totalPayNowForHomeDelivery = totalPayNowForHomeDelivery.add(productRentalFinalPrice);
//                } else {
//                    totalFinalPriceForStorePickup = totalFinalPriceForStorePickup.add(productRentalFinalPrice);
//                    totalDepositForStorePickup    = totalDepositForStorePickup.add(depositTotal);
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
//
//                Map<String, Object> line = new LinkedHashMap<>();
//                line.put("productId", product.getId());
//                line.put("productName", product.getName());
//                line.put("productCategory", product.getCategory());
//                line.put("quantity", quantity);
//                line.put("rentalDate", f.getRentalDate().toString());
//                line.put("returnDate", f.getReturnDate().toString());
//                line.put("deliveryOption", f.getDeliveryOption().name());
//                line.put("timeSlotLabel", f.getDeliveryTimeSlotLabel() == null ? "" : f.getDeliveryTimeSlotLabel());
//                line.put("deliveryAddressLine", deliveryAddressLine == null ? "" : deliveryAddressLine);
//                line.put("storeLocationLine",  storeLocationLine  == null ? "" : storeLocationLine);
//
//                line.put("productWeeklyCharge",    weeklyPerUnitForThisPeriod.setScale(2, RoundingMode.HALF_UP));
//                line.put("productSecurityDeposit", depositPerUnitForCategory.setScale(2, RoundingMode.HALF_UP));
//                line.put("productDeliveryCharge",  deliveryPerUnit.setScale(2, RoundingMode.HALF_UP));
//
//                line.put("productTotalWeeklyCharge",   weeklyTotal.setScale(2, RoundingMode.HALF_UP));
//                line.put("productTotalSecurityDeposit",depositTotal.setScale(2, RoundingMode.HALF_UP));
//                line.put("productTotalDeliveryCharge", deliveryTotal.setScale(2, RoundingMode.HALF_UP));
//
//                line.put("productTotalRentalAmount", productTotalRentalAmount.setScale(2, RoundingMode.HALF_UP));
//                line.put("productPrice",             product.getPrice().setScale(2, RoundingMode.HALF_UP));
//                line.put("productTotalAmount",       product.getPrice().multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP));
//
//                line.put("productRentalFinalPrice", productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));
//                line.put("FinalPrice", productRentalFinalPrice.setScale(2, RoundingMode.HALF_UP));
//
//                if (f.getDeliveryOption() == DeliveryOption.HOME_DELIVERY) {
//                    line.put("productDistanceMiles",
//                            BigDecimal.valueOf(distanceMiles).setScale(2, RoundingMode.CEILING));
//                }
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
//            // For PICKUP items, send a Code128 barcode that encodes the pickup path /scan/pickup/{itemId}
//            for (RentalOrderItem rio : rentalOrderItemRepo.findByRentalOrder(orderHeader)) {
//                if (rio.getDeliveryOption() == DeliveryOption.STORE_PICKUP) {
//                    try {
//                        String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
//                        String longUrl  = base + "/scan/pickup/" + rio.getId();
//
//                        String hri = (longUrl.length() <= 72)
//                                ? longUrl
//                                : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));
//
//                        int width = 1400, barHeight = 280, fontSize = 26;
//                        byte[] png = barcodeService.toCode128PngWithText(longUrl, width, barHeight, fontSize, hri, 2);
//
//                        String s3key = "pickup-link-" + rio.getId() + ".png";
//                        String url   = s3Service.uploadBytes(png, "barcodes", "image/png", s3key);
//
//                        emailService.sendStorePickupBarcodeEmailToCustomer(user, rio, url, png);
//                    } catch (Exception ex) {
//                        log.warn("Failed to send pickup barcode email for item {}: {}", rio.getId(), ex.getMessage());
//                    }
//                }
//            }
//
//            if (!itemsByDriver.isEmpty()) {
//                for (Map.Entry<Driver, List<RentalOrderItem>> e : itemsByDriver.entrySet()) {
//                    Driver d = e.getKey();
//                    List<RentalOrderItem> driverItems = e.getValue();
//                    try {
//                        emailService.sendDriverAssignmentEmail(d, orderHeader, driverItems);
//                    } catch (Exception ex) {
//                        log.warn("Failed to send driver assignment email to {} for order {}: {}",
//                                d != null ? d.getEmail() : "unknown", orderHeader.getId(), ex.getMessage());
//                    }
//                }
//            }
//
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
//    @Transactional(readOnly = true)
//    public ResponseEntity<SuccessResponse> getRentalOrderById(Long orderId) {
//        RentalOrder order = rentalOrder(orderId);
//        return ResponseBuilder.build(HttpStatus.OK, "Order fetched successfully", mapEntityToDto(order));
//    }
//
//    @Override
//    @Transactional(readOnly = true)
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
//    // ===================== STRIPE: Collect balance at pickup =====================
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> collectBalanceAtPickup(Long orderId, Long itemId) {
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
//            PaymentIntentCreateParams params =
//                    PaymentIntentCreateParams.builder()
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
//            PaymentIntent pi = PaymentIntent.create(params);
//
//            if (!"succeeded".equals(pi.getStatus())) {
//                // Common alternate statuses: requires_action, requires_payment_method, requires_confirmation
//                return ResponseBuilder.build(
//                        HttpStatus.PAYMENT_REQUIRED,
//                        "Card charge did not succeed.",
//                        Map.of(
//                                "stripeStatus", pi.getStatus(),
//                                "paymentIntentId", pi.getId()
//                        )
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
//        } catch (StripeException ex) {
//            log.error("Stripe charge failed: {}", ex.getMessage(), ex);
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Stripe error while charging the saved card.",
//                    ex.getMessage()
//            );
//        } catch (Exception ex) {
//            log.error("Unexpected error during Stripe charge: {}", ex.getMessage(), ex);
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Unexpected error while charging the saved card.",
//                    ex.getMessage()
//            );
//        }
//    }
//
//    // ===================== Extend Item =====================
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
//    // ===================== Cancel (with Stripe refund) =====================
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
//        // Stripe refund (partial or full) for the order's original PaymentIntent
//        try {
//            if (refund.compareTo(BigDecimal.ZERO) > 0 && order.getStripePaymentIntentId() != null) {
//                Stripe.apiKey = stripeSecretKey;
//                long refundCents = refund.multiply(BigDecimal.valueOf(100))
//                        .setScale(0, RoundingMode.HALF_UP).longValueExact();
//
//                RefundCreateParams params = RefundCreateParams.builder()
//                        .setPaymentIntent(order.getStripePaymentIntentId())
//                        .setAmount(refundCents)
//                        .build();
//                Refund.create(params);
//            }
//        } catch (StripeException ex) {
//            log.error("Stripe refund failed: {}", ex.getMessage(), ex);
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Failed to process refund for cancellation.",
//                    ex.getMessage()
//            );
//        } catch (Exception ex) {
//            log.error("Unexpected error refunding: {}", ex.getMessage(), ex);
//            return ResponseBuilder.build(
//                    HttpStatus.INTERNAL_SERVER_ERROR,
//                    "Unexpected error while refunding for cancellation.",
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
//    private RentalOrderDTO mapEntityToDto(RentalOrder ro) {
//        RentalOrderDTO dto = new RentalOrderDTO();
//        dto.setId(ro.getId());
//        dto.setUserId(ro.getUser() != null ? ro.getUser().getId() : null);
//        dto.setTotalCost(ro.getTotalCost());
//        dto.setDeliveryStatus(ro.getRentalStatus());
//        dto.setAmountPaidAtCheckout(ro.getAmountPaidAtCheckout());
//        dto.setCreatedAt(ro.getCreatedAt());
//
//        List<RentalOrderItem> items = rentalOrderItemRepo.findByRentalOrder(ro);
//
//        dto.setOrderItems(
//                items.stream()
//                        .map(i -> {
//                            String category = i.getProductCategory();
//                            if (category == null && i.getProduct() != null) {
//                                Object pc = i.getProduct().getCategory();
//                                if (pc != null) {
//                                    if (pc instanceof String s) category = s;
//                                    else {
//                                        try { category = (String) pc.getClass().getMethod("getName").invoke(pc); }
//                                        catch (Exception ignore) {}
//                                    }
//                                }
//                            }
//
//                            DeliveryAddressDTO daDto = null;
//                            if (i.getDeliveryAddress() != null) {
//                                daDto = new DeliveryAddressDTO(
//                                        i.getDeliveryAddress().getStreet(),
//                                        i.getDeliveryAddress().getCity(),
//                                        i.getDeliveryAddress().getState(),
//                                        i.getDeliveryAddress().getZipCode()
//                                );
//                            }
//
//                            StoreLocationDTO slDto = null;
//                            if (i.getStoreLocation() != null) {
//                                slDto = new StoreLocationDTO(i.getStoreLocation().getName(),
//                                        i.getStoreLocation().getAddress()
//                                );
//                            }
//
//                            return new RentalOrderDTO.OrderItemDTO(
//                                    i.getId(),
//                                    i.getProduct() != null ? i.getProduct().getId() : null,
//                                    i.getProduct() != null ? i.getProduct().getName() : null,
//                                    category,
//                                    daDto,
//                                    slDto,
//                                    i.getQuantity(),
//                                    i.getRentalPrice(),
//                                    i.getSecurityDeposit(),
//                                    i.getRentalDate(),
//                                    i.getReturnDate(),
//                                    i.getActualReturnDate(),
//                                    i.getLateFee(),
//                                    i.getDeliveryOption() != null ? i.getDeliveryOption().name() : null,
//                                    i.getItemStatus() != null ? i.getItemStatus().name() : null,
//                                    i.getDeliveryTimeSlotLabel(),
//                                    i.getDispatchBarcode(),
//                                    i.getDispatchScannedAt(),
//                                    i.getPickupBarcode(),
//                                    i.getPickupScannedAt(),
//                                    i.getPickupBarcodeExpiresAt(),
//                                    i.getReturnBarcode(),
//                                    i.getReturnScannedAt(),
//                                    i.getReturnBarcodeExpiresAt(),
//                                    i.getDeliveryProofPhotoUrl(),
//                                    i.getDeliveryProofSignatureUrl(),
//                                    i.getDeliveredAt(),
//                                    i.getPickedUpByName(),
//                                    i.getPickedUpByEmail(),
//                                    i.getReminder3dSentAt(),
//                                    i.getReminder1dSentAt(),
//                                    i.getReturnPickupSlotLabel(),
//                                    i.getReturnPickupAssignedAt()
//                            );
//                        })
//                        .toList()
//        );
//
//        return dto;
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getItemByBarcode(String code) {
//        return findByAnyBarcode(code)
//                .map(it -> ResponseBuilder.build(HttpStatus.OK, "Item found", renderItemPayload(it)))
//                .orElseGet(() -> ResponseBuilder.build(HttpStatus.NOT_FOUND, "No item for this barcode", null));
//    }
//
//    // ===================== SCAN: DISPATCH =====================
//
////    @Override
////    @Transactional
////    public ResponseEntity<SuccessResponse> scanDispatchByCode(String code) {
////        if (code == null || code.isBlank())
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
////
////        // New path-based scan: /scan/dispatch/{itemId}
////        Optional<Long> idOpt = parseItemIdFromScanUrl(code, "dispatch");
////        if (idOpt.isPresent()) {
////            Long itemId = idOpt.get();
////            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
////                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));
////            if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
////                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
////            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
////                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));
////
////            it.setDispatchScannedAt(Instant.now());
////            updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);
////
////            // Ensure return barcode exists; set expiry
////            if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
////                String ret = genBarcodeUnique();
////                it.setReturnBarcode(ret);
////                it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
////                rentalOrderItemRepo.save(it);
////            }
////
////            // Email a Code128 barcode that encodes /scan/return/{itemId}
////            try {
////                String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
////                String longUrl = base + "/scan/return/" + it.getId();
////                String hri = (longUrl.length() <= 72)
////                        ? longUrl
////                        : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length()-36));
////                byte[] png = barcodeService.toCode128PngWithText(longUrl, 1200, 260, 26, hri, 2);
////
////                String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
////                emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
////
////            } catch (Exception ex) {
////                log.warn("Out-for-delivery email (with return link) failed for item {}: {}", it.getId(), ex.getMessage());
////            }
////
////            return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
////        }
////
////        // Legacy: raw dispatch code
////        var opt = rentalOrderItemRepo.findByDispatchBarcode(code.trim());
////        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
////        RentalOrderItem it = opt.get();
////
////        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
////        if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));
////
////        it.setDispatchScannedAt(Instant.now());
////        updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);
////
////        if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
////            String ret = genBarcodeUnique();
////            it.setReturnBarcode(ret);
////            it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
////            rentalOrderItemRepo.save(it);
////        }
////
////        try {
////            String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
////            String longUrl = base + "/scan/return/" + it.getId();
////            String hri = (longUrl.length() <= 72)
////                    ? longUrl
////                    : longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length()-36);
////            byte[] png = barcodeService.toCode128PngWithText(longUrl, 1200, 260, 26, hri, 2);
////
////            String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
////            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
////
////        } catch (Exception ex) {
////            log.warn("Out-for-delivery email (with return link) failed for item {}: {}", it.getId(), ex.getMessage());
////        }
////
////        return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
////    }
//
//    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> scanDispatchByCode(String code) {
//        if (code == null || code.isBlank())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//
//        // New path-based scan: /scan/dispatch/{itemId}
//        Optional<Long> idOpt = parseItemIdFromScanUrl(code, "dispatch");
//        if (idOpt.isPresent()) {
//            Long itemId = idOpt.get();
//            RentalOrderItem it = rentalOrderItemRepo.findById(itemId)
//                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));
//            if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "This barcode is not for home delivery", renderItemPayload(it));
//            if (it.getItemStatus() != RentalStatus.PENDING_DISPATCH)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not in PENDING_DISPATCH", renderItemPayload(it));
//
//            it.setDispatchScannedAt(Instant.now());
//            updateItemStatus(it, RentalStatus.OUT_FOR_DELIVERY);
//
//            // Ensure return barcode exists; set expiry
//            if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
//                String ret = genBarcodeUnique();
//                it.setReturnBarcode(ret);
//                it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
//                rentalOrderItemRepo.save(it);
//            }
//
//            // Email a Code128 barcode that opens the UI page /scan/return/{itemId}
//            try {
//                String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
//                String longUrl = base + "/scan/return/" + it.getId();
//                String hri = (longUrl.length() <= 72)
//                        ? longUrl
//                        : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length()-36));
//                byte[] png = barcodeService.toCode128PngWithText(longUrl, 1200, 260, 26, hri, 2);
//
//                String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
//                emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
//
//            } catch (Exception ex) {
//                log.warn("Out-for-delivery email (with return link) failed for item {}: {}", it.getId(), ex.getMessage());
//            }
//
//            return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
//        }
//
//        // Legacy: raw dispatch code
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
//        if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
//            String ret = genBarcodeUnique();
//            it.setReturnBarcode(ret);
//            it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
//            rentalOrderItemRepo.save(it);
//        }
//
//        try {
//            String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
//            String longUrl = base + "/scan/return/" + it.getId();
//            String hri = (longUrl.length() <= 72)
//                    ? longUrl
//                    : longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length()-36);
//            byte[] png = barcodeService.toCode128PngWithText(longUrl, 1200, 260, 26, hri, 2);
//
//            String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
//            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
//
//        } catch (Exception ex) {
//            log.warn("Out-for-delivery email (with return link) failed for item {}: {}", it.getId(), ex.getMessage());
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Scanned at store → OUT_FOR_DELIVERY (return barcode issued)", renderItemPayload(it));
//    }
//
//    
//    // ===================== SCAN: PROOF =====================
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> uploadProofByCode(String code, MultipartFile photo, MultipartFile signature) {
//        if (code == null || code.isBlank())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//
//        Optional<RentalOrderItem> optItem = Optional.empty();
//
//        // New path-based scan: /scan/proof/{itemId}
//        var idOpt = parseItemIdFromScanUrl(code.trim(), "proof");
//        if (idOpt.isPresent()) {
//            optItem = rentalOrderItemRepo.findById(idOpt.get());
//        }
//        if (optItem.isEmpty()) optItem = findByAnyBarcode(code);
//        if (optItem.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//
//        RentalOrderItem it = optItem.get();
//
//        if (it.getDeliveryOption() != DeliveryOption.HOME_DELIVERY)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Not a home-delivery item", renderItemPayload(it));
//        if (it.getItemStatus() != RentalStatus.OUT_FOR_DELIVERY)
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be OUT_FOR_DELIVERY for proof", renderItemPayload(it));
//        if (photo == null || photo.isEmpty())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Proof photo required", null);
//
//        try {
//            byte[] photoBytes = photo.getBytes();
//            String photoKey = "delivery-proof-" + it.getId() + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID() + extOf(photo.getOriginalFilename());
//            String photoUrl = s3Service.uploadBytes(
//                    photoBytes,
//                    "delivery-proofs",
//                    photo.getContentType() != null ? photo.getContentType() : "image/jpeg",
//                    photoKey
//            );
//
//            String sigUrl = null;
//            byte[] sigBytes = null;
//            if (signature != null && !signature.isEmpty()) {
//                sigBytes = signature.getBytes();
//                String sigKey = "delivery-proof-sign-" + it.getId() + "-" + System.currentTimeMillis() + "-" + UUID.randomUUID() + extOf(signature.getOriginalFilename());
//                sigUrl = s3Service.uploadBytes(
//                        sigBytes,
//                        "delivery-proofs",
//                        signature.getContentType() != null ? signature.getContentType() : "image/jpeg",
//                        sigKey
//                );
//            }
//
//            it.setDeliveryProofPhotoUrl(photoUrl);
//            it.setDeliveryProofSignatureUrl(sigUrl);
//            it.setDeliveredAt(Instant.now());
//            updateItemStatus(it, RentalStatus.DELIVERED);
//            updateItemStatus(it, RentalStatus.IN_RENTAL);
//
//            try {
//                List<String> urls = new ArrayList<>();
//                urls.add(photoUrl);
//                if (sigUrl != null) urls.add(sigUrl);
//
//                List<byte[]> inlines = new ArrayList<>();
//                inlines.add(photoBytes);
//                if (sigBytes != null) inlines.add(sigBytes);
//
//                emailService.sendDeliveryProofEmail(
//                        it.getRentalOrder().getUser(),
//                        it,
//                        urls,
//                        inlines
//                );
//            } catch (Exception ex) {
//                log.warn("Failed to send delivery proof email for item {}: {}", it.getId(), ex.getMessage());
//            }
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
//    // ===================== SCAN: RETURN =====================
//
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> scanReturnByCode(String code) {
//        if (code == null || code.isBlank())
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//
//        String c = code.trim();
//
//        // New path-based scan: /scan/return/{itemId}
//        var idOpt = parseItemIdFromScanUrl(c, "return");
//        if (idOpt.isPresent()) {
//            RentalOrderItem it = rentalOrderItemRepo.findById(idOpt.get())
//                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));
//
//            if (it.getItemStatus() != RentalStatus.IN_RENTAL && it.getItemStatus() != RentalStatus.DELIVERED)
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item must be IN_RENTAL/DELIVERED", renderItemPayload(it));
//
//            Instant now = Instant.now();
//            it.setReturnScannedAt(now);
//            it.setActualReturnDate(LocalDate.now(TZ));
//            it.setLateFee(calculateLateFeeForItem(it));
//            updateItemStatus(it, RentalStatus.RETURNED);
//            updateItemStatus(it, RentalStatus.CLOSED);
//
//            Product p = it.getProduct();
//            p.setAvailableQuantity(p.getAvailableQuantity() + it.getQuantity());
//            productRepo.save(p);
//
//            it.setReturnBarcodeExpiresAt(now);
//            it.setPickupBarcodeExpiresAt(now);
//            rentalOrderItemRepo.save(it);
//
//            return ResponseBuilder.build(HttpStatus.OK, "Returned → CLOSED", renderItemPayload(it));
//        }
//
//        // Legacy raw code path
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
//    // ===================== STORE-PICKUP =====================
//
////    @Override
////    @Transactional
////    public ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request) {
////        if (request == null || request.getCode() == null || request.getCode().isBlank()) {
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
////        }
////        String raw = request.getCode().trim();
////
////        // New path-based scan: /scan/pickup/{itemId}
////        var idOpt = parseItemIdFromScanUrl(raw, "pickup");
////        if (idOpt.isPresent()) {
////            RentalOrderItem it = rentalOrderItemRepo.findById(idOpt.get())
////                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));
////
////            if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP &&
////                it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
////                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
////            }
////
////            User customer = it.getRentalOrder().getUser();
////            if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
////                boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
////                        && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
////                        && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
////                if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
////                it.setPickedUpByName((request.getAltFirstName()==null?"":request.getAltFirstName())+" "+(request.getAltLastName()==null?"":request.getAltLastName()));
////                it.setPickedUpByEmail(request.getAltEmail());
////            } else {
////                it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
////                it.setPickedUpByEmail(customer.getEmail());
////            }
////
////            it.setPickupScannedAt(Instant.now());
////            updateItemStatus(it, RentalStatus.PICKED_UP);
////            updateItemStatus(it, RentalStatus.IN_RENTAL);
////
////            if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
////                String ret = (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank())
////                        ? it.getPickupBarcode()
////                        : genBarcodeUnique();
////                it.setReturnBarcode(ret);
////                it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
////                rentalOrderItemRepo.save(it);
////            }
////
////            // Email return link barcode with path /scan/return/{itemId}
////            try {
////                String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
////                String longUrl  = base + "/scan/return/" + it.getId();
////
////                String hri = (longUrl.length() <= 72)
////                        ? longUrl
////                        : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));
////
////                int width = 1400, barHeight = 280, fontSize = 26;
////                byte[] png = barcodeService.toCode128PngWithText(longUrl, width, barHeight, fontSize, hri, 2);
////
////                String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
////                emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
////            } catch (Exception ex) {
////                log.warn("Failed to send URL-backed RETURN barcode after pickup for item {}: {}", it.getId(), ex.getMessage());
////            }
////
////            return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL (return link barcode emailed)", renderItemPayload(it));
////        }
////
////        // Legacy: raw pickup code
////        var opt = rentalOrderItemRepo.findByPickupBarcode(raw);
////        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
////
////        RentalOrderItem it = opt.get();
////
////        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP &&
////            it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
////            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
////        }
////
////        User customer = it.getRentalOrder().getUser();
////        if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
////            boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
////                    && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
////                    && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
////            if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
////            it.setPickedUpByName((request.getAltFirstName()==null?"":request.getAltFirstName())+" "+(request.getAltLastName()==null?"":request.getAltLastName()));
////            it.setPickedUpByEmail(request.getAltEmail());
////        } else {
////            it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
////            it.setPickedUpByEmail(customer.getEmail());
////        }
////
////        it.setPickupScannedAt(Instant.now());
////        updateItemStatus(it, RentalStatus.PICKED_UP);
////        updateItemStatus(it, RentalStatus.IN_RENTAL);
////
////        if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
////            String ret = (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank())
////                    ? it.getPickupBarcode()
////                    : genBarcodeUnique();
////            it.setReturnBarcode(ret);
////            it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
////            rentalOrderItemRepo.save(it);
////        }
////
////        try {
////            String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
////            String longUrl  = base + "/scan/return/" + it.getId();
////
////            String hri = (longUrl.length() <= 72)
////                    ? longUrl
////                    : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));
////
////            int width = 1400, barHeight = 280, fontSize = 26;
////            byte[] png = barcodeService.toCode128PngWithText(longUrl, width, barHeight, fontSize, hri, 2);
////
////            String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
////            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
////        } catch (Exception ex) {
////            log.warn("Failed to send URL-backed RETURN barcode after pickup for item {}: {}", it.getId(), ex.getMessage());
////        }
////
////        return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL (return link barcode emailed)", renderItemPayload(it));
////    }
//    
//    @Override
//    @Transactional
//    public ResponseEntity<SuccessResponse> scanStorePickupByCode(BarcodeScanRequest request) {
//        if (request == null || request.getCode() == null || request.getCode().isBlank()) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Barcode is required", null);
//        }
//        String raw = request.getCode().trim();
//
//        // New path-based scan: /scan/pickup/{itemId}
//        var idOpt = parseItemIdFromScanUrl(raw, "pickup");
//        if (idOpt.isPresent()) {
//            RentalOrderItem it = rentalOrderItemRepo.findById(idOpt.get())
//                    .orElseThrow(() -> new RentalOrderItemNotFoundException("Item not found"));
//
//            if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP &&
//                it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
//            }
//
//            User customer = it.getRentalOrder().getUser();
//            if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
//                boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
//                        && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
//                        && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
//                if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
//                it.setPickedUpByName((request.getAltFirstName()==null?"":request.getAltFirstName())+" "+(request.getAltLastName()==null?"":request.getAltLastName()));
//                it.setPickedUpByEmail(request.getAltEmail());
//            } else {
//                it.setPickedUpByName(customer.getFirstName() + " " + customer.getLastName());
//                it.setPickedUpByEmail(customer.getEmail());
//            }
//
//            it.setPickupScannedAt(Instant.now());
//            updateItemStatus(it, RentalStatus.PICKED_UP);
//            updateItemStatus(it, RentalStatus.IN_RENTAL);
//
//            if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
//                String ret = (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank())
//                        ? it.getPickupBarcode()
//                        : genBarcodeUnique();
//                it.setReturnBarcode(ret);
//                it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
//                rentalOrderItemRepo.save(it);
//            }
//
//            // Email return barcode that opens the UI page /scan/return/{itemId}
//            try {
//                String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
//                String longUrl  = base + "/scan/return/" + it.getId();
//
//                String hri = (longUrl.length() <= 72)
//                        ? longUrl
//                        : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));
//
//                int width = 1400, barHeight = 280, fontSize = 26;
//                byte[] png = barcodeService.toCode128PngWithText(longUrl, width, barHeight, fontSize, hri, 2);
//
//                String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
//                emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
//            } catch (Exception ex) {
//                log.warn("Failed to send URL-backed RETURN barcode after pickup for item {}: {}", it.getId(), ex.getMessage());
//            }
//
//            return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL (return link barcode emailed)", renderItemPayload(it));
//        }
//
//        // Legacy: raw pickup code
//        var opt = rentalOrderItemRepo.findByPickupBarcode(raw);
//        if (opt.isEmpty()) return ResponseBuilder.build(HttpStatus.NOT_FOUND, "Invalid barcode", null);
//
//        RentalOrderItem it = opt.get();
//
//        if (it.getItemStatus() != RentalStatus.PENDING_STORE_PICKUP &&
//            it.getItemStatus() != RentalStatus.READY_FOR_PICKUP) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Item not ready for store pickup", renderItemPayload(it));
//        }
//
//        User customer = it.getRentalOrder().getUser();
//        if (request.getAltEmail() != null || request.getAltFirstName() != null || request.getAltLastName() != null) {
//            boolean ok = (request.getAltEmail() == null || request.getAltEmail().equalsIgnoreCase(customer.getEmail()))
//                    && (request.getAltFirstName() == null || request.getAltFirstName().equalsIgnoreCase(customer.getFirstName()))
//                    && (request.getAltLastName() == null || request.getAltLastName().equalsIgnoreCase(customer.getLastName()));
//            if (!ok) return ResponseBuilder.build(HttpStatus.UNAUTHORIZED, "Customer details did not match", null);
//            it.setPickedUpByName((request.getAltFirstName()==null?"":request.getAltFirstName())+" "+(request.getAltLastName()==null?"":request.getAltLastName()));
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
//        if (it.getReturnBarcode() == null || it.getReturnBarcode().isBlank()) {
//            String ret = (it.getPickupBarcode() != null && !it.getPickupBarcode().isBlank())
//                    ? it.getPickupBarcode()
//                    : genBarcodeUnique();
//            it.setReturnBarcode(ret);
//            it.setReturnBarcodeExpiresAt(endOf(it.getReturnDate()));
//            rentalOrderItemRepo.save(it);
//        }
//
//        try {
//            String base = (publicBaseUrl != null && !publicBaseUrl.isBlank()) ? publicBaseUrl : "http://localhost:8080";
//            String longUrl  = base + "/scan/return/" + it.getId();
//
//            String hri = (longUrl.length() <= 72)
//                    ? longUrl
//                    : (longUrl.substring(0, 36) + "…" + longUrl.substring(longUrl.length() - 36));
//
//            int width = 1400, barHeight = 280, fontSize = 26;
//            byte[] png = barcodeService.toCode128PngWithText(longUrl, width, barHeight, fontSize, hri, 2);
//
//            String s3url = s3Service.uploadBytes(png, "barcodes", "image/png", "return-link-" + it.getId() + ".png");
//            emailService.sendOutForDeliveryEmailWithReturnBarcode(it.getRentalOrder().getUser(), it, s3url, png);
//        } catch (Exception ex) {
//            log.warn("Failed to send URL-backed RETURN barcode after pickup for item {}: {}", it.getId(), ex.getMessage());
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Pickup scanned → IN_RENTAL (return link barcode emailed)", renderItemPayload(it));
//    }
//
//}
