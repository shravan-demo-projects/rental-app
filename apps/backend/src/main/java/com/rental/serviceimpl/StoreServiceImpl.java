package com.rental.serviceimpl;

import com.rental.dto.*;

import com.rental.entity.*;
import com.rental.globalexception.*;
import com.rental.repository.StoreLocationRepository;
import com.rental.service.GeoNamesClient;
import com.rental.service.StoreService;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class StoreServiceImpl implements StoreService {
	
	 private static final Logger log = LoggerFactory.getLogger(StoreServiceImpl.class);

    @Autowired
    private StoreLocationRepository storeRepo;

    @Autowired
    private GeoNamesClient geoNamesClient;

    private static final String US_COUNTRY_CODE = "US";

    @Override
    @Transactional
    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
        log.info("Adding new store with name: {}, address: {}", dto.getName(), dto.getAddress());
        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
            throw new InvalidLocationException("Only US-based store locations are allowed.");
        }

        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();

        if (nameAddressExists || latLngExists) {
            throw new DuplicateStoreException("A store with the same name/address or location already exists.");
        }

        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
        if (zipData.isEmpty()) {
            throw new GeoDataFetchException("No ZIP codes found within " + radius + " miles of this store.");
        }

        StoreLocation store = new StoreLocation();
        store.setName(dto.getName());
        store.setAddress(dto.getAddress());
        store.setLatitude(dto.getLatitude());
        store.setLongitude(dto.getLongitude());
        store.setRadius(radius);

        List<StoreZipCode> zipEntities = zipData.stream().map(z -> {
            StoreZipCode zip = new StoreZipCode();
            zip.setZipCode(z.getZipCode());
            zip.setCity(z.getCity());
            zip.setState(z.getState());
            zip.setStore(store);
            return zip;
        }).collect(Collectors.toList());
        store.setDeliveryZipCodes(zipEntities);

        validateBusinessHours(dto.getBusinessHours());
        List<BusinessHour> hours = dto.getBusinessHours().stream().map(bhDto -> {
            BusinessHour bh = new BusinessHour();
            bh.setDay(capitalizeDay(bhDto.getDay()));
            bh.setOpenTime(bhDto.getOpenTime());
            bh.setCloseTime(bhDto.getCloseTime());
            bh.setStore(store);
            return bh;
        }).collect(Collectors.toList());
        store.setBusinessHours(hours);

        StoreLocation savedStore = storeRepo.save(store);
        log.info("Store saved successfully with ID: {}", savedStore.getId());
        return savedStore.getId();
    }

    @Override
    public List<StoreLocationDTO> getAllStores() {
        return storeRepo.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Override
    public StoreLocationDTO getStoreById(Long id) {
        return storeRepo.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
    }

    @Override
    @Transactional
    public Long updateStore(Long id, StoreLocationDTO dto, Integer radius) {
        log.info("Updating store with ID: {}", id);
        StoreLocation existingStore = storeRepo.findById(id)
                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));

        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
            throw new DuplicateStoreException("Another store with the same name and address already exists.");
        }

        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
            throw new DuplicateStoreException("Another store with the same location already exists.");
        }

        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
            throw new InvalidLocationException("Only US-based store locations are allowed.");
        }

        existingStore.setName(dto.getName());
        existingStore.setAddress(dto.getAddress());
        existingStore.setLatitude(dto.getLatitude());
        existingStore.setLongitude(dto.getLongitude());

        int effectiveRadius = (radius != null) ? radius : existingStore.getRadius();
        existingStore.setRadius(effectiveRadius);

        if (effectiveRadius > 0) {
            List<GeoZipDataDTO> newZipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), effectiveRadius);
            if (newZipData.isEmpty()) {
                throw new GeoDataFetchException("No ZIP codes found within " + effectiveRadius + " miles.");
            }

            Map<String, StoreZipCode> existingZipMap = existingStore.getDeliveryZipCodes().stream()
                    .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));

            Set<String> geoZipCodes = newZipData.stream().map(GeoZipDataDTO::getZipCode).collect(Collectors.toSet());
            existingStore.getDeliveryZipCodes().removeIf(zip -> !geoZipCodes.contains(zip.getZipCode()));

            newZipData.forEach(zipDto -> {
                if (!existingZipMap.containsKey(zipDto.getZipCode())) {
                    StoreZipCode zip = new StoreZipCode();
                    zip.setZipCode(zipDto.getZipCode());
                    zip.setCity(zipDto.getCity());
                    zip.setState(zipDto.getState());
                    zip.setStore(existingStore);
                    existingStore.getDeliveryZipCodes().add(zip);
                }
            });
        } else {
            existingStore.getDeliveryZipCodes().clear();
        }

        validateBusinessHours(dto.getBusinessHours());

        Map<String, BusinessHour> existingHours = existingStore.getBusinessHours().stream()
                .collect(Collectors.toMap(bh -> bh.getDay().toLowerCase(), bh -> bh));

        existingStore.getBusinessHours().clear();
        for (BusinessHourDTO bhDto : dto.getBusinessHours()) {
            BusinessHour bh = existingHours.getOrDefault(bhDto.getDay().toLowerCase(), new BusinessHour());
            bh.setDay(capitalizeDay(bhDto.getDay()));
            bh.setOpenTime(bhDto.getOpenTime());
            bh.setCloseTime(bhDto.getCloseTime());
            bh.setStore(existingStore);
            existingStore.getBusinessHours().add(bh);
        }

       return storeRepo.save(existingStore).getId();
    }

    @Override
    @Transactional
    public void deleteStore(Long id) {
        if (!storeRepo.existsById(id)) {
            throw new StoreNotFoundException("Store not found with ID: " + id);
        }
        storeRepo.deleteById(id);
        log.info("Store deleted with ID: {}", id);
    }

    private StoreLocationDTO mapToDto(StoreLocation store) {
        StoreLocationDTO dto = new StoreLocationDTO();
        dto.setId(store.getId());
        dto.setName(store.getName());
        dto.setAddress(store.getAddress());
        dto.setLatitude(store.getLatitude());
        dto.setLongitude(store.getLongitude());
        dto.setRadius(store.getRadius());

        if (store.getDeliveryZipCodes() != null) {
            dto.setDeliveryZipCodes(store.getDeliveryZipCodes().stream().map(zip -> {
                StoreZipCodeDTO z = new StoreZipCodeDTO();
                z.setZipCode(zip.getZipCode());
                z.setCity(zip.getCity());
                z.setState(zip.getState());
                return z;
            }).collect(Collectors.toList()));
        }

        if (store.getBusinessHours() != null) {
            dto.setBusinessHours(store.getBusinessHours().stream().map(bh -> {
                BusinessHourDTO d = new BusinessHourDTO();
                d.setDay(bh.getDay());
                d.setOpenTime(bh.getOpenTime());
                d.setCloseTime(bh.getCloseTime());
                return d;
            }).collect(Collectors.toList()));
        }

        return dto;
    }

    private void validateBusinessHours(List<BusinessHourDTO> hours) {
        if (hours == null || hours.size() != 7) {
            throw new InvalidBusinessHoursException("Business hours must be provided for all 7 days.");
        }

        Set<String> requiredDays = new HashSet<>(Arrays.asList(
                "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
        ));

        Set<String> inputDays = new HashSet<>();
        for (BusinessHourDTO bhDto : hours) {
            String normalizedDay = capitalizeDay(bhDto.getDay());

            if (!inputDays.add(normalizedDay)) {
                throw new InvalidBusinessHoursException("Duplicate day found: " + normalizedDay);
            }

            String open = bhDto.getOpenTime();
            String close = bhDto.getCloseTime();

            if ((open == null || open.isBlank()) ^ (close == null || close.isBlank())) {
                throw new InvalidBusinessHoursException("Both open and close time must be provided or both must be blank for day: " + normalizedDay);
            }

            if ("00:00".equals(open) && "00:00".equals(close)) continue; // treat as closed

            try {
                LocalTime openTime = LocalTime.parse(open);
                LocalTime closeTime = LocalTime.parse(close);

                if (openTime.isAfter(closeTime) || openTime.equals(closeTime)) {
                    throw new InvalidBusinessHoursException("Open time must be before close time for day: " + normalizedDay);
                }
            } catch (DateTimeParseException e) {
                throw new InvalidBusinessHoursException("Invalid time format for day: " + normalizedDay);
            }
        }

        if (!inputDays.containsAll(requiredDays)) {
            requiredDays.removeAll(inputDays);
            throw new InvalidBusinessHoursException("Missing business hours for: " + String.join(", ", requiredDays));
        }
    }

    private String capitalizeDay(String day) {
        if (day == null || day.isBlank()) return day;
        return day.substring(0, 1).toUpperCase() + day.substring(1).toLowerCase();
    }
}
