package com.rental.serviceimpl;

import com.rental.dto.DriverDTO;
import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import com.rental.repository.DriverRepository;
import com.rental.repository.DriverAvailabilityRepository;
import com.rental.repository.DeliveryRepository;
import com.rental.service.DriverService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class DriverServiceImpl implements DriverService {

	@Autowired
    DriverRepository driverRepository;
	
	@Autowired
    DriverAvailabilityRepository availabilityRepository;
	
	@Autowired
    DeliveryRepository deliveryRepository;

    @Override
    public DriverDTO createDriver(DriverDTO dto) {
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
        driver.setCreatedAt(LocalDate.now());
        driver.setUpdatedAt(LocalDate.now());

        Driver savedDriver = driverRepository.save(driver);

        for (DriverDTO.AvailabilityRange range : dto.getAvailability()) {
            DriverAvailability availability = new DriverAvailability();
            availability.setDriver(savedDriver);
            availability.setAvailableFrom(range.getAvailableFrom());
            availability.setAvailableTo(range.getAvailableTo());
            availabilityRepository.save(availability);
        }

        return dto;
    }

    @Override
    public List<LocalDate> getMergedAvailableDates() {
        List<DriverAvailability> all = availabilityRepository.findAll();
        TreeSet<LocalDate> dates = new TreeSet<>();
        for (DriverAvailability d : all) {
            LocalDate from = d.getAvailableFrom();
            LocalDate to = d.getAvailableTo();
            while (!from.isAfter(to)) {
                dates.add(from);
                from = from.plusDays(1);
            }
        }
        return new ArrayList<>(dates);
    }

    @Override
    public Map<Long, String> getDriverStatuses(LocalDate date) {
        Map<Long, String> statuses = new HashMap<>();
        List<Driver> drivers = driverRepository.findAll();

        for (Driver driver : drivers) {
            boolean available = availabilityRepository.existsByDriverIdAndAvailableFromLessThanEqualAndAvailableToGreaterThanEqual(
                driver.getId(), date, date);
            boolean delivering = deliveryRepository.existsByDriverIdAndDeliveryDate(driver.getId(), date);

            if (delivering) {
                statuses.put(driver.getId(), "Currently delivering");
            } else if (available) {
                statuses.put(driver.getId(), "Available");
            } else {
                statuses.put(driver.getId(), "Not available");
            }
        }

        return statuses;
    }
}
