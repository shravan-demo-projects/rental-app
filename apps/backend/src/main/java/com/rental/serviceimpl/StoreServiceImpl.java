//package com.rental.serviceimpl;


//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.globalexception.DuplicateStoreException;
//import com.rental.globalexception.GeoDataFetchException;
//import com.rental.globalexception.InvalidBusinessHoursException; 
//import com.rental.globalexception.InvalidLocationException;
//import com.rental.globalexception.StoreNotFoundException;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.service.GeoNamesClient;
//import com.rental.service.StoreService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.time.LocalTime; 
//import java.time.format.DateTimeParseException;
//import java.util.*;
//import java.util.function.Function;
//import java.util.stream.Collectors;
//
//@Service
//public class StoreServiceImpl implements StoreService {
//
//	@Autowired
//    private StoreLocationRepository storeRepo;
//    
//    @Autowired
//    private GeoNamesClient geoNamesClient;
//
//    private static final String US_COUNTRY_CODE = "US";
//
//    @Override
//    @Transactional
//    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) {
//            throw new InvalidLocationException("Only US-based store locations are allowed.");
//        }
//
//        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
//        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();
//
//        if (nameAddressExists || latLngExists) {
//            throw new DuplicateStoreException("A store with the same name/address or location already exists.");
//        }
//
//        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//        if (zipData.isEmpty()) {
//            throw new GeoDataFetchException("No ZIP codes found within " + radius + " miles of this store.");
//        }
//
//        StoreLocation store = new StoreLocation();
//        store.setName(dto.getName());
//        store.setAddress(dto.getAddress());
//        store.setLatitude(dto.getLatitude());
//        store.setLongitude(dto.getLongitude());
//        store.setRadius(radius);
//
//        List<StoreZipCode> zipEntities = zipData.stream().map(z -> {
//            StoreZipCode zip = new StoreZipCode();
//            zip.setZipCode(z.getZipCode());
//            zip.setCity(z.getCity());
//            zip.setState(z.getState());
//            zip.setStore(store);
//            return zip;
//        }).collect(Collectors.toList());
//        store.setDeliveryZipCodes(zipEntities);
//
//        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
//            validateBusinessHours(dto.getBusinessHours());
//            List<BusinessHour> hours = dto.getBusinessHours().stream().map(bhDto -> {
//                BusinessHour bh = new BusinessHour();
//                bh.setDay(bhDto.getDay());
//                bh.setOpenTime(bhDto.getOpenTime());
//                bh.setCloseTime(bhDto.getCloseTime());
//                bh.setStore(store);
//                return bh;
//            }).collect(Collectors.toList());
//            store.setBusinessHours(hours);
//        }
//
//        StoreLocation savedStore = storeRepo.save(store);
//        return savedStore.getId();
//    }
//
//    @Override
//    public List<StoreLocationDTO> getAllStores() {
//        return storeRepo.findAll().stream()
//                .map(this::mapToDto)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public StoreLocationDTO getStoreById(Long id) {
//        return storeRepo.findById(id)
//                .map(this::mapToDto)
//                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
//    }
//    
//    @Override
//    @Transactional
//    public void updateStore(Long id, StoreLocationDTO dto, Integer radius) {
//        StoreLocation existingStore = storeRepo.findById(id)
//                .orElseThrow(() -> new StoreNotFoundException("Store not found with ID: " + id));
//        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
//        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
//            throw new DuplicateStoreException("Another store with the same name and address already exists."); 
//        }
//
//        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
//        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
//            throw new DuplicateStoreException("Another store with the same location already exists.");
//        }
//
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !US_COUNTRY_CODE.equalsIgnoreCase(countryCode)) { 
//            throw new InvalidLocationException("Only US-based store locations are allowed.");
//        }
//
//        existingStore.setName(dto.getName());
//        existingStore.setAddress(dto.getAddress());
//        existingStore.setLatitude(dto.getLatitude());
//        existingStore.setLongitude(dto.getLongitude());
//
//        int effectiveRadius = (radius != null) ? radius : existingStore.getRadius();
//        existingStore.setRadius(effectiveRadius);
//
//        if (effectiveRadius > 0) {
//            List<GeoZipDataDTO> newZipDataFromGeoNames = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), effectiveRadius);
//            if (newZipDataFromGeoNames.isEmpty()) {
//                throw new GeoDataFetchException("No ZIP codes found within " + effectiveRadius + " miles of this store after update.");
//            }
//
//            Map<String, StoreZipCode> currentZipCodesMap = existingStore.getDeliveryZipCodes().stream()
//                .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));
//
//            Set<String> geoNamesZipCodes = newZipDataFromGeoNames.stream()
//                .map(GeoZipDataDTO::getZipCode)
//                .collect(Collectors.toSet());
//
//            existingStore.getDeliveryZipCodes().removeIf(existingZip -> !geoNamesZipCodes.contains(existingZip.getZipCode()));
//            
//            newZipDataFromGeoNames.forEach(geoZipDto -> {
//                if (!currentZipCodesMap.containsKey(geoZipDto.getZipCode())) {
//                    StoreZipCode newZipEntity = new StoreZipCode();
//                    newZipEntity.setZipCode(geoZipDto.getZipCode());
//                    newZipEntity.setCity(geoZipDto.getCity());
//                    newZipEntity.setState(geoZipDto.getState());
//                    newZipEntity.setStore(existingStore);
//                    existingStore.getDeliveryZipCodes().add(newZipEntity);
//                }
//            });
//        } else {
//            existingStore.getDeliveryZipCodes().clear();
//        }
//        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
//            validateBusinessHours(dto.getBusinessHours()); 
//            Set<String> newDays = dto.getBusinessHours().stream()
//                    .map(bhDto -> bhDto.getDay().toLowerCase())
//                    .collect(Collectors.toSet());
//
//            existingStore.getBusinessHours().removeIf(existingBh ->
//                    !newDays.contains(existingBh.getDay().toLowerCase())
//            );
//
//            Map<String, BusinessHour> existingHoursMap = existingStore.getBusinessHours().stream()
//                    .collect(Collectors.toMap(bh -> bh.getDay().toLowerCase(), bh -> bh));
//
//            dto.getBusinessHours().forEach(bhDto -> {
//                String dayLowerCase = bhDto.getDay().toLowerCase();
//                BusinessHour existingBh = existingHoursMap.get(dayLowerCase);
//
//                if (existingBh != null) {
//                    existingBh.setOpenTime(bhDto.getOpenTime());
//                    existingBh.setCloseTime(bhDto.getCloseTime());
//                } else {
//                    BusinessHour newBh = new BusinessHour();
//                    newBh.setDay(bhDto.getDay());
//                    newBh.setOpenTime(bhDto.getOpenTime());
//                    newBh.setCloseTime(bhDto.getCloseTime());
//                    newBh.setStore(existingStore);
//                    existingStore.getBusinessHours().add(newBh);
//                }
//            });
//        } else {
//            existingStore.getBusinessHours().clear();
//        }
//
//        storeRepo.save(existingStore);
//    }
//
//    @Override
//    @Transactional
//    public void deleteStore(Long id) {
//        if (!storeRepo.existsById(id)) {
//            throw new StoreNotFoundException("Store not found with ID: " + id); 
//        }
//        storeRepo.deleteById(id);
//    }
//
//    private StoreLocationDTO mapToDto(StoreLocation store) {
//        StoreLocationDTO dto = new StoreLocationDTO();
//        dto.setId(store.getId());
//        dto.setName(store.getName());
//        dto.setAddress(store.getAddress());
//        dto.setLatitude(store.getLatitude());
//        dto.setLongitude(store.getLongitude());
//        dto.setRadius(store.getRadius());
//
//        if (store.getDeliveryZipCodes() != null) {
//            List<StoreZipCodeDTO> zipList = store.getDeliveryZipCodes().stream().map(z -> {
//                StoreZipCodeDTO zipDto = new StoreZipCodeDTO();
//                zipDto.setZipCode(z.getZipCode());
//                zipDto.setCity(z.getCity());
//                zipDto.setState(z.getState());
//                return zipDto;
//            }).collect(Collectors.toList());
//            dto.setDeliveryZipCodes(zipList);
//        } else {
//            dto.setDeliveryZipCodes(Collections.emptyList());
//        }
//
//        if (store.getBusinessHours() != null) {
//            List<BusinessHourDTO> hourList = store.getBusinessHours().stream().map(bh -> {
//                BusinessHourDTO bhDto = new BusinessHourDTO();
//                bhDto.setDay(bh.getDay());
//                bhDto.setOpenTime(bh.getOpenTime());
//                bhDto.setCloseTime(bh.getCloseTime());
//                return bhDto;
//            }).collect(Collectors.toList());
//            dto.setBusinessHours(hourList);
//        } else {
//            dto.setBusinessHours(Collections.emptyList());
//        }
//
//        return dto;
//    }
//    
//    private void validateBusinessHours(List<BusinessHourDTO> hours) {
//        if (hours.size() != 7) {
//            throw new InvalidBusinessHoursException("Business hours must be provided for all 7 days.");
//        }
//
//        Set<String> requiredDays = new HashSet<>(Arrays.asList(
//            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
//        ));
//
//        Set<String> inputDays = new HashSet<>();
//        for (BusinessHourDTO bhDto : hours) {
//            String normalizedDay = capitalizeDay(bhDto.getDay());
//
//            // Check for duplicates
//            if (!inputDays.add(normalizedDay)) {
//                throw new InvalidBusinessHoursException("Duplicate day found in business hours: " + normalizedDay);
//            }
//
//            try {
//                LocalTime open = LocalTime.parse(bhDto.getOpenTime());
//                LocalTime close = LocalTime.parse(bhDto.getCloseTime());
//
//                if (open.isAfter(close) || open.equals(close)) {
//                    throw new InvalidBusinessHoursException("Open time must be before close time for day: " + normalizedDay +
//                            ". Open: " + bhDto.getOpenTime() + ", Close: " + bhDto.getCloseTime());
//                }
//            } catch (DateTimeParseException e) {
//                throw new InvalidBusinessHoursException("Invalid time format for day " + normalizedDay +
//                        ". Expected HH:MM. Error: " + e.getMessage());
//            }
//        }
//
//        if (!inputDays.containsAll(requiredDays)) {
//            requiredDays.removeAll(inputDays);
//            throw new InvalidBusinessHoursException("Missing business hours for: " + String.join(", ", requiredDays));
//        }
//    }
//
//    // Utility method to capitalize the first letter and lowercase the rest
//    private String capitalizeDay(String day) {
//        if (day == null || day.isEmpty()) return day;
//        return day.substring(0, 1).toUpperCase() + day.substring(1).toLowerCase();
//    }
//
//}
////    private void validateBusinessHours(List<BusinessHourDTO> hours) {
////        if (hours.size() != 7) {
////            throw new InvalidBusinessHoursException("Business hours must be provided for all 7 days.");
////        }
////        
////        Set<String> requiredDays = new HashSet<>(Arrays.asList(
////            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
////        ));
////
////        Set<String> inputDays = new HashSet<>();
////        for (BusinessHourDTO bhDto : hours) {
////            String dayLowerCase = bhDto.getDay().toLowerCase();
////            if (!inputDays.add(dayLowerCase)) { 
////                throw new InvalidBusinessHoursException("Duplicate day found in business hours: " + bhDto.getDay());
////            }
////            try {
////                LocalTime open = LocalTime.parse(bhDto.getOpenTime());
////                LocalTime close = LocalTime.parse(bhDto.getCloseTime());
////
////                if (open.isAfter(close) || open.equals(close)) {
////                    throw new InvalidBusinessHoursException("Open time must be before close time for day: " + bhDto.getDay() + ". Open: " + bhDto.getOpenTime() + ", Close: " + bhDto.getCloseTime());
////                }
////            } catch (DateTimeParseException e) {
////                throw new InvalidBusinessHoursException("Invalid time format for day " + bhDto.getDay() + ". Expected HH:MM. Error: " + e.getMessage());
////            }
////        }
////        
////        if (!inputDays.containsAll(requiredDays)) {
////            requiredDays.removeAll(inputDays);
////            throw new InvalidBusinessHoursException("Missing business hours for: " + String.join(", ", requiredDays));
////        }
////    }    
////}

//============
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
