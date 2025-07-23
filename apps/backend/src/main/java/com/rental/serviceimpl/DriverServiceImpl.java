//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//
//
//import com.rental.entity.*;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.DriverService;
//import jakarta.persistence.criteria.*;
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
//
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.time.format.DateTimeFormatter;
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//public class DriverServiceImpl implements DriverService {
//
//    private static final Logger log = LoggerFactory.getLogger(DriverServiceImpl.class);
//    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a");
//
//    @Autowired private DriverRepository driverRepo;
//    @Autowired private DriverAvailabilityRepository availabilityRepo;
//    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    /* ===================== DELIVERY SLOT LABEL APIs ===================== */
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        int interval = cfg.getSlotInterval();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//
//        // slotLabel -> earliest date
//        Map<String, LocalDate> earliest = new TreeMap<>();
//
//        List<Driver> allDrivers = driverRepo.findAllBasicDrivers();
//        // Lazy init their bags only when we actually check:
//        for (Driver d : allDrivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            LocalTime current = serviceStart;
//            while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                final LocalTime slotFrom = current;
//                final LocalTime slotTo   = current.plusMinutes(interval);
//
//                String slotLabel = formatTime(slotFrom) + " - " + formatTime(slotTo);
//
//                boolean available = allDrivers.stream()
//                        .anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, slotFrom, slotTo));
//
//                if (available) {
////                    earliest.merge(slotLabel, loopDate, LocalDate::min);
//                	
//                	// Option 1 – inline lambda
//                	earliest.merge(slotLabel, loopDate,
//                	        (oldDate, newDate) -> oldDate.isBefore(newDate) ? oldDate : newDate);
//
//                	// Option 2 – compute(...) variant
//                	earliest.compute(slotLabel,
//                	        (k, oldDate) -> (oldDate == null || loopDate.isBefore(oldDate)) ? loopDate : oldDate);
//
//                }
//                current = slotTo;
//            }
//        }
//
//        Map<String, List<String>> finalResult = new LinkedHashMap<>();
//        earliest.entrySet().stream()
//                .sorted(Map.Entry.comparingByValue())
//                .forEach(e -> finalResult
//                        .computeIfAbsent(e.getValue().toString(), k -> new ArrayList<>())
//                        .add(e.getKey()));
//
//        if (finalResult.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No available slots found in the selected range.", Collections.emptyMap());
//        }
//
//        return ResponseBuilder.build(HttpStatus.OK, "Unique available delivery slot labels fetched successfully", finalResult);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        int interval = cfg.getSlotInterval();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//
//        Set<String> unique = new TreeSet<>();
//        List<Driver> allDrivers = driverRepo.findAllBasicDrivers();
//
//        for (Driver d : allDrivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            LocalTime current = serviceStart;
//            while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                final LocalTime slotFrom = current;
//                final LocalTime slotTo   = current.plusMinutes(interval);
//
//                if (allDrivers.stream().anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, slotFrom, slotTo))) {
//                    unique.add(formatTime(slotFrom) + " - " + formatTime(slotTo));
//                }
//                current = slotTo;
//            }
//        }
//
//        List<SimpleSlotLabelDTO> list = unique.stream()
//                .map(SimpleSlotLabelDTO::new)
//                .collect(Collectors.toList());
//
//        if (list.isEmpty()) {
//            return ResponseBuilder.build(HttpStatus.OK, "No unique available slots found in the selected range.", Collections.emptyList());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Unique available delivery time slots retrieved successfully", list);
//    }
//
//    /* ===================== CRUD & SEARCH ===================== */
//
//    @Override
//    public ResponseEntity<SuccessResponse> addDriver(@Valid DriverDTO dto) {
//        DeliverySlotConfig globalCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found. Configure service times first."));
//
//        LocalTime globalStart = globalCfg.getDeliveryServicesStartTime();
//        LocalTime globalEnd   = globalCfg.getDeliveryServicesEndTime();
//
//        List<Driver> dups = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());
//
//        for (Driver d : dups) {
//            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this phone number already exists.", null);
//            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this email already exists.", null);
//            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this license number already exists.", null);
//            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this vehicle ID already exists.", null);
//        }
//
//        if (hasDateOverlaps(dto.getAvailability().stream()
//                .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Availability dates overlap internally.", null);
//        }
//
//        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of())
//                .stream()
//                .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Unavailability dates overlap internally.", null);
//        }
//
//        for (AvailabilityDTO a : dto.getAvailability()) {
//            if (a.getStartTime() == null || a.getEndTime() == null) {
//                a.setStartTime(globalStart);
//                a.setEndTime(globalEnd);
//            } else {
//                if (a.getStartTime().isBefore(globalStart) || a.getEndTime().isAfter(globalEnd)) {
//                    return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                            "Availability times [" + a.getStartTime() + "-" + a.getEndTime() +
//                                    "] must be within global service hours [" + globalStart + "-" + globalEnd + "].", null);
//                }
//            }
//        }
//
//        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Availability times overlap.", null);
//        }
//        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Unavailability times overlap.", null);
//        }
//
//        Driver saved = driverRepo.save(mapDtoToEntity(dto, globalStart, globalEnd));
//        return ResponseBuilder.build(HttpStatus.CREATED, "Driver added successfully", saved);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Driver not found"));
//
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        LocalTime globalStart = cfg.getDeliveryServicesStartTime();
//        LocalTime globalEnd   = cfg.getDeliveryServicesEndTime();
//
//        List<Driver> dups = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());
//
//        for (Driver d : dups) {
//            if (d.getId().equals(id)) continue;
//            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Phone number already in use.", null);
//            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Email already in use.", null);
//            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "License number already in use.", null);
//            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Vehicle ID already in use.", null);
//        }
//
//        if (hasDateOverlaps(dto.getAvailability().stream()
//                .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated availability dates overlap.", null);
//        }
//        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of())
//                .stream()
//                .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated unavailability dates overlap.", null);
//        }
//
//        for (AvailabilityDTO a : dto.getAvailability()) {
//            if (a.getStartTime() == null || a.getEndTime() == null) {
//                a.setStartTime(globalStart);
//                a.setEndTime(globalEnd);
//            } else {
//                if (a.getStartTime().isBefore(globalStart) || a.getEndTime().isAfter(globalEnd)) {
//                    return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                            "Availability times [" + a.getStartTime() + "-" + a.getEndTime() +
//                                    "] must be within global service hours [" + globalStart + "-" + globalEnd + "].", null);
//                }
//            }
//        }
//        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated availability times overlap.", null);
//        }
//        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated unavailability times overlap.", null);
//        }
//
//        mapDtoOntoEntity(dto, driver, globalStart, globalEnd);
//        Driver updated = driverRepo.save(driver);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver updated successfully", updated);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> deleteDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//        driverRepo.delete(driver);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver deleted successfully", null);
//    }
//
//    @Override
//    public ResponseEntity<?> getDriverById(Long id) {
//        return driverRepo.findById(id)
//                .<ResponseEntity<?>>map(d -> ResponseBuilder.build(HttpStatus.OK, "Driver fetched successfully", d))
//                .orElseGet(() -> new ResponseEntity<>(
//                        new ErrorResponse(HttpStatus.NOT_FOUND.value(), HttpStatus.NOT_FOUND.getReasonPhrase(),
//                                "Driver not found with id: " + id),
//                        HttpStatus.NOT_FOUND));
//    }
//
//    @Override
//    public ResponseEntity<?> getAllDrivers() {
//        // Use shallow fetch to avoid MultipleBagFetchException
//        List<Driver> drivers = driverRepo.findAllShallow();
//        if (drivers.isEmpty()) {
//            ErrorResponse error = new ErrorResponse(
//                    HttpStatus.NO_CONTENT.value(),
//                    HttpStatus.NO_CONTENT.getReasonPhrase(),
//                    "No drivers available"
//            );
//            return new ResponseEntity<>(error, HttpStatus.NO_CONTENT);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers fetched successfully", drivers);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverByName(String name) {
//        List<Driver> list = driverRepo.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
//        if (list == null || list.isEmpty()) {
//            throw new DriverNotAvailableException("Driver not found with name: " + name);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers retrieved by name", list);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to) {
//        LocalDate start = LocalDate.parse(from);
//        LocalDate end   = LocalDate.parse(to);
//
//        Specification<Driver> spec = (root, q, cb) -> {
//            Join<Driver, DriverAvailability> j = root.join("driverAvailabilities");
//            return cb.and(
//                    cb.lessThanOrEqualTo(j.get("availableFrom"), end),
//                    cb.greaterThanOrEqualTo(j.get("availableTo"), start)
//            );
//        };
//
//        List<Driver> list = driverRepo.findAll(spec);
//        if (list.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available between " + from + " and " + to);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers available in range", list);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date) {
//        LocalDate target = LocalDate.parse(date);
//        Specification<Driver> spec = (root, q, cb) -> {
//            Join<Driver, DriverUnavailability> j = root.join("driverUnavailabilities");
//            return cb.and(
//                    cb.lessThanOrEqualTo(j.get("unavailableFrom"), target),
//                    cb.greaterThanOrEqualTo(j.get("unavailableTo"), target)
//            );
//        };
//        List<Driver> list = driverRepo.findAll(spec);
//        if (list.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available on " + target);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers unavailable on date", list);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDrivers(
//            int page, int size, String sortBy, String direction,
//            String name, String city, String state, String licenseType,
//            Boolean active, String availableOn, String unavailableOn,
//            String joiningDate, String licenseExpiryDate, Long vehicleId) {
//
//        Pageable pageable = PageRequest.of(page, size,
//                "desc".equalsIgnoreCase(direction) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending());
//
//        Specification<Driver> spec = buildSearchSpec(name, city, state, licenseType,
//                active, vehicleId, availableOn, unavailableOn, joiningDate, licenseExpiryDate);
//
//        Page<Driver> pg = driverRepo.findAll(spec, pageable);
//
//        Map<String, Object> data = new HashMap<>();
//        data.put("drivers", pg.getContent());
//        data.put("currentPage", pg.getNumber());
//        data.put("totalItems", pg.getTotalElements());
//        data.put("totalPages", pg.getTotalPages());
//
//        if (pg.isEmpty()) {
//            throw new PaginationException("Drivers Not retrieved with pagination");
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers retrieved with pagination", data);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
//        List<DriverAvailability> all = availabilityRepo.findAll();
//        if (all == null || all.isEmpty()) {
//            throw new InvalidException("No driver availability records found.");
//        }
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : all) {
//            if (av.getAvailableFrom() == null || av.getAvailableTo() == null) {
//                throw new InvalidException("Invalid availability date range for a driver.");
//            }
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
//                set.add(d);
//            }
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Unique available dates retrieved", new ArrayList<>(set));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> addUnavailability(Long id, UnavailabilityDTO dto) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//
//        for (DriverUnavailability ex : driver.getDriverUnavailabilities()) {
//            if (!ex.getUnavailableTo().isBefore(dto.getUnavailableFrom())
//                    && !ex.getUnavailableFrom().isAfter(dto.getUnavailableTo())) {
//                if (doTimeRangesOverlap(ex.getUnavailableFromTime(), ex.getUnavailableToTime(),
//                        dto.getUnavailableFromTime(), dto.getUnavailableToTime())) {
//                    return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                            "Overlap with existing unavailability in date and time.", null);
//                }
//            }
//        }
//
//        DriverUnavailability un = new DriverUnavailability();
//        un.setUnavailableFrom(dto.getUnavailableFrom());
//        un.setUnavailableTo(dto.getUnavailableTo());
//        un.setUnavailableFromTime(dto.getUnavailableFromTime());
//        un.setUnavailableToTime(dto.getUnavailableToTime());
//        un.setDriver(driver);
//
//        driver.getDriverUnavailabilities().add(un);
//        return ResponseBuilder.build(HttpStatus.OK, "Unavailability added", driverRepo.save(driver));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//        return ResponseBuilder.build(HttpStatus.OK, "Driver available dates retrieved", collectDates(driver, false));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//        return ResponseBuilder.build(HttpStatus.OK, "Driver actual available dates retrieved", collectDates(driver, true));
//    }
//
//    /* ===================== PRIVATE HELPERS ===================== */
//
//    private boolean hasDateOverlaps(List<Map.Entry<LocalDate, LocalDate>> ranges) {
//        for (int i = 0; i < ranges.size(); i++) {
//            for (int j = i + 1; j < ranges.size(); j++) {
//                if (!ranges.get(i).getValue().isBefore(ranges.get(j).getKey())
//                        && !ranges.get(i).getKey().isAfter(ranges.get(j).getValue())) {
//                    return true;
//                }
//            }
//        }
//        return false;
//    }
//
//    private boolean hasAvailabilityTimeOverlaps(List<AvailabilityDTO> avs) {
//        Map<AbstractMap.SimpleEntry<LocalDate, LocalDate>, List<AvailabilityDTO>> grouped =
//                avs.stream().collect(Collectors.groupingBy(
//                        a -> new AbstractMap.SimpleEntry<>(a.getAvailableFrom(), a.getAvailableTo())
//                ));
//        for (List<AvailabilityDTO> list : grouped.values()) {
//            for (int i = 0; i < list.size(); i++) {
//                for (int j = i + 1; j < list.size(); j++) {
//                    if (doTimeRangesOverlap(list.get(i).getStartTime(), list.get(i).getEndTime(),
//                            list.get(j).getStartTime(), list.get(j).getEndTime())) {
//                        return true;
//                    }
//                }
//            }
//        }
//        return false;
//    }
//
//    private boolean hasUnavailabilityTimeOverlaps(List<UnavailabilityDTO> unavs) {
//        Map<AbstractMap.SimpleEntry<LocalDate, LocalDate>, List<UnavailabilityDTO>> grouped =
//                unavs.stream().collect(Collectors.groupingBy(
//                        u -> new AbstractMap.SimpleEntry<>(u.getUnavailableFrom(), u.getUnavailableTo())
//                ));
//        for (List<UnavailabilityDTO> list : grouped.values()) {
//            for (int i = 0; i < list.size(); i++) {
//                for (int j = i + 1; j < list.size(); j++) {
//                    UnavailabilityDTO u1 = list.get(i);
//                    UnavailabilityDTO u2 = list.get(j);
//                    if (u1.getUnavailableFromTime() != null && u1.getUnavailableToTime() != null &&
//                        u2.getUnavailableFromTime() != null && u2.getUnavailableToTime() != null) {
//                        if (doTimeRangesOverlap(u1.getUnavailableFromTime(), u1.getUnavailableToTime(),
//                                u2.getUnavailableFromTime(), u2.getUnavailableToTime())) {
//                            return true;
//                        }
//                    } else if (u1.getUnavailableFromTime() == null && u2.getUnavailableFromTime() == null) {
//                        return true; // full-day vs full-day overlap
//                    } else if ((u1.getUnavailableFromTime() == null && (u2.getUnavailableFromTime() != null || u2.getUnavailableToTime() != null)) ||
//                               (u2.getUnavailableFromTime() == null && (u1.getUnavailableFromTime() != null || u1.getUnavailableToTime() != null))) {
//                        return true;
//                    }
//                }
//            }
//        }
//        return false;
//    }
//
//    private boolean doTimeRangesOverlap(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
//        if (s1 == null || e1 == null || s2 == null || e2 == null) {
//            return true;
//        }
//        return !e1.isBefore(s2) && !e2.isBefore(s1);
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasAvail = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) &&
//                        !date.isAfter(av.getAvailableTo()) &&
//                        !from.isBefore(av.getStartTime()) &&
//                        !to.isAfter(av.getEndTime()));
//
//        if (!hasAvail) return false;
//
//        boolean overlapUnavail = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) &&
//                        !date.isAfter(un.getUnavailableTo()) &&
//                        doTimeRangesOverlap(from, to, un.getUnavailableFromTime(), un.getUnavailableToTime()));
//
//        return !overlapUnavail;
//    }
//
//    private String formatTime(LocalTime t) {
//        return t.format(TIME_FORMATTER);
//    }
//
//    private Driver mapDtoToEntity(DriverDTO dto, LocalTime globalStart, LocalTime globalEnd) {
//        Driver d = new Driver();
//        mapDtoOntoEntity(dto, d, globalStart, globalEnd);
//        return d;
//    }
//
//    private void mapDtoOntoEntity(DriverDTO dto, Driver d, LocalTime globalStart, LocalTime globalEnd) {
//        d.setFirstName(dto.getFirstName());
//        d.setLastName(dto.getLastName());
//        d.setPhoneNumber(dto.getPhoneNumber());
//        d.setEmail(dto.getEmail());
//        d.setCity(dto.getCity());
//        d.setState(dto.getState());
//        d.setLicenseNumber(dto.getLicenseNumber());
//        d.setLicenseExpiryDate(dto.getLicenseExpiryDate());
//        d.setLicenseType(dto.getLicenseType());
//        d.setVehicleId(dto.getVehicleId());
//        d.setJoiningDate(dto.getJoiningDate());
//        d.setActive(dto.isActive());
//
//        d.getDriverAvailabilities().clear();
//        dto.getAvailability().forEach(a -> {
//            DriverAvailability av = new DriverAvailability();
//            av.setAvailableFrom(a.getAvailableFrom());
//            av.setAvailableTo(a.getAvailableTo());
//            av.setStartTime(globalStart);
//            av.setEndTime(globalEnd);
//            av.setDriver(d);
//            d.getDriverAvailabilities().add(av);
//        });
//
//        d.getDriverUnavailabilities().clear();
//        Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()).forEach(u -> {
//            DriverUnavailability du = new DriverUnavailability();
//            du.setUnavailableFrom(u.getUnavailableFrom());
//            du.setUnavailableTo(u.getUnavailableTo());
//            du.setUnavailableFromTime(u.getUnavailableFromTime());
//            du.setUnavailableToTime(u.getUnavailableToTime());
//            du.setDriver(d);
//            d.getDriverUnavailabilities().add(du);
//        });
//    }
//
//    private Set<LocalDate> collectDates(Driver driver, boolean subtractUnavail) {
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : driver.getDriverAvailabilities()) {
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
//                set.add(d);
//            }
//        }
//        if (subtractUnavail) {
//            for (DriverUnavailability un : driver.getDriverUnavailabilities()) {
//                for (LocalDate d = un.getUnavailableFrom(); !d.isAfter(un.getUnavailableTo()); d = d.plusDays(1)) {
//                    set.remove(d);
//                }
//            }
//        }
//        return set;
//    }
//
//    private Specification<Driver> buildSearchSpec(String name, String city, String state, String licenseType,
//                                                  Boolean active, Long vehicleId,
//                                                  String availableOn, String unavailableOn,
//                                                  String joiningDate, String licenseExpiryDate) {
//        return (root, query, cb) -> {
//            List<Predicate> ps = new ArrayList<>();
//
//            if (name != null && !name.isBlank())
//                ps.add(cb.or(
//                        cb.like(cb.lower(root.get("firstName")), "%" + name.toLowerCase() + "%"),
//                        cb.like(cb.lower(root.get("lastName")), "%" + name.toLowerCase() + "%")
//                ));
//            if (city != null && !city.isBlank())
//                ps.add(cb.like(cb.lower(root.get("city")), "%" + city.toLowerCase() + "%"));
//            if (state != null && !state.isBlank())
//                ps.add(cb.equal(cb.lower(root.get("state")), state.toLowerCase()));
//            if (licenseType != null && !licenseType.isBlank())
//                ps.add(cb.equal(cb.lower(root.get("licenseType")), licenseType.toLowerCase()));
//            if (active != null)
//                ps.add(cb.equal(root.get("isActive"), active));
//            if (vehicleId != null)
//                ps.add(cb.equal(root.get("vehicleId"), vehicleId));
//            if (joiningDate != null && !joiningDate.isBlank())
//                ps.add(cb.equal(root.get("joiningDate"), LocalDate.parse(joiningDate)));
//            if (licenseExpiryDate != null && !licenseExpiryDate.isBlank())
//                ps.add(cb.equal(root.get("licenseExpiryDate"), LocalDate.parse(licenseExpiryDate)));
//            if (availableOn != null && !availableOn.isBlank())
//                ps.add(dateExistsSubquery(query, root, cb, LocalDate.parse(availableOn), true));
//            if (unavailableOn != null && !unavailableOn.isBlank())
//                ps.add(dateExistsSubquery(query, root, cb, LocalDate.parse(unavailableOn), false));
//            return cb.and(ps.toArray(new Predicate[0]));
//        };
//    }
//
//    private Predicate dateExistsSubquery(CriteriaQuery<?> query,
//                                         Root<Driver> root,
//                                         CriteriaBuilder cb,
//                                         LocalDate date,
//                                         boolean avail) {
//        Subquery<Long> sq = query.subquery(Long.class);
//        Root<Driver> sr = sq.from(Driver.class);
//        Join<?, ?> join = avail
//                ? sr.join("driverAvailabilities", JoinType.INNER)
//                : sr.join("driverUnavailabilities", JoinType.INNER);
//        String fromField = avail ? "availableFrom" : "unavailableFrom";
//        String toField   = avail ? "availableTo"   : "unavailableTo";
//        sq.select(sr.get("id")).where(cb.and(
//                cb.equal(sr.get("id"), root.get("id")),
//                cb.lessThanOrEqualTo(join.get(fromField), date),
//                cb.greaterThanOrEqualTo(join.get(toField), date)
//        ));
//        return cb.exists(sq);
//    }
//}
//

//====================Final====================
//
//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//
//
//import com.rental.entity.*;
//import com.rental.globalexception.*;
//import com.rental.repository.*;
//import com.rental.service.DriverService;
//import jakarta.persistence.criteria.*;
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
//
//import java.time.LocalDate;
//import java.time.LocalTime;
//import java.time.format.DateTimeFormatter;
//import java.util.*;
//import java.util.stream.Collectors;
//
//
//@Service
//public class DriverServiceImpl implements DriverService {
//
//    private static final Logger log = LoggerFactory.getLogger(DriverServiceImpl.class);
//    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a");
//
//    @Autowired private DriverRepository driverRepo;
//    @Autowired private DriverAvailabilityRepository availabilityRepo;
//    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;
//
//    /* ===================== DELIVERY SLOT LABEL APIs ===================== */
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        int interval = cfg.getSlotInterval();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//        Map<String, LocalDate> earliest = new TreeMap<>();
//
//        List<Driver> allDrivers = driverRepo.findAllBasicDrivers();
//        for (Driver d : allDrivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            LocalTime current = serviceStart;
//            while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                final LocalTime slotFrom = current;
//                final LocalTime slotTo   = current.plusMinutes(interval);
//                String slotLabel = formatTime(slotFrom) + " - " + formatTime(slotTo);
//
//                boolean available = allDrivers.stream()
//                        .anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, slotFrom, slotTo));
//
//                if (available) {
//                    // keep earliest date for this label
//                    earliest.merge(slotLabel, loopDate,
//                            (oldDate, newDate) -> oldDate.isBefore(newDate) ? oldDate : newDate);
//                }
//                current = slotTo;
//            }
//        }
//
//        Map<String, List<String>> finalResult = new LinkedHashMap<>();
//        earliest.entrySet().stream()
//                .sorted(Map.Entry.comparingByValue())
//                .forEach(e -> finalResult
//                        .computeIfAbsent(e.getValue().toString(), k -> new ArrayList<>())
//                        .add(e.getKey()));
//
//        if (finalResult.values().stream().allMatch(List::isEmpty)) {
//            return ResponseBuilder.build(HttpStatus.OK, "No available slots found in the selected range.", Collections.emptyMap());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Unique available delivery slot labels fetched successfully", finalResult);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(LocalDate startDate, LocalDate endDate) {
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        int interval = cfg.getSlotInterval();
//        LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
//        LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();
//
//        Set<String> unique = new TreeSet<>();
//        List<Driver> allDrivers = driverRepo.findAllBasicDrivers();
//        for (Driver d : allDrivers) {
//            Hibernate.initialize(d.getDriverAvailabilities());
//            Hibernate.initialize(d.getDriverUnavailabilities());
//        }
//
//        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
//            final LocalDate loopDate = date;
//            LocalTime current = serviceStart;
//            while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
//                final LocalTime slotFrom = current;
//                final LocalTime slotTo   = current.plusMinutes(interval);
//
//                if (allDrivers.stream().anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, slotFrom, slotTo))) {
//                    unique.add(formatTime(slotFrom) + " - " + formatTime(slotTo));
//                }
//                current = slotTo;
//            }
//        }
//
//        List<SimpleSlotLabelDTO> list = unique.stream()
//                .map(SimpleSlotLabelDTO::new)
//                .collect(Collectors.toList());
//
//        if (list.isEmpty()) {
//            return ResponseBuilder.build(HttpStatus.OK, "No unique available slots found in the selected range.", Collections.emptyList());
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Unique available delivery time slots retrieved successfully", list);
//    }
//
//    /* ===================== CRUD & SEARCH ===================== */
//
//    @Override
//    public ResponseEntity<SuccessResponse> addDriver(@Valid DriverDTO dto) {
//        DeliverySlotConfig globalCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found. Configure service times first."));
//
//        LocalTime globalStart = globalCfg.getDeliveryServicesStartTime();
//        LocalTime globalEnd   = globalCfg.getDeliveryServicesEndTime();
//
//        List<Driver> dups = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());
//
//        for (Driver d : dups) {
//            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this phone number already exists.", null);
//            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this email already exists.", null);
//            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this license number already exists.", null);
//            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this vehicle ID already exists.", null);
//        }
//
//        if (hasDateOverlaps(dto.getAvailability().stream()
//                .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Availability dates overlap internally.", null);
//        }
//
//        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of())
//                .stream()
//                .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Unavailability dates overlap internally.", null);
//        }
//
//        for (AvailabilityDTO a : dto.getAvailability()) {
//            if (a.getStartTime() == null || a.getEndTime() == null) {
//                a.setStartTime(globalStart);
//                a.setEndTime(globalEnd);
//            } else if (a.getStartTime().isBefore(globalStart) || a.getEndTime().isAfter(globalEnd)) {
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Availability times [" + a.getStartTime() + "-" + a.getEndTime() +
//                                "] must be within global service hours [" + globalStart + "-" + globalEnd + "].", null);
//            }
//        }
//
//        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Availability times overlap.", null);
//        }
//        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Unavailability times overlap.", null);
//        }
//
//        Driver saved = driverRepo.save(mapDtoToEntity(dto, globalStart, globalEnd));
//        return ResponseBuilder.build(HttpStatus.CREATED, "Driver added successfully", saved);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        LocalTime globalStart = cfg.getDeliveryServicesStartTime();
//        LocalTime globalEnd   = cfg.getDeliveryServicesEndTime();
//
//        List<Driver> dups = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());
//
//        for (Driver d : dups) {
//            if (d.getId().equals(id)) continue;
//            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Phone number already in use.", null);
//            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Email already in use.", null);
//            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "License number already in use.", null);
//            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT, "Vehicle ID already in use.", null);
//        }
//
//        if (hasDateOverlaps(dto.getAvailability().stream()
//                .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated availability dates overlap.", null);
//        }
//        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of())
//                .stream()
//                .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
//                .toList())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated unavailability dates overlap.", null);
//        }
//
//        for (AvailabilityDTO a : dto.getAvailability()) {
//            if (a.getStartTime() == null || a.getEndTime() == null) {
//                a.setStartTime(globalStart);
//                a.setEndTime(globalEnd);
//            } else if (a.getStartTime().isBefore(globalStart) || a.getEndTime().isAfter(globalEnd)) {
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Availability times [" + a.getStartTime() + "-" + a.getEndTime() +
//                                "] must be within global service hours [" + globalStart + "-" + globalEnd + "].", null);
//            }
//        }
//        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated availability times overlap.", null);
//        }
//        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated unavailability times overlap.", null);
//        }
//
//        mapDtoOntoEntity(dto, driver, globalStart, globalEnd);
//        Driver updated = driverRepo.save(driver);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver updated successfully", updated);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> deleteDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//        driverRepo.delete(driver);
//        return ResponseBuilder.build(HttpStatus.OK, "Driver deleted successfully", null);
//    }
//
//    @Override
//    public ResponseEntity<?> getDriverById(Long id) {
//        return driverRepo.findById(id)
//                .<ResponseEntity<?>>map(d -> ResponseBuilder.build(HttpStatus.OK, "Driver fetched successfully", d))
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found with id: " + id));
//    }
//
//    @Override
//    public ResponseEntity<?> getAllDrivers() {
//        List<Driver> drivers = driverRepo.findAllShallow();
//        if (drivers.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available");
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers fetched successfully", drivers);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverByName(String name) {
//        List<Driver> list = driverRepo.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
//        if (list == null || list.isEmpty()) {
//            throw new DriverNotAvailableException("Driver not found with name: " + name);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers retrieved by name", list);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to) {
//        LocalDate start = LocalDate.parse(from);
//        LocalDate end   = LocalDate.parse(to);
//
//        Specification<Driver> spec = (root, q, cb) -> {
//            Join<Driver, DriverAvailability> j = root.join("driverAvailabilities");
//            return cb.and(
//                    cb.lessThanOrEqualTo(j.get("availableFrom"), end),
//                    cb.greaterThanOrEqualTo(j.get("availableTo"), start)
//            );
//        };
//
//        List<Driver> list = driverRepo.findAll(spec);
//        if (list.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available between " + from + " and " + to);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers available in range", list);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date) {
//        LocalDate target = LocalDate.parse(date);
//        Specification<Driver> spec = (root, q, cb) -> {
//            Join<Driver, DriverUnavailability> j = root.join("driverUnavailabilities");
//            return cb.and(
//                    cb.lessThanOrEqualTo(j.get("unavailableFrom"), target),
//                    cb.greaterThanOrEqualTo(j.get("unavailableTo"), target)
//            );
//        };
//        List<Driver> list = driverRepo.findAll(spec);
//        if (list.isEmpty()) {
//            throw new DriverNotAvailableException("No drivers available on " + target);
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers unavailable on date", list);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDrivers(
//            int page, int size, String sortBy, String direction,
//            String name, String city, String state, String licenseType,
//            Boolean active, String availableOn, String unavailableOn,
//            String joiningDate, String licenseExpiryDate, Long vehicleId) {
//
//        Pageable pageable = PageRequest.of(page, size,
//                "desc".equalsIgnoreCase(direction) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending());
//
//        Specification<Driver> spec = buildSearchSpec(name, city, state, licenseType,
//                active, vehicleId, availableOn, unavailableOn, joiningDate, licenseExpiryDate);
//
//        Page<Driver> pg = driverRepo.findAll(spec, pageable);
//
//        if (pg.isEmpty()) {
//            throw new PaginationException("Drivers Not retrieved with pagination");
//        }
//
//        Map<String, Object> data = new HashMap<>();
//        data.put("drivers", pg.getContent());
//        data.put("currentPage", pg.getNumber());
//        data.put("totalItems", pg.getTotalElements());
//        data.put("totalPages", pg.getTotalPages());
//
//        return ResponseBuilder.build(HttpStatus.OK, "Drivers retrieved with pagination", data);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
//        List<DriverAvailability> all = availabilityRepo.findAll();
//        if (all == null || all.isEmpty()) {
//            throw new InvalidException("No driver availability records found.");
//        }
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : all) {
//            if (av.getAvailableFrom() == null || av.getAvailableTo() == null) {
//                throw new InvalidException("Invalid availability date range for a driver.");
//            }
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
//                set.add(d);
//            }
//        }
//        return ResponseBuilder.build(HttpStatus.OK, "Unique available dates retrieved", new ArrayList<>(set));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> addUnavailability(Long id, UnavailabilityDTO dto) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//
//        for (DriverUnavailability ex : driver.getDriverUnavailabilities()) {
//            if (!ex.getUnavailableTo().isBefore(dto.getUnavailableFrom())
//                    && !ex.getUnavailableFrom().isAfter(dto.getUnavailableTo())) {
//                if (doTimeRangesOverlap(ex.getUnavailableFromTime(), ex.getUnavailableToTime(),
//                        dto.getUnavailableFromTime(), dto.getUnavailableToTime())) {
//                    return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                            "Overlap with existing unavailability in date and time.", null);
//                }
//            }
//        }
//
//        DriverUnavailability un = new DriverUnavailability();
//        un.setUnavailableFrom(dto.getUnavailableFrom());
//        un.setUnavailableTo(dto.getUnavailableTo());
//        un.setUnavailableFromTime(dto.getUnavailableFromTime());
//        un.setUnavailableToTime(dto.getUnavailableToTime());
//        un.setDriver(driver);
//
//        driver.getDriverUnavailabilities().add(un);
//        return ResponseBuilder.build(HttpStatus.OK, "Unavailability added", driverRepo.save(driver));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//        return ResponseBuilder.build(HttpStatus.OK, "Driver available dates retrieved", collectDates(driver, false));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
//        return ResponseBuilder.build(HttpStatus.OK, "Driver actual available dates retrieved", collectDates(driver, true));
//    }
//
//    /* ===================== PRIVATE HELPERS ===================== */
//
//    private boolean hasDateOverlaps(List<Map.Entry<LocalDate, LocalDate>> ranges) {
//        for (int i = 0; i < ranges.size(); i++) {
//            for (int j = i + 1; j < ranges.size(); j++) {
//                if (!ranges.get(i).getValue().isBefore(ranges.get(j).getKey())
//                        && !ranges.get(i).getKey().isAfter(ranges.get(j).getValue())) {
//                    return true;
//                }
//            }
//        }
//        return false;
//    }
//
//    private boolean hasAvailabilityTimeOverlaps(List<AvailabilityDTO> avs) {
//        Map<AbstractMap.SimpleEntry<LocalDate, LocalDate>, List<AvailabilityDTO>> grouped =
//                avs.stream().collect(Collectors.groupingBy(
//                        a -> new AbstractMap.SimpleEntry<>(a.getAvailableFrom(), a.getAvailableTo())
//                ));
//        for (List<AvailabilityDTO> list : grouped.values()) {
//            for (int i = 0; i < list.size(); i++) {
//                for (int j = i + 1; j < list.size(); j++) {
//                    if (doTimeRangesOverlap(list.get(i).getStartTime(), list.get(i).getEndTime(),
//                            list.get(j).getStartTime(), list.get(j).getEndTime())) {
//                        return true;
//                    }
//                }
//            }
//        }
//        return false;
//    }
//
//    private boolean hasUnavailabilityTimeOverlaps(List<UnavailabilityDTO> unavs) {
//        Map<AbstractMap.SimpleEntry<LocalDate, LocalDate>, List<UnavailabilityDTO>> grouped =
//                unavs.stream().collect(Collectors.groupingBy(
//                        u -> new AbstractMap.SimpleEntry<>(u.getUnavailableFrom(), u.getUnavailableTo())
//                ));
//        for (List<UnavailabilityDTO> list : grouped.values()) {
//            for (int i = 0; i < list.size(); i++) {
//                for (int j = i + 1; j < list.size(); j++) {
//                    UnavailabilityDTO u1 = list.get(i);
//                    UnavailabilityDTO u2 = list.get(j);
//                    if (u1.getUnavailableFromTime() != null && u1.getUnavailableToTime() != null &&
//                        u2.getUnavailableFromTime() != null && u2.getUnavailableToTime() != null) {
//                        if (doTimeRangesOverlap(u1.getUnavailableFromTime(), u1.getUnavailableToTime(),
//                                u2.getUnavailableFromTime(), u2.getUnavailableToTime())) {
//                            return true;
//                        }
//                    } else if (u1.getUnavailableFromTime() == null && u2.getUnavailableFromTime() == null) {
//                        return true;
//                    } else if ((u1.getUnavailableFromTime() == null && (u2.getUnavailableFromTime() != null || u2.getUnavailableToTime() != null)) ||
//                               (u2.getUnavailableFromTime() == null && (u1.getUnavailableFromTime() != null || u1.getUnavailableToTime() != null))) {
//                        return true;
//                    }
//                }
//            }
//        }
//        return false;
//    }
//
//    private boolean doTimeRangesOverlap(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
//        if (s1 == null || e1 == null || s2 == null || e2 == null) {
//            return true;
//        }
//        return !e1.isBefore(s2) && !e2.isBefore(s1);
//    }
//
//    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
//        boolean hasAvail = driver.getDriverAvailabilities().stream()
//                .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) &&
//                        !date.isAfter(av.getAvailableTo()) &&
//                        !from.isBefore(av.getStartTime()) &&
//                        !to.isAfter(av.getEndTime()));
//
//        if (!hasAvail) return false;
//
//        boolean overlapUnavail = driver.getDriverUnavailabilities().stream()
//                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) &&
//                        !date.isAfter(un.getUnavailableTo()) &&
//                        doTimeRangesOverlap(from, to, un.getUnavailableFromTime(), un.getUnavailableToTime()));
//
//        return !overlapUnavail;
//    }
//
//    private String formatTime(LocalTime t) {
//        return t.format(TIME_FORMATTER);
//    }
//
//    private Driver mapDtoToEntity(DriverDTO dto, LocalTime globalStart, LocalTime globalEnd) {
//        Driver d = new Driver();
//        mapDtoOntoEntity(dto, d, globalStart, globalEnd);
//        return d;
//    }
//
//    private void mapDtoOntoEntity(DriverDTO dto, Driver d, LocalTime globalStart, LocalTime globalEnd) {
//        d.setFirstName(dto.getFirstName());
//        d.setLastName(dto.getLastName());
//        d.setPhoneNumber(dto.getPhoneNumber());
//        d.setEmail(dto.getEmail());
//        d.setCity(dto.getCity());
//        d.setState(dto.getState());
//        d.setLicenseNumber(dto.getLicenseNumber());
//        d.setLicenseExpiryDate(dto.getLicenseExpiryDate());
//        d.setLicenseType(dto.getLicenseType());
//        d.setVehicleId(dto.getVehicleId());
//        d.setJoiningDate(dto.getJoiningDate());
//        d.setActive(dto.isActive());
//
//        d.getDriverAvailabilities().clear();
//        dto.getAvailability().forEach(a -> {
//            DriverAvailability av = new DriverAvailability();
//            av.setAvailableFrom(a.getAvailableFrom());
//            av.setAvailableTo(a.getAvailableTo());
//            av.setStartTime(globalStart);
//            av.setEndTime(globalEnd);
//            av.setDriver(d);
//            d.getDriverAvailabilities().add(av);
//        });
//
//        d.getDriverUnavailabilities().clear();
//        Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()).forEach(u -> {
//            DriverUnavailability du = new DriverUnavailability();
//            du.setUnavailableFrom(u.getUnavailableFrom());
//            du.setUnavailableTo(u.getUnavailableTo());
//            du.setUnavailableFromTime(u.getUnavailableFromTime());
//            du.setUnavailableToTime(u.getUnavailableToTime());
//            du.setDriver(d);
//            d.getDriverUnavailabilities().add(du);
//        });
//    }
//
//    private Set<LocalDate> collectDates(Driver driver, boolean subtractUnavail) {
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : driver.getDriverAvailabilities()) {
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
//                set.add(d);
//            }
//        }
//        if (subtractUnavail) {
//            for (DriverUnavailability un : driver.getDriverUnavailabilities()) {
//                for (LocalDate d = un.getUnavailableFrom(); !d.isAfter(un.getUnavailableTo()); d = d.plusDays(1)) {
//                    set.remove(d);
//                }
//            }
//        }
//        return set;
//    }
//
//    private Specification<Driver> buildSearchSpec(String name, String city, String state, String licenseType,
//                                                  Boolean active, Long vehicleId,
//                                                  String availableOn, String unavailableOn,
//                                                  String joiningDate, String licenseExpiryDate) {
//        return (root, query, cb) -> {
//            List<Predicate> ps = new ArrayList<>();
//
//            if (name != null && !name.isBlank())
//                ps.add(cb.or(
//                        cb.like(cb.lower(root.get("firstName")), "%" + name.toLowerCase() + "%"),
//                        cb.like(cb.lower(root.get("lastName")), "%" + name.toLowerCase() + "%")
//                ));
//            if (city != null && !city.isBlank())
//                ps.add(cb.like(cb.lower(root.get("city")), "%" + city.toLowerCase() + "%"));
//            if (state != null && !state.isBlank())
//                ps.add(cb.equal(cb.lower(root.get("state")), state.toLowerCase()));
//            if (licenseType != null && !licenseType.isBlank())
//                ps.add(cb.equal(cb.lower(root.get("licenseType")), licenseType.toLowerCase()));
//            if (active != null)
//                ps.add(cb.equal(root.get("isActive"), active));
//            if (vehicleId != null)
//                ps.add(cb.equal(root.get("vehicleId"), vehicleId));
//            if (joiningDate != null && !joiningDate.isBlank())
//                ps.add(cb.equal(root.get("joiningDate"), LocalDate.parse(joiningDate)));
//            if (licenseExpiryDate != null && !licenseExpiryDate.isBlank())
//                ps.add(cb.equal(root.get("licenseExpiryDate"), LocalDate.parse(licenseExpiryDate)));
//            if (availableOn != null && !availableOn.isBlank())
//                ps.add(dateExistsSubquery(query, root, cb, LocalDate.parse(availableOn), true));
//            if (unavailableOn != null && !unavailableOn.isBlank())
//                ps.add(dateExistsSubquery(query, root, cb, LocalDate.parse(unavailableOn), false));
//            return cb.and(ps.toArray(new Predicate[0]));
//        };
//    }
//
//    private Predicate dateExistsSubquery(CriteriaQuery<?> query,
//                                         Root<Driver> root,
//                                         CriteriaBuilder cb,
//                                         LocalDate date,
//                                         boolean avail) {
//        Subquery<Long> sq = query.subquery(Long.class);
//        Root<Driver> sr = sq.from(Driver.class);
//        Join<?, ?> join = avail
//                ? sr.join("driverAvailabilities", JoinType.INNER)
//                : sr.join("driverUnavailabilities", JoinType.INNER);
//        String fromField = avail ? "availableFrom" : "unavailableFrom";
//        String toField   = avail ? "availableTo"   : "unavailableTo";
//        sq.select(sr.get("id")).where(cb.and(
//                cb.equal(sr.get("id"), root.get("id")),
//                cb.lessThanOrEqualTo(join.get(fromField), date),
//                cb.greaterThanOrEqualTo(join.get(toField), date)
//        ));
//        return cb.exists(sq);
//    }
//}


//===============================NEW
package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.globalexception.*;
import com.rental.repository.*;
import com.rental.service.DriverService;
import jakarta.persistence.criteria.*;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.AbstractMap.SimpleEntry;
import java.util.stream.Collectors;

@Service
public class DriverServiceImpl implements DriverService {

    private static final Logger log = LoggerFactory.getLogger(DriverServiceImpl.class);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("hh:mm a");

    @Autowired private DriverRepository driverRepo;
    @Autowired private DriverAvailabilityRepository availabilityRepo;
    @Autowired private DeliverySlotConfigRepository deliverySlotConfigRepo;

    /* ============================================================
       DELIVERY SLOT LABEL APIS
       ============================================================ */

    @Override
    public ResponseEntity<SuccessResponse> getAvailableDeliverySlotLabelsForHomeDelivery(LocalDate startDate, LocalDate endDate) {
        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));

        final int interval = cfg.getSlotInterval();
        final LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
        final LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();

        // key = slotLabel, value = earliest date it is available
        Map<String, LocalDate> earliest = new TreeMap<>();

        List<Driver> allDrivers = driverRepo.findAllBasicDrivers();
        for (Driver d : allDrivers) {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        }

        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            final LocalDate loopDate = d; // effectively final
            LocalTime current = serviceStart;
            while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
                final LocalTime slotFrom = current;
                final LocalTime slotTo   = current.plusMinutes(interval);
                final String slotLabel   = formatTime(slotFrom) + " - " + formatTime(slotTo);

                boolean available = allDrivers.stream()
                        .anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, slotFrom, slotTo));

                if (available) {
                    earliest.merge(slotLabel, loopDate,
                            (oldDate, newDate) -> oldDate.isBefore(newDate) ? oldDate : newDate);
                }
                current = slotTo;
            }
        }

        Map<String, List<String>> finalResult = new LinkedHashMap<>();
        earliest.entrySet().stream()
                .sorted(Map.Entry.comparingByValue())
                .forEach(e -> finalResult
                        .computeIfAbsent(e.getValue().toString(), k -> new ArrayList<>())
                        .add(e.getKey()));

        if (finalResult.values().stream().allMatch(List::isEmpty)) {
            return ResponseBuilder.build(HttpStatus.OK, "No available slots found in the selected range.", Collections.emptyMap());
        }
        return ResponseBuilder.build(HttpStatus.OK,
                "Unique available delivery slot labels fetched successfully", finalResult);
    }

    @Override
    public ResponseEntity<SuccessResponse> getUniqueAvailableDeliverySlotLabels(LocalDate startDate, LocalDate endDate) {
        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));

        final int interval = cfg.getSlotInterval();
        final LocalTime serviceStart = cfg.getDeliveryServicesStartTime();
        final LocalTime serviceEnd   = cfg.getDeliveryServicesEndTime();

        Set<String> unique = new TreeSet<>();
        List<Driver> allDrivers = driverRepo.findAllBasicDrivers();
        for (Driver d : allDrivers) {
            Hibernate.initialize(d.getDriverAvailabilities());
            Hibernate.initialize(d.getDriverUnavailabilities());
        }

        for (LocalDate d = startDate; !d.isAfter(endDate); d = d.plusDays(1)) {
            final LocalDate loopDate = d; // <- THIS fixes “effectively final” error
            LocalTime current = serviceStart;
            while (!current.plusMinutes(interval).isAfter(serviceEnd)) {
                final LocalTime slotFrom = current;
                final LocalTime slotTo   = current.plusMinutes(interval);

                if (allDrivers.stream().anyMatch(dr -> isDriverAvailableAtTime(dr, loopDate, slotFrom, slotTo))) {
                    unique.add(formatTime(slotFrom) + " - " + formatTime(slotTo));
                }
                current = slotTo;
            }
        }

        List<SimpleSlotLabelDTO> list = unique.stream()
                .map(SimpleSlotLabelDTO::new)
                .collect(Collectors.toList());

        if (list.isEmpty()) {
            return ResponseBuilder.build(HttpStatus.OK, "No unique available slots found in the selected range.", Collections.emptyList());
        }
        return ResponseBuilder.build(HttpStatus.OK, "Unique available delivery time slots retrieved successfully", list);
    }

    /* ============================================================
       CRUD & SEARCH
       ============================================================ */

    @Override
    public ResponseEntity<SuccessResponse> addDriver(@Valid DriverDTO dto) {
        DeliverySlotConfig globalCfg = deliverySlotConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found. Configure service times first."));

        LocalTime globalStart = globalCfg.getDeliveryServicesStartTime();
        LocalTime globalEnd   = globalCfg.getDeliveryServicesEndTime();

        // Duplicates
        List<Driver> dups = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());

        for (Driver d : dups) {
            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this phone number already exists.", null);
            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this email already exists.", null);
            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this license number already exists.", null);
            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Driver with this vehicle ID already exists.", null);
        }

        // Overlap checks
        if (hasDateOverlaps(dto.getAvailability().stream()
                .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
                .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Availability dates overlap internally.", null);
        }

        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of())
                .stream()
                .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
                .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Unavailability dates overlap internally.", null);
        }

        // Time range validations vs global
        for (AvailabilityDTO a : dto.getAvailability()) {
            if (a.getStartTime() == null || a.getEndTime() == null) {
                a.setStartTime(globalStart);
                a.setEndTime(globalEnd);
            } else if (a.getStartTime().isBefore(globalStart) || a.getEndTime().isAfter(globalEnd)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Availability times [" + a.getStartTime() + "-" + a.getEndTime() +
                                "] must be within global service hours [" + globalStart + "-" + globalEnd + "].", null);
            }
        }

        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Availability times overlap.", null);
        }
        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Unavailability times overlap.", null);
        }

        Driver saved = driverRepo.save(mapDtoToEntity(dto, globalStart, globalEnd));
        return ResponseBuilder.build(HttpStatus.CREATED, "Driver added successfully", saved);
    }

    @Override
    public ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));

        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream().findFirst()
                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));

        LocalTime globalStart = cfg.getDeliveryServicesStartTime();
        LocalTime globalEnd   = cfg.getDeliveryServicesEndTime();

        // duplicate checks (skip current driver)
        List<Driver> dups = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());

        for (Driver d : dups) {
            if (d.getId().equals(id)) continue;
            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Phone number already in use.", null);
            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Email already in use.", null);
            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "License number already in use.", null);
            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Vehicle ID already in use.", null);
        }

        // Overlap checks
        if (hasDateOverlaps(dto.getAvailability().stream()
                .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
                .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated availability dates overlap.", null);
        }
        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of())
                .stream()
                .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
                .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated unavailability dates overlap.", null);
        }

        for (AvailabilityDTO a : dto.getAvailability()) {
            if (a.getStartTime() == null || a.getEndTime() == null) {
                a.setStartTime(globalStart);
                a.setEndTime(globalEnd);
            } else if (a.getStartTime().isBefore(globalStart) || a.getEndTime().isAfter(globalEnd)) {
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Availability times [" + a.getStartTime() + "-" + a.getEndTime() +
                                "] must be within global service hours [" + globalStart + "-" + globalEnd + "].", null);
            }
        }
        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated availability times overlap.", null);
        }
        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST, "Updated unavailability times overlap.", null);
        }

        mapDtoOntoEntity(dto, driver, globalStart, globalEnd);
        Driver updated = driverRepo.save(driver);
        return ResponseBuilder.build(HttpStatus.OK, "Driver updated successfully", updated);
    }

    @Override
    public ResponseEntity<SuccessResponse> deleteDriver(Long id) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
        driverRepo.delete(driver);
        return ResponseBuilder.build(HttpStatus.OK, "Driver deleted successfully", null);
    }

    @Override
    public ResponseEntity<?> getDriverById(Long id) {
        return driverRepo.findById(id)
                .<ResponseEntity<?>>map(d -> ResponseBuilder.build(HttpStatus.OK, "Driver fetched successfully", d))
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found with id: " + id));
    }

    @Override
    public ResponseEntity<?> getAllDrivers() {
        List<Driver> drivers = driverRepo.findAllShallow();
        if (drivers.isEmpty()) {
            throw new DriverNotAvailableException("No drivers available");
        }
        return ResponseBuilder.build(HttpStatus.OK, "Drivers fetched successfully", drivers);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriverByName(String name) {
        List<Driver> list = driverRepo.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
        if (list == null || list.isEmpty()) {
            throw new DriverNotAvailableException("Driver not found with name: " + name);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Drivers retrieved by name", list);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(String from, String to) {
        LocalDate start = LocalDate.parse(from);
        LocalDate end   = LocalDate.parse(to);

        Specification<Driver> spec = (root, q, cb) -> {
            Join<Driver, DriverAvailability> j = root.join("driverAvailabilities");
            return cb.and(
                    cb.lessThanOrEqualTo(j.get("availableFrom"), end),
                    cb.greaterThanOrEqualTo(j.get("availableTo"), start)
            );
        };

        List<Driver> list = driverRepo.findAll(spec);
        if (list.isEmpty()) {
            throw new DriverNotAvailableException("No drivers available between " + from + " and " + to);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Drivers available in range", list);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(String date) {
        LocalDate target = LocalDate.parse(date);
        Specification<Driver> spec = (root, q, cb) -> {
            Join<Driver, DriverUnavailability> j = root.join("driverUnavailabilities");
            return cb.and(
                    cb.lessThanOrEqualTo(j.get("unavailableFrom"), target),
                    cb.greaterThanOrEqualTo(j.get("unavailableTo"), target)
            );
        };
        List<Driver> list = driverRepo.findAll(spec);
        if (list.isEmpty()) {
            throw new DriverNotAvailableException("No drivers available on " + target);
        }
        return ResponseBuilder.build(HttpStatus.OK, "Drivers unavailable on date", list);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDrivers(
            int page, int size, String sortBy, String direction,
            String name, String city, String state, String licenseType,
            Boolean active, String availableOn, String unavailableOn,
            String joiningDate, String licenseExpiryDate, Long vehicleId) {

        Pageable pageable = PageRequest.of(page, size,
                "desc".equalsIgnoreCase(direction) ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending());

        Specification<Driver> spec = buildSearchSpec(name, city, state, licenseType,
                active, vehicleId, availableOn, unavailableOn, joiningDate, licenseExpiryDate);

        Page<Driver> pg = driverRepo.findAll(spec, pageable);
        if (pg.isEmpty()) {
            throw new PaginationException("Drivers Not retrieved with pagination");
        }

        Map<String, Object> data = new HashMap<>();
        data.put("drivers", pg.getContent());
        data.put("currentPage", pg.getNumber());
        data.put("totalItems", pg.getTotalElements());
        data.put("totalPages", pg.getTotalPages());

        return ResponseBuilder.build(HttpStatus.OK, "Drivers retrieved with pagination", data);
    }

    @Override
    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
        List<DriverAvailability> all = availabilityRepo.findAll();
        if (all == null || all.isEmpty()) {
            throw new InvalidException("No driver availability records found.");
        }
        Set<LocalDate> set = new TreeSet<>();
        for (DriverAvailability av : all) {
            if (av.getAvailableFrom() == null || av.getAvailableTo() == null) {
                throw new InvalidException("Invalid availability date range for a driver.");
            }
            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
                set.add(d);
            }
        }
        return ResponseBuilder.build(HttpStatus.OK, "Unique available dates retrieved", new ArrayList<>(set));
    }

    @Override
    public ResponseEntity<SuccessResponse> addUnavailability(Long id, UnavailabilityDTO dto) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));

        for (DriverUnavailability ex : driver.getDriverUnavailabilities()) {
            if (!ex.getUnavailableTo().isBefore(dto.getUnavailableFrom())
                    && !ex.getUnavailableFrom().isAfter(dto.getUnavailableTo())) {
                if (doTimeRangesOverlap(ex.getUnavailableFromTime(), ex.getUnavailableToTime(),
                        dto.getUnavailableFromTime(), dto.getUnavailableToTime())) {
                    return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                            "Overlap with existing unavailability in date and time.", null);
                }
            }
        }

        DriverUnavailability un = new DriverUnavailability();
        un.setUnavailableFrom(dto.getUnavailableFrom());
        un.setUnavailableTo(dto.getUnavailableTo());
        un.setUnavailableFromTime(dto.getUnavailableFromTime());
        un.setUnavailableToTime(dto.getUnavailableToTime());
        un.setDriver(driver);

        driver.getDriverUnavailabilities().add(un);
        return ResponseBuilder.build(HttpStatus.OK, "Unavailability added", driverRepo.save(driver));
    }

    @Override
    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
        return ResponseBuilder.build(HttpStatus.OK, "Driver available dates retrieved", collectDates(driver, false));
    }

    @Override
    public ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
        return ResponseBuilder.build(HttpStatus.OK, "Driver actual available dates retrieved", collectDates(driver, true));
    }

    /* ============================================================
       PRIVATE HELPERS
       ============================================================ */

    private boolean hasDateOverlaps(List<Map.Entry<LocalDate, LocalDate>> ranges) {
        for (int i = 0; i < ranges.size(); i++) {
            for (int j = i + 1; j < ranges.size(); j++) {
                if (!ranges.get(i).getValue().isBefore(ranges.get(j).getKey())
                        && !ranges.get(i).getKey().isAfter(ranges.get(j).getValue())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasAvailabilityTimeOverlaps(List<AvailabilityDTO> avs) {
        Map<SimpleEntry<LocalDate, LocalDate>, List<AvailabilityDTO>> grouped =
                avs.stream().collect(Collectors.groupingBy(
                        a -> new SimpleEntry<>(a.getAvailableFrom(), a.getAvailableTo())
                ));
        for (List<AvailabilityDTO> list : grouped.values()) {
            for (int i = 0; i < list.size(); i++) {
                for (int j = i + 1; j < list.size(); j++) {
                    if (doTimeRangesOverlap(list.get(i).getStartTime(), list.get(i).getEndTime(),
                            list.get(j).getStartTime(), list.get(j).getEndTime())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hasUnavailabilityTimeOverlaps(List<UnavailabilityDTO> unavs) {
        Map<SimpleEntry<LocalDate, LocalDate>, List<UnavailabilityDTO>> grouped =
                unavs.stream().collect(Collectors.groupingBy(
                        u -> new SimpleEntry<>(u.getUnavailableFrom(), u.getUnavailableTo())
                ));
        for (List<UnavailabilityDTO> list : grouped.values()) {
            for (int i = 0; i < list.size(); i++) {
                for (int j = i + 1; j < list.size(); j++) {
                    UnavailabilityDTO u1 = list.get(i);
                    UnavailabilityDTO u2 = list.get(j);
                    if (u1.getUnavailableFromTime() != null && u1.getUnavailableToTime() != null &&
                        u2.getUnavailableFromTime() != null && u2.getUnavailableToTime() != null) {
                        if (doTimeRangesOverlap(u1.getUnavailableFromTime(), u1.getUnavailableToTime(),
                                u2.getUnavailableFromTime(), u2.getUnavailableToTime())) {
                            return true;
                        }
                    } else if (u1.getUnavailableFromTime() == null && u2.getUnavailableFromTime() == null) {
                        return true;
                    } else if ((u1.getUnavailableFromTime() == null && (u2.getUnavailableFromTime() != null || u2.getUnavailableToTime() != null)) ||
                               (u2.getUnavailableFromTime() == null && (u1.getUnavailableFromTime() != null || u1.getUnavailableToTime() != null))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean doTimeRangesOverlap(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        if (s1 == null || e1 == null || s2 == null || e2 == null) return true;
        return !e1.isBefore(s2) && !e2.isBefore(s1);
    }

    private boolean isDriverAvailableAtTime(Driver driver, LocalDate date, LocalTime from, LocalTime to) {
        boolean hasAvail = driver.getDriverAvailabilities().stream()
                .anyMatch(av -> !date.isBefore(av.getAvailableFrom()) &&
                        !date.isAfter(av.getAvailableTo()) &&
                        !from.isBefore(av.getStartTime()) &&
                        !to.isAfter(av.getEndTime()));

        if (!hasAvail) return false;

        boolean overlapUnavail = driver.getDriverUnavailabilities().stream()
                .anyMatch(un -> !date.isBefore(un.getUnavailableFrom()) &&
                        !date.isAfter(un.getUnavailableTo()) &&
                        doTimeRangesOverlap(from, to, un.getUnavailableFromTime(), un.getUnavailableToTime()));

        return !overlapUnavail;
    }

    private String formatTime(LocalTime t) {
        return t.format(TIME_FORMATTER);
    }

    private Driver mapDtoToEntity(DriverDTO dto, LocalTime globalStart, LocalTime globalEnd) {
        Driver d = new Driver();
        mapDtoOntoEntity(dto, d, globalStart, globalEnd);
        return d;
    }

    private void mapDtoOntoEntity(DriverDTO dto, Driver d, LocalTime globalStart, LocalTime globalEnd) {
        d.setFirstName(dto.getFirstName());
        d.setLastName(dto.getLastName());
        d.setPhoneNumber(dto.getPhoneNumber());
        d.setEmail(dto.getEmail());
        d.setCity(dto.getCity());
        d.setState(dto.getState());
        d.setLicenseNumber(dto.getLicenseNumber());
        d.setLicenseExpiryDate(dto.getLicenseExpiryDate());
        d.setLicenseType(dto.getLicenseType());
        d.setVehicleId(dto.getVehicleId());
        d.setJoiningDate(dto.getJoiningDate());
        d.setActive(dto.isActive());

        d.getDriverAvailabilities().clear();
        dto.getAvailability().forEach(a -> {
            DriverAvailability av = new DriverAvailability();
            av.setAvailableFrom(a.getAvailableFrom());
            av.setAvailableTo(a.getAvailableTo());
            av.setStartTime(globalStart);
            av.setEndTime(globalEnd);
            av.setDriver(d);
            d.getDriverAvailabilities().add(av);
        });

        d.getDriverUnavailabilities().clear();
        Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()).forEach(u -> {
            DriverUnavailability du = new DriverUnavailability();
            du.setUnavailableFrom(u.getUnavailableFrom());
            du.setUnavailableTo(u.getUnavailableTo());
            du.setUnavailableFromTime(u.getUnavailableFromTime());
            du.setUnavailableToTime(u.getUnavailableToTime());
            du.setDriver(d);
            d.getDriverUnavailabilities().add(du);
        });
    }

    private Set<LocalDate> collectDates(Driver driver, boolean subtractUnavail) {
        Set<LocalDate> set = new TreeSet<>();
        for (DriverAvailability av : driver.getDriverAvailabilities()) {
            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
                set.add(d);
            }
        }
        if (subtractUnavail) {
            for (DriverUnavailability un : driver.getDriverUnavailabilities()) {
                for (LocalDate d = un.getUnavailableFrom(); !d.isAfter(un.getUnavailableTo()); d = d.plusDays(1)) {
                    set.remove(d);
                }
            }
        }
        return set;
    }

    private Specification<Driver> buildSearchSpec(String name, String city, String state, String licenseType,
                                                  Boolean active, Long vehicleId,
                                                  String availableOn, String unavailableOn,
                                                  String joiningDate, String licenseExpiryDate) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();

            if (name != null && !name.isBlank()) {
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), "%" + name.toLowerCase() + "%"),
                        cb.like(cb.lower(root.get("lastName")), "%" + name.toLowerCase() + "%")
                ));
            }
            if (city != null && !city.isBlank())
                ps.add(cb.like(cb.lower(root.get("city")), "%" + city.toLowerCase() + "%"));
            if (state != null && !state.isBlank())
                ps.add(cb.equal(cb.lower(root.get("state")), state.toLowerCase()));
            if (licenseType != null && !licenseType.isBlank())
                ps.add(cb.equal(cb.lower(root.get("licenseType")), licenseType.toLowerCase()));
            if (active != null)
                ps.add(cb.equal(root.get("isActive"), active));
            if (vehicleId != null)
                ps.add(cb.equal(root.get("vehicleId"), vehicleId));
            if (joiningDate != null && !joiningDate.isBlank())
                ps.add(cb.equal(root.get("joiningDate"), LocalDate.parse(joiningDate)));
            if (licenseExpiryDate != null && !licenseExpiryDate.isBlank())
                ps.add(cb.equal(root.get("licenseExpiryDate"), LocalDate.parse(licenseExpiryDate)));
            if (availableOn != null && !availableOn.isBlank())
                ps.add(dateExistsSubquery(query, root, cb, LocalDate.parse(availableOn), true));
            if (unavailableOn != null && !unavailableOn.isBlank())
                ps.add(dateExistsSubquery(query, root, cb, LocalDate.parse(unavailableOn), false));
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }

    private Predicate dateExistsSubquery(CriteriaQuery<?> query,
                                         Root<Driver> root,
                                         CriteriaBuilder cb,
                                         LocalDate date,
                                         boolean avail) {
        Subquery<Long> sq = query.subquery(Long.class);
        Root<Driver> sr = sq.from(Driver.class);
        Join<?, ?> join = avail
                ? sr.join("driverAvailabilities", JoinType.INNER)
                : sr.join("driverUnavailabilities", JoinType.INNER);
        String fromField = avail ? "availableFrom" : "unavailableFrom";
        String toField   = avail ? "availableTo"   : "unavailableTo";
        sq.select(sr.get("id")).where(cb.and(
                cb.equal(sr.get("id"), root.get("id")),
                cb.lessThanOrEqualTo(join.get(fromField), date),
                cb.greaterThanOrEqualTo(join.get(toField), date)
        ));
        return cb.exists(sq);
    }
}
