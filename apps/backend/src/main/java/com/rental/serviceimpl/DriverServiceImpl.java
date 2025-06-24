package com.rental.serviceimpl;


import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import com.rental.entity.DriverUnavailability;
import com.rental.repository.DriverRepository;
import com.rental.repository.DriverUnavailabilityRepository;
import com.rental.repository.DriverAvailabilityRepository;
import com.rental.service.DriverService;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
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
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DriverServiceImpl implements DriverService {

    @Autowired
    DriverRepository driverRepo;

    @Autowired
    DriverAvailabilityRepository availabilityRepo;
    
    @Autowired
    DriverUnavailabilityRepository unavailabilityRepo;
    
   

    @Override
    public ResponseEntity<String> addDriver(DriverDTO dto) {
        Driver driver = mapDtoToEntity(dto);
        driverRepo.save(driver);
        return new ResponseEntity<>("Driver Added Successfully", HttpStatus.OK);
    }

    @Override
    public ResponseEntity<String> updateDriver(Long id, DriverDTO dto) {
        Optional<Driver> optional = driverRepo.findById(id);
        if (optional.isEmpty()) {
            return new ResponseEntity<>("Driver not found", HttpStatus.NOT_FOUND);
        }

        Driver driver = optional.get();
        driver.setFirstName(dto.getFirstName());
        driver.setLastName(dto.getLastName());
        driver.setPhoneNumber(dto.getPhoneNumber());
        driver.setEmail(dto.getEmail());
        driver.setCity(dto.getCity());
        driver.setState(dto.getState());
        driver.setLicenseNumber(dto.getLicenseNumber());
        driver.setLicenseExpiryDate(dto.getLicenseExpiryDate());
        driver.setLicenseType(dto.getLicenseType());
        driver.setVehicleId(dto.getVehicleId());
        driver.setJoiningDate(dto.getJoiningDate());
        driver.setActive(dto.isActive());

        List<DriverAvailability> availabilities = dto.getAvailability().stream().map(range -> {
            DriverAvailability availability = new DriverAvailability();
            availability.setAvailableFrom(range.getAvailableFrom());
            availability.setAvailableTo(range.getAvailableTo());
            availability.setDriver(driver);
            return availability;
        }).collect(Collectors.toList());
        driver.setDriverAvailabilities(availabilities);

        List<DriverUnavailability> unavailabilities = Optional.ofNullable(dto.getUnavailabilityDTOs())
                .orElse(Collections.emptyList())
                .stream()
                .map(u -> {
                    DriverUnavailability du = new DriverUnavailability();
                    du.setUnavailableFrom(u.getUnavailableFrom());
                    du.setUnavailableTo(u.getUnavailableTo());
                    du.setDriver(driver);
                    return du;
                }).collect(Collectors.toList());
        driver.setDriverUnavailabilities(unavailabilities);

        driverRepo.save(driver);
        return new ResponseEntity<>("Driver Updated Successfully", HttpStatus.OK);
    }

    @Override
    public ResponseEntity<String> deleteDriver(Long id) {
        if (!driverRepo.existsById(id)) {
            return new ResponseEntity<>("Driver not found", HttpStatus.NOT_FOUND);
        }
        driverRepo.deleteById(id);
        return new ResponseEntity<>("Driver Deleted Successfully", HttpStatus.OK);
    }

    @Override
    public ResponseEntity<Driver> getDriverById(Long id) {
        return driverRepo.findById(id)
                .map(driver -> new ResponseEntity<>(driver, HttpStatus.OK))
                .orElseGet(() -> new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @Override
    public ResponseEntity<List<Driver>> getAllDrivers() {
        return new ResponseEntity<>(driverRepo.findAll(), HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<Driver>> getDriverByName(String name) {
        List<Driver> drivers = driverRepo.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
        return new ResponseEntity<>(drivers, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<Driver>> getDriversByAvailableDateRange(String from, String to) {
        LocalDate start = LocalDate.parse(from);
        LocalDate end = LocalDate.parse(to);

        List<Driver> drivers = driverRepo.findAll().stream()
                .filter(driver -> driver.getDriverAvailabilities().stream()
                        .anyMatch(a -> !a.getAvailableFrom().isAfter(end) && !a.getAvailableTo().isBefore(start)))
                .collect(Collectors.toList());

        return new ResponseEntity<>(drivers, HttpStatus.OK);
    }

    @Override
    public ResponseEntity<List<Driver>> getDriversUnavailableOn(String date) {
        LocalDate target = LocalDate.parse(date);

        List<Driver> drivers = driverRepo.findAll().stream()
                .filter(driver -> driver.getDriverAvailabilities().stream()
                        .noneMatch(a -> !a.getAvailableFrom().isAfter(target) && !a.getAvailableTo().isBefore(target)))
                .collect(Collectors.toList());

        return new ResponseEntity<>(drivers, HttpStatus.OK);
    }

    private Driver mapDtoToEntity(DriverDTO dto) {
        Driver driver = new Driver();
        driver.setFirstName(dto.getFirstName());
        driver.setLastName(dto.getLastName());
        driver.setPhoneNumber(dto.getPhoneNumber());
        driver.setEmail(dto.getEmail());
        driver.setCity(dto.getCity());
        driver.setState(dto.getState());
        driver.setLicenseNumber(dto.getLicenseNumber());
        driver.setLicenseExpiryDate(dto.getLicenseExpiryDate());
        driver.setLicenseType(dto.getLicenseType());
        driver.setVehicleId(dto.getVehicleId());
        driver.setJoiningDate(dto.getJoiningDate());
        driver.setActive(dto.isActive());

        List<DriverAvailability> availabilities = dto.getAvailability().stream().map(range -> {
            DriverAvailability availability = new DriverAvailability();
            availability.setAvailableFrom(range.getAvailableFrom());
            availability.setAvailableTo(range.getAvailableTo());
            availability.setDriver(driver);
            return availability;
        }).collect(Collectors.toList());
        driver.setDriverAvailabilities(availabilities);

        List<DriverUnavailability> unavailabilities = Optional.ofNullable(dto.getUnavailabilityDTOs())
                .orElse(Collections.emptyList())
                .stream()
                .map(u -> {
                    DriverUnavailability du = new DriverUnavailability();
                    du.setUnavailableFrom(u.getUnavailableFrom());
                    du.setUnavailableTo(u.getUnavailableTo());
                    du.setDriver(driver);
                    return du;
                }).collect(Collectors.toList());
        driver.setDriverUnavailabilities(unavailabilities);

        return driver;
    }
    
    @Override
    public ResponseEntity<Map<String, Object>> getDrivers(
            int page, int size, String sortBy, String direction,
            String name, String city, String state, String licenseType,
            Boolean active, String availableOn, String unavailableOn,
            String joiningDate, String licenseExpiryDate, Long vehicleId
    ) {
        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Specification<Driver> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (name != null && !name.isEmpty()) {
                Predicate firstNameLike = cb.like(cb.lower(root.get("firstName")), "%" + name.toLowerCase() + "%");
                Predicate lastNameLike = cb.like(cb.lower(root.get("lastName")), "%" + name.toLowerCase() + "%");
                predicates.add(cb.or(firstNameLike, lastNameLike));
            }

            if (city != null && !city.isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("city")), "%" + city.toLowerCase() + "%"));
            }

            if (state != null && !state.isEmpty()) {
                predicates.add(cb.equal(cb.lower(root.get("state")), state.toLowerCase()));
            }

            if (licenseType != null && !licenseType.isEmpty()) {
                predicates.add(cb.equal(cb.lower(root.get("licenseType")), licenseType.toLowerCase()));
            }

            if (active != null) {
                predicates.add(cb.equal(root.get("isActive"), active));
            }

            if (vehicleId != null) {
                predicates.add(cb.equal(root.get("vehicleId"), vehicleId));
            }

            if (joiningDate != null && !joiningDate.isEmpty()) {
                LocalDate join = LocalDate.parse(joiningDate);
                predicates.add(cb.equal(root.get("joiningDate"), join));
            }

            if (licenseExpiryDate != null && !licenseExpiryDate.isEmpty()) {
                LocalDate expiry = LocalDate.parse(licenseExpiryDate);
                predicates.add(cb.equal(root.get("licenseExpiryDate"), expiry));
            }

            if (availableOn != null && !availableOn.isEmpty()) {
                LocalDate date = LocalDate.parse(availableOn);
                Join<Object, Object> availJoin = root.join("driverAvailabilities", JoinType.LEFT);
                predicates.add(cb.and(
                        cb.lessThanOrEqualTo(availJoin.get("availableFrom"), date),
                        cb.greaterThanOrEqualTo(availJoin.get("availableTo"), date)
                ));
                query.distinct(true);
            }

            if (unavailableOn != null && !unavailableOn.isEmpty()) {
                LocalDate date = LocalDate.parse(unavailableOn);
                Join<Object, Object> unavailJoin = root.join("driverUnavailabilities", JoinType.LEFT);
                predicates.add(cb.and(
                        cb.lessThanOrEqualTo(unavailJoin.get("unavailableFrom"), date),
                        cb.greaterThanOrEqualTo(unavailJoin.get("unavailableTo"), date)
                ));
                query.distinct(true);
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Driver> driverPage = driverRepo.findAll(spec, pageable);

        Map<String, Object> response = new HashMap<>();
        response.put("drivers", driverPage.getContent());
        response.put("currentPage", driverPage.getNumber());
        response.put("totalItems", driverPage.getTotalElements());
        response.put("totalPages", driverPage.getTotalPages());

        return new ResponseEntity<>(response, HttpStatus.OK);
    }
    
  

    @Override
    public ResponseEntity<List<LocalDate>> getAllUniqueAvailableDates() {
        List<Driver> drivers = driverRepo.findAll();
        Set<LocalDate> uniqueDates = new TreeSet<>();

        for (Driver driver : drivers) {
            if (driver.getDriverAvailabilities() != null) {
                for (DriverAvailability availability : driver.getDriverAvailabilities()) {
                    LocalDate start = availability.getAvailableFrom();
                    LocalDate end = availability.getAvailableTo();

                    while (!start.isAfter(end)) {
                        uniqueDates.add(start);
                        start = start.plusDays(1);
                    }
                }
            }
        }

        return ResponseEntity.ok(new ArrayList<>(uniqueDates));
    }

    

}

