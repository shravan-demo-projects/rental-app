//package com.rental.serviceimpl;
//
//import com.rental.dto.DriverDTO;
//import com.rental.dto.SuccessResponse;
//import com.rental.dto.UnavailabilityDTO;
//import com.rental.dto.ResponseBuilder;
//import com.rental.entity.Driver;
//import com.rental.entity.DriverAvailability;
//import com.rental.entity.DriverUnavailability;
//import com.rental.repository.DriverAvailabilityRepository;
//import com.rental.repository.DriverRepository;
//import com.rental.repository.DriverUnavailabilityRepository;
//import com.rental.service.DriverService;
//import jakarta.persistence.criteria.*;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.domain.*;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//
//import java.time.LocalDate;
//import java.util.*;
//
//@Service
//public class DriverServiceImpl implements DriverService {
//
//    @Autowired 
//    private DriverRepository driverRepo;
//    
//    @Autowired 
//    private DriverAvailabilityRepository availabilityRepo;
//    
//    @Autowired
//    private DriverUnavailabilityRepository unavailabilityRepo;
//
//    @Override
//    public ResponseEntity<SuccessResponse> addDriver(DriverDTO dto) {
//
//        List<Driver> duplicates = driverRepo
//                .findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                        dto.getPhoneNumber(), dto.getEmail(),
//                        dto.getLicenseNumber(), dto.getVehicleId());
//
//        for (Driver d : duplicates) {
//            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT,
//                        "Driver with this phone number already exists.", null);
//            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT,
//                        "Driver with this email already exists.", null);
//            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT,
//                        "Driver with this license number already exists.", null);
//            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
//                return ResponseBuilder.build(HttpStatus.CONFLICT,
//                        "Driver with this vehicle ID already exists.", null);
//        }
//
//        if (hasInternalOverlaps(dto.getAvailability().stream()
//                                   .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
//                                   .toList())
//            ||
//            hasInternalOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs())
//                                        .orElse(List.of())
//                                        .stream()
//                                        .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
//                                        .toList()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Availability or unavailability dates overlap.", null);
//
//        Driver saved = driverRepo.save(mapDtoToEntity(dto));
//        return ResponseBuilder.build(HttpStatus.CREATED,
//                "Driver added successfully", saved);
//    }
//
//
//    @Override
//    public ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto) {
//
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Driver not found"));
//
//        List<Driver> duplicates = driverRepo
//                .findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
//                        dto.getPhoneNumber(), dto.getEmail(),
//                        dto.getLicenseNumber(), dto.getVehicleId());
//
//        for (Driver d : duplicates) {
//            if (d.getId().equals(id)) continue;          // ignore self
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
//        if (hasInternalOverlaps(dto.getAvailability().stream()
//                                   .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
//                                   .toList())
//            ||
//            hasInternalOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs())
//                                        .orElse(List.of())
//                                        .stream()
//                                        .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
//                                        .toList()))
//            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                    "Updated availability or unavailability dates overlap.", null);
//
//        mapDtoOntoEntity(dto, driver);
//        Driver updated = driverRepo.save(driver);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Driver updated successfully", updated);
//    }
//
//
//    @Override
//    public ResponseEntity<SuccessResponse> deleteDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Driver not found"));
//        driverRepo.delete(driver);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Driver deleted successfully", null);
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverById(Long id) {
//        return driverRepo.findById(id)
//                .map(d -> ResponseBuilder.build(HttpStatus.OK,
//                         "Driver retrieved successfully", d))
//                .orElse(ResponseBuilder.build(HttpStatus.NOT_FOUND,
//                         "Driver not found", null));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAllDrivers() {
//        return ResponseBuilder.build(HttpStatus.OK,
//                "All drivers retrieved", driverRepo.findAll());
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriverByName(String name) {
//        List<Driver> list = driverRepo
//                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Drivers retrieved by name", list);
//    }
//    @Override
//    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(
//            String from, String to) {
//
//        LocalDate start = LocalDate.parse(from);
//        LocalDate end   = LocalDate.parse(to);
//
//        Specification<Driver> spec = (root, q, cb) -> {
//            Join<Driver, DriverAvailability> j = root.join("driverAvailabilities");
//            return cb.and(cb.lessThanOrEqualTo(j.get("availableFrom"), end),
//                          cb.greaterThanOrEqualTo(j.get("availableTo"), start));
//        };
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Drivers available in range", driverRepo.findAll(spec));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(
//            String date) {
//
//        LocalDate target = LocalDate.parse(date);
//
//        Specification<Driver> spec = (root, q, cb) -> {
//            Join<Driver, DriverUnavailability> j = root.join("driverUnavailabilities");
//            return cb.and(cb.lessThanOrEqualTo(j.get("unavailableFrom"), target),
//                          cb.greaterThanOrEqualTo(j.get("unavailableTo"), target));
//        };
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Drivers unavailable on date", driverRepo.findAll(spec));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getDrivers(
//            int page, int size, String sortBy, String direction,
//            String name, String city, String state, String licenseType,
//            Boolean active, String availableOn, String unavailableOn,
//            String joiningDate, String licenseExpiryDate, Long vehicleId) {
//
//        Pageable pageable = PageRequest.of(
//                page, size,
//                "desc".equalsIgnoreCase(direction)
//                        ? Sort.by(sortBy).descending()
//                        : Sort.by(sortBy).ascending());
//
//        Specification<Driver> spec = buildSearchSpec(name, city, state, licenseType,
//                                                     active, vehicleId, availableOn,
//                                                     unavailableOn, joiningDate, licenseExpiryDate);
//
//        Page<Driver> pg = driverRepo.findAll(spec, pageable);
//
//        Map<String,Object> data = Map.of(
//                "drivers", pg.getContent(),
//                "currentPage", pg.getNumber(),
//                "totalItems", pg.getTotalElements(),
//                "totalPages", pg.getTotalPages());
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Drivers retrieved with pagination", data);
//    }
//    @Override
//    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : availabilityRepo.findAll())
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1))
//                set.add(d);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Unique available dates retrieved", new ArrayList<>(set));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> addUnavailability(
//            Long id, UnavailabilityDTO dto) {
//
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Driver not found"));
//
//        for (DriverUnavailability ex : driver.getDriverUnavailabilities()) {
//            if (!ex.getUnavailableTo().isBefore(dto.getUnavailableFrom())
//                    && !ex.getUnavailableFrom().isAfter(dto.getUnavailableTo()))
//                return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
//                        "Overlap with existing unavailability", null);
//        }
//
//        DriverUnavailability un = new DriverUnavailability();
//        un.setUnavailableFrom(dto.getUnavailableFrom());
//        un.setUnavailableTo(dto.getUnavailableTo());
//        un.setDriver(driver);
//        driver.getDriverUnavailabilities().add(un);
//
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Unavailability added", driverRepo.save(driver));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Driver not found"));
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Driver available dates retrieved",
//                collectDates(driver, false));
//    }
//
//    @Override
//    public ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id) {
//        Driver driver = driverRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Driver not found"));
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Driver actual available dates retrieved",
//                collectDates(driver, true));
//    }
//
//
//    private boolean hasInternalOverlaps(List<Map.Entry<LocalDate, LocalDate>> ranges) {
//        for (int i = 0; i < ranges.size(); i++)
//            for (int j = i + 1; j < ranges.size(); j++)
//                if (!ranges.get(i).getValue().isBefore(ranges.get(j).getKey())
//                    && !ranges.get(i).getKey().isAfter(ranges.get(j).getValue()))
//                    return true;
//        return false;
//    }
//
//    private Driver mapDtoToEntity(DriverDTO dto) {
//        Driver d = new Driver();
//        mapDtoOntoEntity(dto, d);
//        return d;
//    }
//
//    private void mapDtoOntoEntity(DriverDTO dto, Driver d) {
//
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
//        if (d.getDriverAvailabilities() != null) {
//            availabilityRepo.deleteAll(d.getDriverAvailabilities());
//            d.getDriverAvailabilities().clear();
//        }
//        List<DriverAvailability> avs = dto.getAvailability().stream().map(a -> {
//            DriverAvailability av = new DriverAvailability();
//            av.setAvailableFrom(a.getAvailableFrom());
//            av.setAvailableTo(a.getAvailableTo());
//            av.setDriver(d);
//            return av;
//        }).toList();
//        d.setDriverAvailabilities(avs);
//
//        if (d.getDriverUnavailabilities() != null) {
//            unavailabilityRepo.deleteAll(d.getDriverUnavailabilities());
//            d.getDriverUnavailabilities().clear();
//        }
//        List<DriverUnavailability> uns = Optional.ofNullable(dto.getUnavailabilityDTOs())
//                .orElse(List.of())
//                .stream()
//                .map(u -> {
//                    DriverUnavailability du = new DriverUnavailability();
//                    du.setUnavailableFrom(u.getUnavailableFrom());
//                    du.setUnavailableTo(u.getUnavailableTo());
//                    du.setDriver(d);
//                    return du;
//                }).toList();
//        d.setDriverUnavailabilities(uns);
//    }
//
//    private Set<LocalDate> collectDates(Driver driver, boolean subtractUnavail) {
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : driver.getDriverAvailabilities())
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1))
//                set.add(d);
//        if (subtractUnavail)
//            for (DriverUnavailability un : driver.getDriverUnavailabilities())
//                for (LocalDate d = un.getUnavailableFrom(); !d.isAfter(un.getUnavailableTo()); d = d.plusDays(1))
//                    set.remove(d);
//        return set;
//    }
//
//
//    private Specification<Driver> buildSearchSpec(String name, String city, String state, String licenseType,
//                                                  Boolean active, Long vehicleId,
//                                                  String availableOn, String unavailableOn,
//                                                  String joiningDate, String licenseExpiryDate) {
//
//        return (root, query, cb) -> {
//            List<Predicate> ps = new ArrayList<>();
//
//            if (name != null && !name.isBlank())
//                ps.add(cb.or(
//                        cb.like(cb.lower(root.get("firstName")), "%"+name.toLowerCase()+"%"),
//                        cb.like(cb.lower(root.get("lastName")),  "%"+name.toLowerCase()+"%")
//                ));
//            if (city != null && !city.isBlank())
//                ps.add(cb.like(cb.lower(root.get("city")), "%"+city.toLowerCase()+"%"));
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
//
//            return cb.and(ps.toArray(new Predicate[0]));
//        };
//    }
//
//    private Predicate dateExistsSubquery(CriteriaQuery<?> query,
//                                         Root<Driver> root,
//                                         CriteriaBuilder cb,
//                                         LocalDate date,
//                                         boolean avail) {
//
//        Subquery<Long> sq = query.subquery(Long.class);
//        Root<Driver> sr = sq.from(Driver.class);
//        Join<?, ?> join = avail
//                ? sr.join("driverAvailabilities", JoinType.INNER)
//                : sr.join("driverUnavailabilities", JoinType.INNER);
//
//        String fromField = avail ? "availableFrom"   : "unavailableFrom";
//        String toField   = avail ? "availableTo"     : "unavailableTo";
//
//        sq.select(sr.get("id")).where(cb.and(
//                cb.equal(sr.get("id"), root.get("id")),
//                cb.lessThanOrEqualTo(join.get(fromField), date),
//                cb.greaterThanOrEqualTo(join.get(toField), date)
//        ));
//
//        return cb.exists(sq);
//    }
//}

package com.rental.serviceimpl;

import com.rental.dto.AvailabilityDTO;
import com.rental.dto.DriverDTO;
import com.rental.dto.ErrorResponse;
import com.rental.dto.SuccessResponse;
import com.rental.dto.UnavailabilityDTO;
import com.rental.dto.ResponseBuilder;
import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import com.rental.entity.DriverUnavailability;
import com.rental.globalexception.DriverNotAvailableException;
import com.rental.globalexception.InvalidException;
import com.rental.globalexception.PaginationException;
import com.rental.repository.DriverAvailabilityRepository;
import com.rental.repository.DriverRepository;
import com.rental.service.DriverService;
import jakarta.persistence.criteria.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DriverServiceImpl implements DriverService {

    @Autowired
    private DriverRepository driverRepo;

    @Autowired
    private DriverAvailabilityRepository availabilityRepo;


    @Override
    public ResponseEntity<SuccessResponse> addDriver(DriverDTO dto) {

        List<Driver> duplicates = driverRepo
                .findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
                        dto.getPhoneNumber(), dto.getEmail(),
                        dto.getLicenseNumber(), dto.getVehicleId());

        for (Driver d : duplicates) {
            if (d.getPhoneNumber().equals(dto.getPhoneNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this phone number already exists.", null);
            if (d.getEmail().equalsIgnoreCase(dto.getEmail()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this email already exists.", null);
            if (d.getLicenseNumber().equals(dto.getLicenseNumber()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this license number already exists.", null);
            if (Objects.equals(d.getVehicleId(), dto.getVehicleId()))
                return ResponseBuilder.build(HttpStatus.CONFLICT,
                        "Driver with this vehicle ID already exists.", null);
        }

        if (hasDateOverlaps(dto.getAvailability().stream()
                               .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
                               .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Availability dates overlap internally.", null);
        }
        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs())
                                     .orElse(List.of())
                                     .stream()
                                     .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
                                     .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Unavailability dates overlap internally.", null);
        }

        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Availability times overlap for the same date range.", null);
        }

        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Unavailability times overlap for the same date range.", null);
        }


        Driver saved = driverRepo.save(mapDtoToEntity(dto));
        return ResponseBuilder.build(HttpStatus.CREATED,
                "Driver added successfully", saved);
    }


    @Override
    public ResponseEntity<SuccessResponse> updateDriver(Long id, DriverDTO dto) {

        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Driver not found"));

        List<Driver> duplicates = driverRepo
                .findByPhoneNumberOrEmailOrLicenseNumberOrVehicleId(
                        dto.getPhoneNumber(), dto.getEmail(),
                        dto.getLicenseNumber(), dto.getVehicleId());

        for (Driver d : duplicates) {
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

        if (hasDateOverlaps(dto.getAvailability().stream()
                               .map(a -> Map.entry(a.getAvailableFrom(), a.getAvailableTo()))
                               .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated availability dates overlap internally.", null);
        }
        if (hasDateOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs())
                                     .orElse(List.of())
                                     .stream()
                                     .map(u -> Map.entry(u.getUnavailableFrom(), u.getUnavailableTo()))
                                     .toList())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated unavailability dates overlap internally.", null);
        }

        // Validate time overlaps for general availability
        if (hasAvailabilityTimeOverlaps(dto.getAvailability())) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated availability times overlap for the same date range.", null);
        }

        // Validate time overlaps for unavailability
        if (hasUnavailabilityTimeOverlaps(Optional.ofNullable(dto.getUnavailabilityDTOs()).orElse(List.of()))) {
            return ResponseBuilder.build(HttpStatus.BAD_REQUEST,
                    "Updated unavailability times overlap for the same date range.", null);
        }


        mapDtoOntoEntity(dto, driver);
        Driver updated = driverRepo.save(driver);
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver updated successfully", updated);
    }


    @Override
    public ResponseEntity<SuccessResponse> deleteDriver(Long id) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
        driverRepo.delete(driver);
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver deleted successfully", null);
    }

//    @Override
//    public ResponseEntity<SuccessResponse> getDriverById(Long id) {
//        return driverRepo.findById(id)
//                .map(d -> ResponseBuilder.build(HttpStatus.OK,
//                             "Driver retrieved successfully", d))
//                .orElse(ResponseBuilder.build(HttpStatus.NOT_FOUND,
//                             "Driver not found", null));
//    }
    
    @Override
    public ResponseEntity<?> getDriverById(Long id) {
        Optional<Driver> optionalDriver = driverRepo.findById(id);
        
        if (optionalDriver.isEmpty()) {
            ErrorResponse error = new ErrorResponse(
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                "Driver not found with id: " + id
            );
            return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
        }

        return ResponseBuilder.build(HttpStatus.OK, "Driver fetched successfully", optionalDriver.get());
    }


//    @Override
//    public ResponseEntity<SuccessResponse> getAllDrivers() {
//        return ResponseBuilder.build(HttpStatus.OK,
//                "All drivers retrieved", driverRepo.findAll());
//    }
    
    @Override
    public ResponseEntity<?> getAllDrivers() {
        List<Driver> drivers = driverRepo.findAll();

        if (drivers.isEmpty()) {
            ErrorResponse error = new ErrorResponse(
                HttpStatus.NO_CONTENT.value(),
                HttpStatus.NO_CONTENT.getReasonPhrase(),
                "No drivers available"
            );
            return new ResponseEntity<>(error, HttpStatus.NO_CONTENT);
        }

        return ResponseBuilder.build(HttpStatus.OK, "Drivers fetched successfully", drivers);
    }


    @Override
    public ResponseEntity<SuccessResponse> getDriverByName(String name) {
        List<Driver> list = driverRepo
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
        if(list==null || list.isEmpty()) {
        	throw new DriverNotAvailableException("Driver not found with name: " + name);
        }
        
        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers retrieved by name", list);
    }
    
    
    @Override
    public ResponseEntity<SuccessResponse> getDriversByAvailableDateRange(
            String from, String to) {

        LocalDate start = LocalDate.parse(from);
        LocalDate end   = LocalDate.parse(to);

        Specification<Driver> spec = (root, q, cb) -> {
            Join<Driver, DriverAvailability> j = root.join("driverAvailabilities");
            return cb.and(cb.lessThanOrEqualTo(j.get("availableFrom"), end),
                          cb.greaterThanOrEqualTo(j.get("availableTo"), start));
        };
        
        List<Driver> list=driverRepo.findAll(spec);
        
        if (list.isEmpty()) {
            throw new DriverNotAvailableException("No drivers available between " + from + " and " + to);
        }

        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers available in range", list);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDriversUnavailableOn(
            String date) {

        LocalDate target = LocalDate.parse(date);

        Specification<Driver> spec = (root, q, cb) -> {
            Join<Driver, DriverUnavailability> j = root.join("driverUnavailabilities");
            return cb.and(cb.lessThanOrEqualTo(j.get("unavailableFrom"), target),
                          cb.greaterThanOrEqualTo(j.get("unavailableTo"), target));
        };
        
        List<Driver> list=driverRepo.findAll(spec);
        
        if (list.isEmpty()) {
            throw new DriverNotAvailableException("No drivers available on " +target);
        }

        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers unavailable on date",list);
    }

    @Override
    public ResponseEntity<SuccessResponse> getDrivers(
            int page, int size, String sortBy, String direction,
            String name, String city, String state, String licenseType,
            Boolean active, String availableOn, String unavailableOn,
            String joiningDate, String licenseExpiryDate, Long vehicleId) {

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
        
        if (data.isEmpty()) {
            throw new PaginationException("Drivers Not retrieved with pagination");
        }

        return ResponseBuilder.build(HttpStatus.OK,
                "Drivers retrieved with pagination", data);
    }
//    @Override
//    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
//        Set<LocalDate> set = new TreeSet<>();
//        for (DriverAvailability av : availabilityRepo.findAll())
//            for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo());
//            	d = d.plusDays(1))
//                set.add(d);
//        return ResponseBuilder.build(HttpStatus.OK,
//                "Unique available dates retrieved", new ArrayList<>(set));
//    }
    
    @Override
    public ResponseEntity<SuccessResponse> getAllUniqueAvailableDates() {
        try {
            Set<LocalDate> set = new TreeSet<>();
            List<DriverAvailability> allAvailabilities = availabilityRepo.findAll();

            if (allAvailabilities == null || allAvailabilities.isEmpty()) {
                throw new InvalidException("No driver availability records found.");
            }

            for (DriverAvailability av : allAvailabilities) {
                if (av.getAvailableFrom() == null || av.getAvailableTo() == null) {
                    throw new InvalidException("Invalid availability date range for a driver.");
                }

                for (LocalDate d = av.getAvailableFrom(); !d.isAfter(av.getAvailableTo()); d = d.plusDays(1)) {
                    set.add(d);
                }
            }

            return ResponseBuilder.build(HttpStatus.OK, "Unique available dates retrieved", new ArrayList<>(set));

        } catch (InvalidException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidException("Failed to retrieve available dates: " + e.getMessage());
        }
    }



    @Override
    public ResponseEntity<SuccessResponse> addUnavailability(
            Long id, UnavailabilityDTO dto) {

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

        return ResponseBuilder.build(HttpStatus.OK,
                "Unavailability added", driverRepo.save(driver));
    }

    @Override
    public ResponseEntity<SuccessResponse> getAvailableDatesForDriver(Long id) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
        
        if (driver==null) {
            throw new DriverNotAvailableException("Driver available dates Not retrieved");
        }

        
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver available dates retrieved",
                collectDates(driver, false));
    }

    @Override
    public ResponseEntity<SuccessResponse> getActualAvailableDatesForDriver(Long id) {
        Driver driver = driverRepo.findById(id)
                .orElseThrow(() -> new DriverNotAvailableException("Driver not found"));
        
        if (driver==null) {
            throw new DriverNotAvailableException("Driver actual available dates not retrieved");
        }

        
        return ResponseBuilder.build(HttpStatus.OK,
                "Driver actual available dates retrieved",
                collectDates(driver, true));
    }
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

    private boolean hasAvailabilityTimeOverlaps(List<AvailabilityDTO> availabilities) {
        Map<AbstractMap.SimpleEntry<LocalDate, LocalDate>, List<AvailabilityDTO>> groupedAvailabilities =
                availabilities.stream()
                        .collect(Collectors.groupingBy(
                                av -> new AbstractMap.SimpleEntry<>(av.getAvailableFrom(), av.getAvailableTo())
                        ));

        for (List<AvailabilityDTO> list : groupedAvailabilities.values()) {
            for (int i = 0; i < list.size(); i++) {
                for (int j = i + 1; j < list.size(); j++) {
                    AvailabilityDTO av1 = list.get(i);
                    AvailabilityDTO av2 = list.get(j);
                    if (doTimeRangesOverlap(av1.getStartTime(), av1.getEndTime(),
                                            av2.getStartTime(), av2.getEndTime())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean hasUnavailabilityTimeOverlaps(List<UnavailabilityDTO> unavailabilities) {
        Map<AbstractMap.SimpleEntry<LocalDate, LocalDate>, List<UnavailabilityDTO>> groupedUnavailabilities =
                unavailabilities.stream()
                        .collect(Collectors.groupingBy(
                                un -> new AbstractMap.SimpleEntry<>(un.getUnavailableFrom(), un.getUnavailableTo())
                        ));

        for (List<UnavailabilityDTO> list : groupedUnavailabilities.values()) {
            for (int i = 0; i < list.size(); i++) {
                for (int j = i + 1; j < list.size(); j++) {
                    UnavailabilityDTO un1 = list.get(i);
                    UnavailabilityDTO un2 = list.get(j);
                    if (un1.getUnavailableFromTime() != null && un1.getUnavailableToTime() != null &&
                        un2.getUnavailableFromTime() != null && un2.getUnavailableToTime() != null) {
                        if (doTimeRangesOverlap(un1.getUnavailableFromTime(), un1.getUnavailableToTime(),
                                                un2.getUnavailableFromTime(), un2.getUnavailableToTime())) {
                            return true;
                        }
                    } else if (un1.getUnavailableFromTime() == null && un2.getUnavailableFromTime() == null) {
                        return true;
                    }
                    else if ((un1.getUnavailableFromTime() == null && (un2.getUnavailableFromTime() != null || un2.getUnavailableToTime() != null)) ||
                             (un2.getUnavailableFromTime() == null && (un1.getUnavailableFromTime() != null || un1.getUnavailableToTime() != null))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean doTimeRangesOverlap(LocalTime start1, LocalTime end1, LocalTime start2, LocalTime end2) {
        if (start1 == null || end1 == null || start2 == null || end2 == null) {
            return true; 
        }
        return !end1.isBefore(start2) && !end2.isBefore(start1);
    }


    private Driver mapDtoToEntity(DriverDTO dto) {
        Driver d = new Driver();
        mapDtoOntoEntity(dto, d);
        return d;
    }

    private void mapDtoOntoEntity(DriverDTO dto, Driver d) {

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
        List<DriverAvailability> newAvailabilities = dto.getAvailability().stream().map(a -> {
            DriverAvailability av = new DriverAvailability();
            av.setAvailableFrom(a.getAvailableFrom());
            av.setAvailableTo(a.getAvailableTo());
            av.setStartTime(a.getStartTime());
            av.setEndTime(a.getEndTime());
            av.setDriver(d);
            return av;
        }).toList();
        d.getDriverAvailabilities().addAll(newAvailabilities);

        d.getDriverUnavailabilities().clear();
        List<DriverUnavailability> newUnavailabilities = Optional.ofNullable(dto.getUnavailabilityDTOs())
                .orElse(List.of())
                .stream()
                .map(u -> {
                    DriverUnavailability du = new DriverUnavailability();
                    du.setUnavailableFrom(u.getUnavailableFrom());
                    du.setUnavailableTo(u.getUnavailableTo());
                    du.setUnavailableFromTime(u.getUnavailableFromTime());
                    du.setUnavailableToTime(u.getUnavailableToTime());
                    du.setDriver(d);
                    return du;
                }).toList();
        d.getDriverUnavailabilities().addAll(newUnavailabilities);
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

        String fromField = avail ? "availableFrom"  : "unavailableFrom";
        String toField   = avail ? "availableTo"    : "unavailableTo";

        sq.select(sr.get("id")).where(cb.and(
                cb.equal(sr.get("id"), root.get("id")),
                cb.lessThanOrEqualTo(join.get(fromField), date),
                cb.greaterThanOrEqualTo(join.get(toField), date)
        ));

        return cb.exists(sq);
    }
}