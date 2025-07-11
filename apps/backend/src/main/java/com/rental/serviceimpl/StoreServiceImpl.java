//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.service.GeoNamesClient;
//import com.rental.service.StoreService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//
//import java.util.*;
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
//    public ResponseEntity<String> addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Invalid location: Only US-based store locations are allowed.");
//        }
//
//        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
//        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();
//
//        if (nameAddressExists || latLngExists) {
//            return ResponseEntity.status(HttpStatus.CONFLICT)
//                    .body("Duplicate store: A store with the same name/address or location already exists.");
//        }
//
//        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//        if (zipData.isEmpty()) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("No ZIP codes found within " + radius + " miles of this store.");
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
//        if (dto.getBusinessHours() != null) {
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
//        storeRepo.save(store);
//        return ResponseEntity.status(HttpStatus.CREATED)
//                .body("Store with auto-fetched zip codes and business hours added successfully");
//    }
//
//    @Override
//    public ResponseEntity<List<StoreLocationDTO>> getAllStores() {
//        List<StoreLocationDTO> stores = storeRepo.findAll().stream()
//                .map(this::mapToDto)
//                .collect(Collectors.toList());
//        return ResponseEntity.ok(stores);
//    }
//
//    @Override
//    public ResponseEntity<StoreLocationDTO> getStoreById(Long id) {
//        return storeRepo.findById(id)
//                .map(store -> ResponseEntity.ok(mapToDto(store)))
//                .orElseGet(() -> ResponseEntity.notFound().build());
//    }
//
//    @Override
//    public ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto, Integer radius) {
//        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
//        if (optionalStore.isEmpty()) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
//        }
//
//        StoreLocation existingStore = optionalStore.get();
//
//        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
//        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
//            return ResponseEntity.status(HttpStatus.CONFLICT)
//                    .body("Duplicate store: Another store with the same name and address already exists.");
//        }
//
//        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
//        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
//            return ResponseEntity.status(HttpStatus.CONFLICT)
//                    .body("Duplicate store: Another store with the same location already exists.");
//        }
//
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Invalid location: Only US-based store locations are allowed.");
//        }
//
//        existingStore.setName(dto.getName());
//        existingStore.setAddress(dto.getAddress());
//        existingStore.setLatitude(dto.getLatitude());
//        existingStore.setLongitude(dto.getLongitude());
//        existingStore.setRadius(radius);
//
//        existingStore.getDeliveryZipCodes().clear();
//        existingStore.getBusinessHours().clear();
//        storeRepo.saveAndFlush(existingStore);
//
//        if (radius != null && radius > 0) {
//            List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//            if (zipData.isEmpty()) {
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                        .body("No ZIP codes found within " + radius + " miles of this store.");
//            }
//
//            List<StoreZipCode> newZipList = zipData.stream().map(z -> {
//                StoreZipCode zip = new StoreZipCode();
//                zip.setZipCode(z.getZipCode());
//                zip.setCity(z.getCity());
//                zip.setState(z.getState());
//                zip.setStore(existingStore);
//                return zip;
//            }).collect(Collectors.toList());
//            existingStore.getDeliveryZipCodes().addAll(newZipList);
//        }
//
//        if (dto.getBusinessHours() != null) {
//            validateBusinessHoursUniqueness(dto.getBusinessHours());
//            List<BusinessHour> hourEntities = dto.getBusinessHours().stream().map(bhDto -> {
//                BusinessHour bh = new BusinessHour();
//                bh.setDay(bhDto.getDay());
//                bh.setOpenTime(bhDto.getOpenTime());
//                bh.setCloseTime(bhDto.getCloseTime());
//                bh.setStore(existingStore);
//                return bh;
//            }).collect(Collectors.toList());
//            existingStore.getBusinessHours().addAll(hourEntities);
//        }
//
//        storeRepo.save(existingStore);
//        return ResponseEntity.ok("Store updated successfully");
//    }
//
//    @Override
//    public ResponseEntity<String> deleteStore(Long id) {
//        if (!storeRepo.existsById(id)) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
//        }
//        storeRepo.deleteById(id);
//        return ResponseEntity.ok("Store deleted successfully");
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
//        List<StoreZipCodeDTO> zipList = store.getDeliveryZipCodes().stream().map(z -> {
//            StoreZipCodeDTO zipDto = new StoreZipCodeDTO();
//            zipDto.setZipCode(z.getZipCode());
//            zipDto.setCity(z.getCity());
//            zipDto.setState(z.getState());
//            return zipDto;
//        }).collect(Collectors.toList());
//        dto.setDeliveryZipCodes(zipList);
//
//        List<BusinessHourDTO> hourList = store.getBusinessHours().stream().map(bh -> {
//            BusinessHourDTO bhDto = new BusinessHourDTO();
//            bhDto.setDay(bh.getDay());
//            bhDto.setOpenTime(bh.getOpenTime());
//            bhDto.setCloseTime(bh.getCloseTime());
//            return bhDto;
//        }).collect(Collectors.toList());
//        dto.setBusinessHours(hourList);
//
//        return dto;
//    }
//
//    private void validateBusinessHoursUniqueness(List<BusinessHourDTO> hours) {
//        Set<String> seen = new HashSet<>();
//        for (BusinessHourDTO dto : hours) {
//            String day = dto.getDay().toLowerCase();
//            if (!seen.add(day)) {
//                throw new IllegalArgumentException("Duplicate business hour for day: " + dto.getDay());
//            }
//        }
//    }
//}

//
//package com.rental.serviceimpl;
//
//import com.rental.dto.*;
//import com.rental.entity.*;
//import com.rental.repository.StoreLocationRepository;
//import com.rental.repository.StoreZipCodeRepository;
//import com.rental.service.GeoNamesClient;
//import com.rental.service.StoreService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional; // Use Spring's Transactional
//
//import java.util.*;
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
//    @Autowired
//    private StoreZipCodeRepository zipRepo;
//
//
//    @Override
//    @Transactional 
//    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
//            throw new RuntimeException("Invalid location: Only US-based store locations are allowed."); 
//        }
//
//        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
//        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();
//
//        if (nameAddressExists || latLngExists) {
//            throw new RuntimeException("Duplicate store: A store with the same name/address or location already exists."); 
//        }
//
//        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//        if (zipData.isEmpty()) {
//            throw new RuntimeException("No ZIP codes found within " + radius + " miles of this store."); 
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
//        if (radius != null) {
//            existingStore.setRadius(radius);
//        } else {
//            
//             radius = existingStore.getRadius();
//        }
//
//        existingStore.getDeliveryZipCodes().clear();
//        existingStore.getBusinessHours().clear();
//
//        if (radius != null && radius > 0) { 
//            List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//            if (zipData.isEmpty()) {
//                throw new RuntimeException("No ZIP codes found within " + radius + " miles of this store after update.");
//            }
//
//            List<StoreZipCode> newZipList = zipData.stream().map(z -> {
//                StoreZipCode zip = new StoreZipCode();
//                zip.setZipCode(z.getZipCode());
//                zip.setCity(z.getCity());
//                zip.setState(z.getState());
//                zip.setStore(existingStore);
//                return zip;
//            }).collect(Collectors.toList());
//            existingStore.setDeliveryZipCodes(newZipList);
//        } else {
//        }
//
//        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
//            validateBusinessHoursUniqueness(dto.getBusinessHours());
//            List<BusinessHour> hourEntities = dto.getBusinessHours().stream().map(bhDto -> {
//                BusinessHour bh = new BusinessHour();
//                bh.setDay(bhDto.getDay());
//                bh.setOpenTime(bhDto.getOpenTime());
//                bh.setCloseTime(bhDto.getCloseTime());
//                bh.setStore(existingStore); 
//                return bh;
//            }).collect(Collectors.toList());
//            existingStore.setBusinessHours(hourEntities); 
//        } else {
//           
//        }
//
//        storeRepo.save(existingStore);
//    }
//
//   
//    
//    @Override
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
//    private void validateBusinessHoursUniqueness(List<BusinessHourDTO> hours) {
//        Set<String> seen = new HashSet<>();
//        for (BusinessHourDTO dto : hours) {
//            String day = dto.getDay().toLowerCase();
//            if (!seen.add(day)) {
//                throw new IllegalArgumentException("Duplicate business hour for day: " + dto.getDay());
//            }
//        }
//    }
//}

package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.repository.StoreLocationRepository;
import com.rental.service.GeoNamesClient;
import com.rental.service.StoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StoreServiceImpl implements StoreService {

    @Autowired
    private StoreLocationRepository storeRepo;

    @Autowired
    private GeoNamesClient geoNamesClient;

    @Override
    @Transactional
    public Long addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
            throw new RuntimeException("Invalid location: Only US-based store locations are allowed.");
        }

        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();

        if (nameAddressExists || latLngExists) {
            throw new RuntimeException("Duplicate store: A store with the same name/address or location already exists.");
        }

        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
        if (zipData.isEmpty()) {
            throw new RuntimeException("No ZIP codes found within " + radius + " miles of this store.");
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
            validateBusinessHoursUniqueness(dto.getBusinessHours());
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
                .orElseThrow(() -> new RuntimeException("Store not found with ID: " + id));
    }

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
//            Set<String> newZipCodesFromGeoNames = newZipDataFromGeoNames.stream()
//                                                    .map(GeoZipDataDTO::getZipCode)
//                                                    .collect(Collectors.toSet());
//
//            existingStore.getDeliveryZipCodes().removeIf(existingZip ->
//                !newZipCodesFromGeoNames.contains(existingZip.getZipCode())
//            );
//
//            Set<String> currentZipCodesInStore = existingStore.getDeliveryZipCodes().stream()
//                                                    .map(StoreZipCode::getZipCode)
//                                                    .collect(Collectors.toSet());
//
//            newZipDataFromGeoNames.forEach(geoZip -> {
//                if (!currentZipCodesInStore.contains(geoZip.getZipCode())) {
//                    StoreZipCode newZipEntity = new StoreZipCode();
//                    newZipEntity.setZipCode(geoZip.getZipCode());
//                    newZipEntity.setCity(geoZip.getCity());
//                    newZipEntity.setState(geoZip.getState());
//                    newZipEntity.setStore(existingStore);
//                    existingStore.getDeliveryZipCodes().add(newZipEntity);
//                }
//            });
//        } else {
//            existingStore.getDeliveryZipCodes().clear();
//        }
//
//        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
//            validateBusinessHoursUniqueness(dto.getBusinessHours());
//
//            Set<String> newDays = dto.getBusinessHours().stream()
//                                    .map(bhDto -> bhDto.getDay().toLowerCase())
//                                    .collect(Collectors.toSet());
//
//            existingStore.getBusinessHours().removeIf(existingBh ->
//                !newDays.contains(existingBh.getDay().toLowerCase())
//            );
//
//            Map<String, BusinessHour> existingHoursMap = existingStore.getBusinessHours().stream()
//                .collect(Collectors.toMap(bh -> bh.getDay().toLowerCase(), bh -> bh));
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
    
    @Override
    @Transactional
    public void updateStore(Long id, StoreLocationDTO dto, Integer radius) {
        StoreLocation existingStore = storeRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Store not found with ID: " + id));

        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
            throw new RuntimeException("Duplicate store: Another store with the same name and address already exists.");
        }

        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
            throw new RuntimeException("Duplicate store: Another store with the same location already exists.");
        }

        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
            throw new RuntimeException("Invalid location: Only US-based store locations are allowed.");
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
                throw new RuntimeException("No ZIP codes found within " + effectiveRadius + " miles of this store after update.");
            }

            Map<String, StoreZipCode> currentZipCodesMap = existingStore.getDeliveryZipCodes().stream()
                .collect(Collectors.toMap(StoreZipCode::getZipCode, Function.identity()));

            Set<String> geoNamesZipCodes = newZipDataFromGeoNames.stream()
                .map(GeoZipDataDTO::getZipCode)
                .collect(Collectors.toSet());

            Iterator<StoreZipCode> iterator = existingStore.getDeliveryZipCodes().iterator();
            while (iterator.hasNext()) {
                StoreZipCode existingZip = iterator.next();
                if (!geoNamesZipCodes.contains(existingZip.getZipCode())) {
                    iterator.remove(); // This removes the entity from the collection
                    // If you have orphanRemoval=true on your @OneToMany,
                    // Hibernate will automatically delete this entity from the DB.
                    // If not, you might need to manually delete it here
                    // e.g., storeZipCodeRepository.delete(existingZip); if you have a repository for StoreZipCode
                }
            }

            // 2. Add new zip codes that are returned by GeoNames but are not currently in the store's collection
            newZipDataFromGeoNames.forEach(geoZipDto -> {
                if (!currentZipCodesMap.containsKey(geoZipDto.getZipCode())) {
                    StoreZipCode newZipEntity = new StoreZipCode();
                    newZipEntity.setZipCode(geoZipDto.getZipCode());
                    newZipEntity.setCity(geoZipDto.getCity());
                    newZipEntity.setState(geoZipDto.getState());
                    newZipEntity.setStore(existingStore); // Set the relationship
                    existingStore.getDeliveryZipCodes().add(newZipEntity);
                }
                // No need to update existing ones (city/state for an existing zip code),
                // as the unique constraint implies they are already there.
                // If city/state for a given zipCode could change, you'd handle updates here too.
            });
        } else {
            // If radius is 0 or less, clear all zip codes
            existingStore.getDeliveryZipCodes().clear();
        }
        // --- END OF CORRECTED ZIP CODE LOGIC ---

        if (dto.getBusinessHours() != null && !dto.getBusinessHours().isEmpty()) {
            validateBusinessHoursUniqueness(dto.getBusinessHours());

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
            throw new RuntimeException("Store not found with ID: " + id);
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

    private void validateBusinessHoursUniqueness(List<BusinessHourDTO> hours) {
        Set<String> seen = new HashSet<>();
        for (BusinessHourDTO dto : hours) {
            String day = dto.getDay().toLowerCase();
            if (!seen.add(day)) {
                throw new IllegalArgumentException("Duplicate business hour for day: " + dto.getDay());
            }
        }
    }
}