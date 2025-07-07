//package com.rental.serviceimpl;
//
//import com.rental.dto.DriverDTO;
//import com.rental.dto.UnavailabilityDTO;
//import com.rental.entity.Driver;
//import com.rental.entity.DriverAvailability;
//import com.rental.entity.DriverUnavailability;
//import com.rental.repository.DriverRepository;
//import com.rental.repository.DriverUnavailabilityRepository;
//import com.rental.repository.DriverAvailabilityRepository;
//import com.rental.service.DriverService;
//import jakarta.persistence.criteria.Join;
//import jakarta.persistence.criteria.JoinType;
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
//import java.time.LocalDate;
//import java.util.*;
//import java.util.stream.Collectors;
//
//@Service
//public class DriverServiceImpl implements DriverService {
//
//    @Autowired
//    DriverRepository driverRepo;
//
//    @Autowired
//    DriverAvailabilityRepository availabilityRepo;
//    
//    @Autowired
//    DriverUnavailabilityRepository unavailabilityRepo;
//    
//    
//    @Override
//    public ResponseEntity<String> addDriver(DriverDTO dto) {
//        Optional<Driver> existingDriver = driverRepo.findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                dto.getPhoneNumber(), dto.getEmail(), dto.getLicenseNumber(), dto.getVehicleId());
//
//        if (existingDriver.isPresent()) {
//            Driver existing = existingDriver.get();
//            if (existing.getPhoneNumber().equals(dto.getPhoneNumber())) {
//                return new ResponseEntity<>("Driver with this phone number already exists.", HttpStatus.CONFLICT);
//            }
//            if (existing.getEmail().equalsIgnoreCase(dto.getEmail())) {
//                return new ResponseEntity<>("Driver with this email already exists.", HttpStatus.CONFLICT);
//            }
//            if (existing.getLicenseNumber().equals(dto.getLicenseNumber())) {
//                return new ResponseEntity<>("Driver with this license number already exists.", HttpStatus.CONFLICT);
//            }
//            if (existing.getVehicleId().equals(dto.getVehicleId())) {
//                return new ResponseEntity<>("Driver with this vehicle ID already exists.", HttpStatus.CONFLICT);
//            }
//        }
//
//        if (hasInternalOverlaps(dto.getAvailability().stream()
//                .map(a -> new AbstractMap.SimpleEntry<>(a.getAvailableFrom(), a.getAvailableTo()))
//                .collect(Collectors.toList()))) {
//            return new ResponseEntity<>("New availability dates provided in DTO have internal overlaps.", HttpStatus.BAD_REQUEST);
//        }
//
//        if (hasInternalOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(Collections.emptyList()).stream()
//                .map(u -> new AbstractMap.SimpleEntry<>(u.getUnavailableFrom(), u.getUnavailableTo()))
//                .collect(Collectors.toList()))) {
//            return new ResponseEntity<>("New unavailability dates provided in DTO have internal overlaps.", HttpStatus.BAD_REQUEST);
//        }
//
////        if (hasOverlapBetweenAvailabilityAndUnavailability(dto.getAvailability(), Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(Collections.emptyList()))) {
////            return new ResponseEntity<>("New availability and unavailability dates provided in DTO overlap.", HttpStatus.BAD_REQUEST);
////        }
//
//        Driver driver = mapDtoToEntity(dto);
//        driverRepo.save(driver);
//        return new ResponseEntity<>("Driver Added Successfully", HttpStatus.OK);
//    }
//
//
//    
//    @Override
//    public ResponseEntity<String> updateDriver(Long id, DriverDTO dto) {
//        Optional<Driver> optionalDriver = driverRepo.findById(id);
//        if (optionalDriver.isEmpty()) {
//            return new ResponseEntity<>("Driver not found", HttpStatus.NOT_FOUND);
//        }
//
//        Driver driver = optionalDriver.get();
//
//        if (dto.getPhoneNumber() != null && !dto.getPhoneNumber().equals(driver.getPhoneNumber())) {
//            Optional<Driver> driverWithSamePhone = driverRepo.findByPhoneNumber(dto.getPhoneNumber());
//            if (driverWithSamePhone.isPresent() && !driverWithSamePhone.get().getId().equals(id)) {
//                return new ResponseEntity<>("Phone number is already used by another driver.", HttpStatus.CONFLICT);
//            }
//        }
//
//        if (dto.getEmail() != null && !dto.getEmail().equalsIgnoreCase(driver.getEmail())) {
//            Optional<Driver> driverWithSameEmail = driverRepo.findByEmail(dto.getEmail());
//            if (driverWithSameEmail.isPresent() && !driverWithSameEmail.get().getId().equals(id)) {
//                return new ResponseEntity<>("Email is already used by another driver.", HttpStatus.CONFLICT);
//            }
//        }
//
//        if (dto.getLicenseNumber() != null && !dto.getLicenseNumber().equals(driver.getLicenseNumber())) {
//            Optional<Driver> driverWithSameLicense = driverRepo.findByLicenseNumber(dto.getLicenseNumber());
//            if (driverWithSameLicense.isPresent() && !driverWithSameLicense.get().getId().equals(id)) {
//                return new ResponseEntity<>("License number is already used by another driver.", HttpStatus.CONFLICT);
//            }
//        }
//
//        if (dto.getVehicleId() != null && !dto.getVehicleId().equals(driver.getVehicleId())) {
//            Optional<Driver> driverWithSameVehicle = driverRepo.findByVehicleId(dto.getVehicleId());
//            if (driverWithSameVehicle.isPresent() && !driverWithSameVehicle.get().getId().equals(id)) {
//                return new ResponseEntity<>("Vehicle ID is already assigned to another driver.", HttpStatus.CONFLICT);
//            }
//        }
//
//        driver.setFirstName(dto.getFirstName());
//        driver.setLastName(dto.getLastName());
//        driver.setPhoneNumber(dto.getPhoneNumber());
//        driver.setEmail(dto.getEmail());
//        driver.setCity(dto.getCity());
//        driver.setState(dto.getState());
//        driver.setLicenseNumber(dto.getLicenseNumber());
//        driver.setLicenseExpiryDate(dto.getLicenseExpiryDate());
//        driver.setLicenseType(dto.getLicenseType());
//        driver.setVehicleId(dto.getVehicleId());
//        driver.setJoiningDate(dto.getJoiningDate());
//        driver.setActive(dto.isActive());
//
//        if (hasInternalOverlaps(dto.getAvailability().stream()
//                .map(a -> new AbstractMap.SimpleEntry<>(a.getAvailableFrom(), a.getAvailableTo()))
//                .collect(Collectors.toList()))) {
//            return new ResponseEntity<>("Updated availability dates provided in DTO have internal overlaps.", HttpStatus.BAD_REQUEST);
//        }
//
//        if (hasInternalOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(Collections.emptyList()).stream()
//                .map(u -> new AbstractMap.SimpleEntry<>(u.getUnavailableFrom(), u.getUnavailableTo()))
//                .collect(Collectors.toList()))) {
//            return new ResponseEntity<>("Updated unavailability dates provided in DTO have internal overlaps.", HttpStatus.BAD_REQUEST);
//        }
//
////        if (hasOverlapBetweenAvailabilityAndUnavailability(dto.getAvailability(), Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(Collections.emptyList()))) {
////            return new ResponseEntity<>("Updated availability and unavailability dates provided in DTO overlap.", HttpStatus.BAD_REQUEST);
////        }
//        if (driver.getDriverAvailabilities() != null) {
//            availabilityRepo.deleteAll(driver.getDriverAvailabilities());
//        }
//        driver.setDriverAvailabilities(new ArrayList<>());
//        List<DriverAvailability> newAvailabilities = dto.getAvailability().stream().map(range -> {
//            DriverAvailability availability = new DriverAvailability();
//            availability.setAvailableFrom(range.getAvailableFrom());
//            availability.setAvailableTo(range.getAvailableTo());
//            availability.setDriver(driver);
//            return availability;
//        }).collect(Collectors.toList());
//        driver.getDriverAvailabilities().addAll(newAvailabilities);
//
//        if (driver.getDriverUnavailabilities() != null) {
//            unavailabilityRepo.deleteAll(driver.getDriverUnavailabilities());
//        }
//        driver.setDriverUnavailabilities(new ArrayList<>());
//        List<DriverUnavailability> newUnavailabilities = Optional.ofNullable(dto.getUnavailabilityDTOs())
//                .orElse(Collections.emptyList())
//                .stream()
//                .map(u -> {
//                    DriverUnavailability du = new DriverUnavailability();
//                    du.setUnavailableFrom(u.getUnavailableFrom());
//                    du.setUnavailableTo(u.getUnavailableTo());
//                    du.setDriver(driver);
//                    return du;
//                }).collect(Collectors.toList());
//        driver.getDriverUnavailabilities().addAll(newUnavailabilities);
//
//        driverRepo.save(driver);
//        return new ResponseEntity<>("Driver Updated Successfully", HttpStatus.OK);
//    }
//    
//    
//    @Override
//    public ResponseEntity<String> deleteDriver(Long id) {
//        if (!driverRepo.existsById(id)) {
//            return new ResponseEntity<>("Driver not found", HttpStatus.NOT_FOUND);
//        }
//        driverRepo.deleteById(id);
//        return new ResponseEntity<>("Driver Deleted Successfully", HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<Driver> getDriverById(Long id) {
//        return driverRepo.findById(id)
//                .map(driver -> new ResponseEntity<>(driver, HttpStatus.OK))
//                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
//    }
//
//    @Override
//    public ResponseEntity<List<Driver>> getAllDrivers() {
//        return new ResponseEntity<>(driverRepo.findAll(), HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<List<Driver>> getDriverByName(String name) {
//        List<Driver> drivers = driverRepo.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
//        return new ResponseEntity<>(drivers, HttpStatus.OK);
//    }
//
//    
//    @Override
//    public ResponseEntity<List<Driver>> getDriversByAvailableDateRange(String from, String to) {
//        LocalDate start = LocalDate.parse(from);
//        LocalDate end = LocalDate.parse(to);
//
//        Specification<Driver> spec = (root, query, cb) -> {
//       
//            Join<Driver, DriverAvailability> availJoin = root.join("driverAvailabilities", JoinType.INNER);
//            return cb.and(
//                cb.lessThanOrEqualTo(availJoin.get("availableFrom"), end), 
//                cb.greaterThanOrEqualTo(availJoin.get("availableTo"), start) 
//            );
//        };
//        List<Driver> drivers = driverRepo.findAll(spec);
//        return new ResponseEntity<>(drivers, HttpStatus.OK);
//    }
//
//    @Override
//    public ResponseEntity<List<Driver>> getDriversUnavailableOn(String date) {
//        LocalDate target = LocalDate.parse(date);
//
//        Specification<Driver> spec = (root, query, cb) -> {
//            Join<Driver, DriverUnavailability> unavailJoin = root.join("driverUnavailabilities", JoinType.INNER);
//            return cb.and(
//                cb.lessThanOrEqualTo(unavailJoin.get("unavailableFrom"), target),
//                cb.greaterThanOrEqualTo(unavailJoin.get("unavailableTo"), target)
//            );
//        };
//        List<Driver> drivers = driverRepo.findAll(spec);
//        return new ResponseEntity<>(drivers, HttpStatus.OK);
//    }
//
//   
//    private Driver mapDtoToEntity(DriverDTO dto) {
//        Driver driver = new Driver();
//        driver.setFirstName(dto.getFirstName());
//        driver.setLastName(dto.getLastName());
//        driver.setPhoneNumber(dto.getPhoneNumber());
//        driver.setEmail(dto.getEmail());
//        driver.setCity(dto.getCity());
//        driver.setState(dto.getState());
//        driver.setLicenseNumber(dto.getLicenseNumber());
//        driver.setLicenseExpiryDate(dto.getLicenseExpiryDate());
//        driver.setLicenseType(dto.getLicenseType());
//        driver.setVehicleId(dto.getVehicleId());
//        driver.setJoiningDate(dto.getJoiningDate());
//        driver.setActive(dto.isActive());
//
// 
//        List<DriverAvailability> availabilities = dto.getAvailability().stream().map(range -> {
//            DriverAvailability availability = new DriverAvailability();
//            availability.setAvailableFrom(range.getAvailableFrom());
//            availability.setAvailableTo(range.getAvailableTo());
//            availability.setDriver(driver);
//            return availability;
//        }).collect(Collectors.toList());
//        driver.setDriverAvailabilities(availabilities);
//
//        List<DriverUnavailability> unavailabilities = Optional.ofNullable(dto.getUnavailabilityDTOs())
//                .orElse(Collections.emptyList())
//                .stream()
//                .map(u -> {
//                    DriverUnavailability du = new DriverUnavailability();
//                    du.setUnavailableFrom(u.getUnavailableFrom());
//                    du.setUnavailableTo(u.getUnavailableTo());
//                    du.setDriver(driver);
//                    return du;
//                }).collect(Collectors.toList());
//        driver.setDriverUnavailabilities(unavailabilities);
//
//        return driver;
//    }
//    
//    @Override
//    public ResponseEntity<Map<String, Object>> getDrivers(
//            int page, int size, String sortBy, String direction,
//            String name, String city, String state, String licenseType,
//            Boolean active, String availableOn, String unavailableOn,
//            String joiningDate, String licenseExpiryDate, Long vehicleId
//    ) {
//        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
//        Pageable pageable = PageRequest.of(page, size, sort);
//
//        Specification<Driver> spec = (root, query, cb) -> {
//            List<Predicate> predicates = new ArrayList<>();
//
//            if (name != null && !name.isEmpty()) {
//                Predicate firstNameLike = cb.like(cb.lower(root.get("firstName")), "%" + name.toLowerCase() + "%");
//                Predicate lastNameLike = cb.like(cb.lower(root.get("lastName")), "%" + name.toLowerCase() + "%");
//                predicates.add(cb.or(firstNameLike, lastNameLike));
//            }
//
//            if (city != null && !city.isEmpty()) {
//                predicates.add(cb.like(cb.lower(root.get("city")), "%" + city.toLowerCase() + "%"));
//            }
//
//            if (state != null && !state.isEmpty()) {
//                predicates.add(cb.equal(cb.lower(root.get("state")), state.toLowerCase()));
//            }
//
//            if (licenseType != null && !licenseType.isEmpty()) {
//                predicates.add(cb.equal(cb.lower(root.get("licenseType")), licenseType.toLowerCase()));
//            }
//
//            if (active != null) {
//                predicates.add(cb.equal(root.get("isActive"), active));
//            }
//
//            if (vehicleId != null) {
//                predicates.add(cb.equal(root.get("vehicleId"), vehicleId));
//            }
//
//            if (joiningDate != null && !joiningDate.isEmpty()) {
//                LocalDate join = LocalDate.parse(joiningDate);
//                predicates.add(cb.equal(root.get("joiningDate"), join));
//            }
//
//            if (licenseExpiryDate != null && !licenseExpiryDate.isEmpty()) {
//                LocalDate expiry = LocalDate.parse(licenseExpiryDate);
//                predicates.add(cb.equal(root.get("licenseExpiryDate"), expiry));
//            }
//
//           
//            if (availableOn != null && !availableOn.isEmpty()) {
//                LocalDate date = LocalDate.parse(availableOn);
//                jakarta.persistence.criteria.Subquery<Long> subquery = query.subquery(Long.class);
//                jakarta.persistence.criteria.Root<Driver> subRoot = subquery.from(Driver.class);
//                Join<Driver, DriverAvailability> subAvailJoin = subRoot.join("driverAvailabilities");
//                subquery.select(subRoot.get("id"))
//                        .where(cb.and(
//                                cb.equal(subRoot.get("id"), root.get("id")),
//                                cb.lessThanOrEqualTo(subAvailJoin.get("availableFrom"), date),
//                                cb.greaterThanOrEqualTo(subAvailJoin.get("availableTo"), date)
//                        ));
//                predicates.add(cb.exists(subquery));
//            }
//
//            if (unavailableOn != null && !unavailableOn.isEmpty()) {
//                LocalDate date = LocalDate.parse(unavailableOn);
//                jakarta.persistence.criteria.Subquery<Long> subquery = query.subquery(Long.class);
//                jakarta.persistence.criteria.Root<Driver> subRoot = subquery.from(Driver.class);
//                Join<Driver, DriverUnavailability> subUnavailJoin = subRoot.join("driverUnavailabilities");
//                subquery.select(subRoot.get("id"))
//                        .where(cb.and(
//                                cb.equal(subRoot.get("id"), root.get("id")),
//                                cb.lessThanOrEqualTo(subUnavailJoin.get("unavailableFrom"), date),
//                                cb.greaterThanOrEqualTo(subUnavailJoin.get("unavailableTo"), date)
//                        ));
//                predicates.add(cb.exists(subquery));
//            }
//
//            return cb.and(predicates.toArray(new Predicate[0]));
//        };
//
//        Page<Driver> driverPage = driverRepo.findAll(spec, pageable);
//
//        Map<String, Object> response = new HashMap<>();
//        response.put("drivers", driverPage.getContent());
//        response.put("currentPage", driverPage.getNumber());
//        response.put("totalItems", driverPage.getTotalElements());
//        response.put("totalPages", driverPage.getTotalPages());
//
//        return new ResponseEntity<>(response, HttpStatus.OK);
//    }
//    
//    @Override
//    public ResponseEntity<List<LocalDate>> getAllUniqueAvailableDates() {
//       
//        List<DriverAvailability> allAvailabilities = availabilityRepo.findAll();
//        Set<LocalDate> uniqueDates = new TreeSet<>();
//        for (DriverAvailability availability : allAvailabilities) {
//            LocalDate start = availability.getAvailableFrom();
//            LocalDate end = availability.getAvailableTo();
//
//            while (!start.isAfter(end)) {
//                uniqueDates.add(start);
//                start = start.plusDays(1);
//            }
//        }
//
//        return ResponseEntity.ok(new ArrayList<>(uniqueDates));
//    }
//
//    private boolean hasInternalOverlaps(List<Map.Entry<LocalDate, LocalDate>> ranges) {
//        for (int i = 0; i < ranges.size(); i++) {
//            for (int j = i + 1; j < ranges.size(); j++) {
//                LocalDate from1 = ranges.get(i).getKey();
//                LocalDate to1 = ranges.get(i).getValue();
//                LocalDate from2 = ranges.get(j).getKey();
//                LocalDate to2 = ranges.get(j).getValue();
//                
//                if (!to1.isBefore(from2) && !from1.isAfter(to2)) {
//                    return true;
//                }
//            }
//        }
//        return false;
//    }
//
//    
////    private boolean hasOverlapBetweenAvailabilityAndUnavailability(List<AvailabilityDTO> availabilities, List<UnavailabilityDTO> unavailabilities) {
////        for (AvailabilityDTO availability : availabilities) {
////            for (UnavailabilityDTO unavailability : unavailabilities) {
////                LocalDate availFrom = availability.getAvailableFrom();
////                LocalDate availTo = availability.getAvailableTo();
////                LocalDate unavailFrom = unavailability.getUnavailableFrom();
////                LocalDate unavailTo = unavailability.getUnavailableTo();
////
////                if (!unavailTo.isBefore(availFrom) && !unavailFrom.isAfter(availTo)) {
////                    return true;
////                }
////            }
////        }
////        return false;
////    }
//
////    
//    public ResponseEntity<String> addUnavailability(Long id, UnavailabilityDTO dto) {
//        Optional<Driver> driverOpt = driverRepo.findById(id);
//        if (driverOpt.isEmpty()) {
//            return new ResponseEntity<>("Driver not found", HttpStatus.NOT_FOUND);
//        }
//
//        Driver driver = driverOpt.get();
//
//        for (DriverUnavailability existing : driver.getDriverUnavailabilities()) {
//            if (!existing.getUnavailableTo().isBefore(dto.getUnavailableFrom()) &&
//                !existing.getUnavailableFrom().isAfter(dto.getUnavailableTo())) {
//                return new ResponseEntity<>("Overlap with existing unavailability", HttpStatus.BAD_REQUEST);
//            }
//        }
//
//        DriverUnavailability newUnavail = new DriverUnavailability();
//        newUnavail.setUnavailableFrom(dto.getUnavailableFrom());
//        newUnavail.setUnavailableTo(dto.getUnavailableTo());
//        newUnavail.setDriver(driver);
//        driver.getDriverUnavailabilities().add(newUnavail);
//
//        driverRepo.save(driver); 
//        return new ResponseEntity<>("Unavailability added successfully", HttpStatus.OK);
//    }
//    
//    @Override
//    public ResponseEntity<List<LocalDate>> getAvailableDatesForDriver(Long driverId) {
//        Optional<Driver> driverOpt = driverRepo.findById(driverId);
//        if (driverOpt.isEmpty()) {
//            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
//        }
//
//        Driver driver = driverOpt.get();
//        Set<LocalDate> dates = new TreeSet<>();
//
//        for (DriverAvailability availability : driver.getDriverAvailabilities()) {
//            LocalDate start = availability.getAvailableFrom();
//            LocalDate end = availability.getAvailableTo();
//
//            while (!start.isAfter(end)) {
//                dates.add(start);
//                start = start.plusDays(1);
//            }
//        }
//
//        return ResponseEntity.ok(new ArrayList<>(dates));
//    }
//
//    @Override
//    public ResponseEntity<List<LocalDate>> getActualAvailableDatesForDriver(Long driverId) {
//        Optional<Driver> driverOpt = driverRepo.findById(driverId);
//        if (driverOpt.isEmpty()) {
//            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
//        }
//
//        Driver driver = driverOpt.get();
//        Set<LocalDate> availableDates = new TreeSet<>();
//
//        // Step 1: Add all dates from availability ranges
//        for (DriverAvailability availability : driver.getDriverAvailabilities()) {
//            LocalDate start = availability.getAvailableFrom();
//            LocalDate end = availability.getAvailableTo();
//            while (!start.isAfter(end)) {
//                availableDates.add(start);
//                start = start.plusDays(1);
//            }
//        }
//
//        for (DriverUnavailability unavailability : driver.getDriverUnavailabilities()) {
//            LocalDate start = unavailability.getUnavailableFrom();
//            LocalDate end = unavailability.getUnavailableTo();
//            while (!start.isAfter(end)) {
//                availableDates.remove(start);
//                start = start.plusDays(1);
//            }
//        }
//
//        return ResponseEntity.ok(new ArrayList<>(availableDates));
//    }
//
//
//}

package com.rental.serviceimpl;

import com.rental.dto.DriverDTO;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UnavailabilityDTO;
import com.rental.dto.ResponseBuilder;
import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import com.rental.entity.DriverUnavailability;
import com.rental.repository.DriverAvailabilityRepository;
import com.rental.repository.DriverRepository;
import com.rental.repository.DriverUnavailabilityRepository;
import com.rental.service.DriverService;
import jakarta.persistence.criteria.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DriverServiceImpl implements DriverService {

    @Autowired private DriverRepository driverRepo;
    @Autowired private DriverAvailabilityRepository availabilityRepo;
    @Autowired private DriverUnavailabilityRepository unavailabilityRepo;

    /* ═══════════════════════ CREATE ═══════════════════════ */

    @Override
    public ResponseEntity<SuccessResponse> addDriver(DriverDTO dto, HttpServletRequest request) {

        List<Driver> duplicates = driverRepo
                .findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
                        dto.getPhoneNumber(), dto.getEmail(),
                        dto.getLicenseNumber(), dto.getVehicleId());

        for (Driver d : duplicates) {
            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this phone number already exists.", null, request);
            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this email already exists.", null, request);
            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this license number already exists.", null, request);
            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this vehicle ID already exists.", null, request);
        }

        if (hasInternalOverlaps(dto.getAvailability().stream()
                                   .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
                                   .toList())
            ||
            hasInternalOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs())
                                        .orElse(List.of())
                                        .stream()
                                        .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
                                        .toList()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Availability or unavailability dates overlap.", null, request);

        Driver saved = driverRepo.save(mapDtoToEntity(dto));
        return ResponseBuilder.build(HttpStatus.CREATED,
                "Driver added successfully", saved, request);
    }

    /* ═══════════════════════ UPDATE ═══════════════════════ */

    @Override
    public ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto, HttpServletRequest request) {

        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Driver not found"));

        List<Driver> duplicates = driverRepo
                .findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
                        dto.getPhoneNumber(), dto.getEmail(),
                        dto.getLicenseNumber(), dto.getVehicleId());

        for (Driver d : duplicates) {
            if (d.getId().equals(id)) continue;          // ignore self
            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Phone number already in use.", null, request);
            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Email already in use.", null, request);
            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "License number already in use.", null, request);
            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
                return ResponseBuilder.build(HttpStatus.CONFLICT, "Vehicle ID already in use.", null, request);
        }

        if (hasInternalOverlaps(dto.getAvailability().stream()
                                   .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
                                   .toList())
            ||
            hasInternalOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs())
                                        .orElse(List.of())
                                        .stream()
                                        .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
                                        .toList()))
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated availability or unavailability dates overlap.", null, request);

        mapDtoOntoEntity(dto, driver);
        Driver updated = driverRepo.save(driver);
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver updated successfully", updated, request);
    }

    /* ═══════════════════════ DELETE ═══════════════════════ */

    @Override
    public ResponseEntity<SuccessResponse> deleteDriver(Long id, HttpServletRequest request) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Driver not found"));
        driverRepo.delete(driver);
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver deleted successfully", null, request);
    }

    /* ═══════════════════════ SIMPLE GETs ═══════════════════════ */

    @Override
    public ResponseEntity<SuccessResponse> getDriverById(Long id, HttpServletRequest request) {
        return driverRepo.findById(id)
                .map(d -> ResponseBuilder.build(HttpStatus.OK,
                         "Driver retrieved successfully", d, request))
                .orElse(ResponseBuilder.build(HttpStatus.NOT_FOUND,
                         "Driver not found", null, request));
    }

    @Override
    public ResponseEntity<SuccessResponse> getAllDrivers(HttpServletRequest request) {
        return ResponseBuilder.build(HttpStatus.OK,
                "All drivers retrieved", driverRepo.findAll(), request);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriverByName(String name, HttpServletRequest request) {
        List<Driver> list = driverRepo
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers retrieved by name", list, request);
    }

    /* ════════════ Availability / Unavailability lookups ════════════ */

    @Override
    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(
            String from, String to, HttpServletRequest request) {

        LocalDate start = LocalDate.parse(from);
        LocalDate end   = LocalDate.parse(to);

        Specification<Driver> spec = (root, q, cb) -> {
            Join<Driver, DriverAvailability> j = root.join("driverAvailabilities");
            return cb.and(cb.lessThanOrEqualTo(j.get("availableFrom"), end),
                          cb.greaterThanOrEqualTo(j.get("availableTo"), start));
        };

        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers available in range", driverRepo.findAll(spec), request);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(
            String date, HttpServletRequest request) {

        LocalDate target = LocalDate.parse(date);

        Specification<Driver> spec = (root, q, cb) -> {
            Join<Driver, DriverUnavailability> j = root.join("driverUnavailabilities");
            return cb.and(cb.lessThanOrEqualTo(j.get("unavailableFrom"), target),
                          cb.greaterThanOrEqualTo(j.get("unavailableTo"), target));
        };

        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers unavailable on date", driverRepo.findAll(spec), request);
    }

    /* ═════════════════ Pagination Search ═════════════════ */

    @Override
    public ResponseEntity<SuccessResponse> getDrivers(
            int page, int size, String sortBy, String direction,
            String name, String city, String state, String licenseType,
            Boolean active, String availableOn, String unavailableOn,
            String joiningDate, String licenseExpiryDate, Long vehicleId,
            HttpServletRequest request) {

        Pageable pageable = PageRequest.of(
                page, size,
                "desc".equalsIgnoreCase(direction)
                        ? Sort.by(sortBy).descending()
                        : Sort.by(sortBy).ascending());

        Specification<Driver> spec = buildSearchSpec(name, city, state, licenseType,
                                                     active, vehicleId, availableOn,
                                                     unavailableOn, joiningDate, licenseExpiryDate);

        Page<Driver> pg = driverRepo.findAll(spec, pageable);

        Map<String,Object> data = Map.of(
                "drivers", pg.getContent(),
                "currentPage", pg.getNumber(),
                "totalItems", pg.getTotalElements(),
                "totalPages", pg.getTotalPages());

        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers retrieved with pagination", data, request);
    }

    /* ═════════════════ Calendar Helpers ═════════════════ */

    @Override
    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates(HttpServletRequest request) {
        Set<LocalDate> set = new TreeSet<>();
        for (DriverAvailability av : availabilityRepo.findAll())
            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1))
                set.add(d);
        return ResponseBuilder.build(HttpStatus.OK,
                "Unique available dates retrieved", new ArrayList<>(set), request);
    }

    @Override
    public ResponseEntity<SuccessResponse> addUnavailability(
            Long id, UnavailabilityDTO dto, HttpServletRequest request) {

        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Driver not found"));

        for (DriverUnavailability ex : driver.getDriverUnavailabilities()) {
            if (!ex.getUnavailableTo().isBefore(dto.getUnavailableFrom())
                    && !ex.getUnavailableFrom().isAfter(dto.getUnavailableTo()))
                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                        "Overlap with existing unavailability", null, request);
        }

        DriverUnavailability un = new DriverUnavailability();
        un.setUnavailableFrom(dto.getUnavailableFrom());
        un.setUnavailableTo(dto.getUnavailableTo());
        un.setDriver(driver);
        driver.getDriverUnavailabilities().add(un);

        return ResponseBuilder.build(HttpStatus.OK,
                "Unavailability added", driverRepo.save(driver), request);
    }

    @Override
    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id, HttpServletRequest request) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Driver not found"));
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver available dates retrieved",
                collectDates(driver, false), request);
    }

    @Override
    public ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id, HttpServletRequest request) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Driver not found"));
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver actual available dates retrieved",
                collectDates(driver, true), request);
    }

    /* ═════════════════ Helper logic ═════════════════ */

    private boolean hasInternalOverlaps(List<Map.Entry<LocalDate, LocalDate>> ranges) {
        for (int i = 0; i < ranges.size(); i++)
            for (int j = i + 1; j < ranges.size(); j++)
                if (!ranges.get(i).getValue().isBefore(ranges.get(j).getKey())
                    && !ranges.get(i).getKey().isAfter(ranges.get(j).getValue()))
                    return true;
        return false;
    }

    private Driver mapDtoToEntity(DriverDTO dto) {
        Driver d = new Driver();
        mapDtoOntoEntity(dto, d);
        return d;
    }

    private void mapDtoOntoEntity(DriverDTO dto, Driver d) {

        // ── scalar fields ──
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

        // ── replace availabilities ──
        if (d.getDriverAvailabilities() != null) {
            availabilityRepo.deleteAll(d.getDriverAvailabilities());
            d.getDriverAvailabilities().clear();
        }
        List<DriverAvailability> avs = dto.getAvailability().stream().map(a -> {
            DriverAvailability av = new DriverAvailability();
            av.setAvailableFrom(a.getAvailableFrom());
            av.setAvailableTo(a.getAvailableTo());
            av.setDriver(d);
            return av;
        }).toList();
        d.setDriverAvailabilities(avs);

        // ── replace unavailabilities ──
        if (d.getDriverUnavailabilities() != null) {
            unavailabilityRepo.deleteAll(d.getDriverUnavailabilities());
            d.getDriverUnavailabilities().clear();
        }
        List<DriverUnavailability> uns = Optional.ofNullable(dto.getUnavailabilityDTOs())
                .orElse(List.of())
                .stream()
                .map(u -> {
                    DriverUnavailability du = new DriverUnavailability();
                    du.setUnavailableFrom(u.getUnavailableFrom());
                    du.setUnavailableTo(u.getUnavailableTo());
                    du.setDriver(d);
                    return du;
                }).toList();
        d.setDriverUnavailabilities(uns);
    }

    private Set<LocalDate> collectDates(Driver driver, boolean subtractUnavail) {
        Set<LocalDate> set = new TreeSet<>();
        for (DriverAvailability av : driver.getDriverAvailabilities())
            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1))
                set.add(d);
        if (subtractUnavail)
            for (DriverUnavailability un : driver.getDriverUnavailabilities())
                for (LocalDate d = un.getUnavailableFrom(); !d.isAfter(un.getUnavailableTo()); d = d.plusDays(1))
                    set.remove(d);
        return set;
    }

    /* ── Search spec and sub‑query helpers ─────────────────────────── */

    private Specification<Driver> buildSearchSpec(String name, String city, String state, String licenseType,
                                                  Boolean active, Long vehicleId,
                                                  String availableOn, String unavailableOn,
                                                  String joiningDate, String licenseExpiryDate) {

        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();

            if (name != null && !name.isBlank())
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), "%"+name.toLowerCase()+"%"),
                        cb.like(cb.lower(root.get("lastName")),  "%"+name.toLowerCase()+"%")
                ));
            if (city != null && !city.isBlank())
                ps.add(cb.like(cb.lower(root.get("city")), "%"+city.toLowerCase()+"%"));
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

    /**
     * EXISTS sub‑query helper used in buildSearchSpec.
     */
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

        String fromField = avail ? "availableFrom"   : "unavailableFrom";
        String toField   = avail ? "availableTo"     : "unavailableTo";

        sq.select(sr.get("id")).where(cb.and(
                cb.equal(sr.get("id"), root.get("id")),
                cb.lessThanOrEqualTo(join.get(fromField), date),
                cb.greaterThanOrEqualTo(join.get(toField), date)
        ));

        return cb.exists(sq);
    }
}
