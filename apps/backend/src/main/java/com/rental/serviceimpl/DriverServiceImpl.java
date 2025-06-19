package com.rental.serviceimpl;

import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import com.rental.entity.DriverUnavailability;
import com.rental.repository.DriverRepository;
import com.rental.repository.DriverUnavailabilityRepository;
import com.rental.repository.DriverAvailabilityRepository;
import com.rental.service.DriverService;
import org.springframework.beans.factory.annotation.Autowired;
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
}

