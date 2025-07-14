//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.globalexception.DuplicateStoreException;
//import com.rental.globalexception.GeoDataFetchException;
//import com.rental.globalexception.InvalidLocationException;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.service.GeoNamesClient;
//import com.rental.service.StoreService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.*;
//import java.util.function.Function;
//import java.util.stream.Collectors;
//
//@Service
//public class StoreServiceImpl implements StoreService {
//
//    @Autowired
//    private StoreLocationRepository storeRepo;
//
//    @Autowired
//    private GeoNamesClient geoNamesClient;
//
//    @Override
//    @Transactional
//    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
////            throw new RuntimeException("Invalid location: Only US-based store locations are allowed.");
//        	 throw new InvalidLocationException("Only US-based store locations are allowed.");
//        }
//
//        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
//        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();
//
//        if (nameAddressExists || latLngExists) {
////            throw new RuntimeException("Duplicate store: A store with the same name/address or location already exists.");
//        	throw new DuplicateStoreException("A store with the same name/address or location already exists.");
//        }
//
//        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//        if (zipData.isEmpty()) {
////            throw new RuntimeException("No ZIP codes found within " + radius + " miles of this store.");
//        	throw new GeoDataFetchException("No ZIP codes found within " + radius + " miles of this store.");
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
//        	
//            validateBusinessHoursUniqueness(dto.getBusinessHours());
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
//                .orElseThrow(() -> new RuntimeException("Store not found with ID: " + id));
//    }
//    
//    @Override
//    @Transactional
//    public void updateStore(Long id, StoreLocationDTO dto, Integer radius) {
//        StoreLocation existingStore = storeRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Store not found with ID: " + id));
//
//        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
//        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
//            throw new RuntimeException("Duplicate store: Another store with the same name and address already exists.");
//        }
//
//        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
//        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
//            throw new RuntimeException("Duplicate store: Another store with the same location already exists.");
//        }
//
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
//            throw new RuntimeException("Invalid location: Only US-based store locations are allowed.");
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
//                throw new RuntimeException("No ZIP codes found within " + effectiveRadius + " miles of this store after update.");
//            }
//
//            Map<String, StoreZipCode> currentZipCodesMap = existingStore.getDeliveryZipCodes().stream()
//                .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));
//
//            Set<String> geoNamesZipCodes = newZipDataFromGeoNames.stream()
//                .map(GeoZipDataDTO::getZipCode)
//                .collect(Collectors.toSet());
//
//            Iterator<StoreZipCode> iterator = existingStore.getDeliveryZipCodes().iterator();
//            while (iterator.hasNext()) {
//                StoreZipCode existingZip = iterator.next();
//                if (!geoNamesZipCodes.contains(existingZip.getZipCode())) {
//                    iterator.remove(); 
//                }
//            }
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
//            validateBusinessHoursUniqueness(dto.getBusinessHours());
//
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
//            throw new RuntimeException("Store not found with ID: " + id);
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
//    
//    private void validateBusinessHoursUniqueness(List<BusinessHourDTO> hours) {
//        if (hours.size() != 7) {
//            throw new IllegalArgumentException("Business hours must be provided for all 7 days.");
//        }
//        Set<String> requiredDays = new HashSet<>(Arrays.asList(
//            "sunday", "monday", "tuesday", "wednesday", "thursday", "friday", "saturday"
//        ));
//
//        Set<String> inputDays = hours.stream()
//            .map(bh -> bh.getDay().toLowerCase())
//            .collect(Collectors.toSet());
//
//        if (!inputDays.containsAll(requiredDays)) {
//            requiredDays.removeAll(inputDays);
//            throw new IllegalArgumentException("Missing business hours for: " + String.join(", ", requiredDays));
//        }
//        if (inputDays.size() != 7) {
//            throw new IllegalArgumentException("Duplicate days found in business hours.");
//        }
//    }    
//
//}

//=======================

package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.globalexception.DuplicateStoreException;
import com.rental.globalexception.GeoDataFetchException;
import com.rental.globalexception.InvalidBusinessHoursException; 
import com.rental.globalexception.InvalidLocationException;
import com.rental.globalexception.StoreNotFoundException;
import com.rental.repository.StoreLocationRepository;
import com.rental.service.GeoNamesClient;
import com.rental.service.StoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime; 
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StoreServiceImpl implements StoreService {

	@Autowired
    private StoreLocationRepository storeRepo;
    
    @Autowired
    private GeoNamesClient geoNamesClient;

    private static final String US_COUNTRY_CODE = "US";

    @Override
    @Transactional
    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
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

        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
            validateBusinessHours(dto.getBusinessHours());
            List<BusinessHour> hours = dto.getBusinessHours().stream().map(bhDto -> {
                BusinessHour bh = new BusinessHour();
                bh.setDay(bhDto.getDay());
                bh.setOpenTime(bhDto.getOpenTime());
                bh.setCloseTime(bhDto.getCloseTime());
                bh.setStore(store);
                return bh;
            }).collect(Collectors.toList());
            store.setBusinessHours(hours);
        }

        StoreLocation savedStore = storeRepo.save(store);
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
    public void updateStore(Long id, StoreLocationDTO dto, Integer radius) {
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
            List<GeoZipDataDTO> newZipDataFromGeoNames = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), effectiveRadius);
            if (newZipDataFromGeoNames.isEmpty()) {
                throw new GeoDataFetchException("No ZIP codes found within " + effectiveRadius + " miles of this store after update.");
            }

            Map<String, StoreZipCode> currentZipCodesMap = existingStore.getDeliveryZipCodes().stream()
                .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));

            Set<String> geoNamesZipCodes = newZipDataFromGeoNames.stream()
                .map(GeoZipDataDTO::getZipCode)
                .collect(Collectors.toSet());

            existingStore.getDeliveryZipCodes().removeIf(existingZip -> !geoNamesZipCodes.contains(existingZip.getZipCode()));
            
            newZipDataFromGeoNames.forEach(geoZipDto -> {
                if (!currentZipCodesMap.containsKey(geoZipDto.getZipCode())) {
                    StoreZipCode newZipEntity = new StoreZipCode();
                    newZipEntity.setZipCode(geoZipDto.getZipCode());
                    newZipEntity.setCity(geoZipDto.getCity());
                    newZipEntity.setState(geoZipDto.getState());
                    newZipEntity.setStore(existingStore);
                    existingStore.getDeliveryZipCodes().add(newZipEntity);
                }
            });
        } else {
            existingStore.getDeliveryZipCodes().clear();
        }
        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
            validateBusinessHours(dto.getBusinessHours()); 
            Set<String> newDays = dto.getBusinessHours().stream()
                    .map(bhDto -> bhDto.getDay().toLowerCase())
                    .collect(Collectors.toSet());

            existingStore.getBusinessHours().removeIf(existingBh ->
                    !newDays.contains(existingBh.getDay().toLowerCase())
            );

            Map<String, BusinessHour> existingHoursMap = existingStore.getBusinessHours().stream()
                    .collect(Collectors.toMap(bh -> bh.getDay().toLowerCase(), bh -> bh));

            dto.getBusinessHours().forEach(bhDto -> {
                String dayLowerCase = bhDto.getDay().toLowerCase();
                BusinessHour existingBh = existingHoursMap.get(dayLowerCase);

                if (existingBh != null) {
                    existingBh.setOpenTime(bhDto.getOpenTime());
                    existingBh.setCloseTime(bhDto.getCloseTime());
                } else {
                    BusinessHour newBh = new BusinessHour();
                    newBh.setDay(bhDto.getDay());
                    newBh.setOpenTime(bhDto.getOpenTime());
                    newBh.setCloseTime(bhDto.getCloseTime());
                    newBh.setStore(existingStore);
                    existingStore.getBusinessHours().add(newBh);
                }
            });
        } else {
            existingStore.getBusinessHours().clear();
        }

        storeRepo.save(existingStore);
    }

    @Override
    @Transactional
    public void deleteStore(Long id) {
        if (!storeRepo.existsById(id)) {
            throw new StoreNotFoundException("Store not found with ID: " + id); 
        }
        storeRepo.deleteById(id);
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
            List<StoreZipCodeDTO> zipList = store.getDeliveryZipCodes().stream().map(z -> {
                StoreZipCodeDTO zipDto = new StoreZipCodeDTO();
                zipDto.setZipCode(z.getZipCode());
                zipDto.setCity(z.getCity());
                zipDto.setState(z.getState());
                return zipDto;
            }).collect(Collectors.toList());
            dto.setDeliveryZipCodes(zipList);
        } else {
            dto.setDeliveryZipCodes(Collections.emptyList());
        }

        if (store.getBusinessHours() != null) {
            List<BusinessHourDTO> hourList = store.getBusinessHours().stream().map(bh -> {
                BusinessHourDTO bhDto = new BusinessHourDTO();
                bhDto.setDay(bh.getDay());
                bhDto.setOpenTime(bh.getOpenTime());
                bhDto.setCloseTime(bh.getCloseTime());
                return bhDto;
            }).collect(Collectors.toList());
            dto.setBusinessHours(hourList);
        } else {
            dto.setBusinessHours(Collections.emptyList());
        }

        return dto;
    }
    
    private void validateBusinessHours(List<BusinessHourDTO> hours) {
        if (hours.size() != 7) {
            throw new InvalidBusinessHoursException("Business hours must be provided for all 7 days.");
        }
        
        Set<String> requiredDays = new HashSet<>(Arrays.asList(
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
        ));

        Set<String> inputDays = new HashSet<>();
        for (BusinessHourDTO bhDto : hours) {
            String dayLowerCase = bhDto.getDay().toLowerCase();
            if (!inputDays.add(dayLowerCase)) { 
                throw new InvalidBusinessHoursException("Duplicate day found in business hours: " + bhDto.getDay());
            }
            try {
                LocalTime open = LocalTime.parse(bhDto.getOpenTime());
                LocalTime close = LocalTime.parse(bhDto.getCloseTime());

                if (open.isAfter(close) || open.equals(close)) {
                    throw new InvalidBusinessHoursException("Open time must be before close time for day: " + bhDto.getDay() + ". Open: " + bhDto.getOpenTime() + ", Close: " + bhDto.getCloseTime());
                }
            } catch (DateTimeParseException e) {
                throw new InvalidBusinessHoursException("Invalid time format for day " + bhDto.getDay() + ". Expected HH:MM. Error: " + e.getMessage());
            }
        }
        
        if (!inputDays.containsAll(requiredDays)) {
            requiredDays.removeAll(inputDays);
            throw new InvalidBusinessHoursException("Missing business hours for: " + String.join(", ", requiredDays));
        }
    }    
}