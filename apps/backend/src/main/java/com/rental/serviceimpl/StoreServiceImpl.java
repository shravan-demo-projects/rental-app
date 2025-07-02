// --- StoreServiceImpl.java ---
package com.rental.serviceimpl;

import com.rental.dto.*;
import com.rental.entity.*;
import com.rental.repository.StoreLocationRepository;
import com.rental.service.GeoNamesClient;
import com.rental.service.StoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class StoreServiceImpl implements StoreService {

    @Autowired
    private StoreLocationRepository storeRepo;

    @Autowired
    private GeoNamesClient geoNamesClient;

    @Override
    public ResponseEntity<String> addStoreWithZipCodes(StoreLocationDTO dto, int radius) {
        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid location: Only US-based store locations are allowed.");
        }

        boolean nameAddressExists = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress()).isPresent();
        boolean latLngExists = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude()).isPresent();

        if (nameAddressExists || latLngExists) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Duplicate store: A store with the same name/address or location already exists.");
        }

        List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
        if (zipData.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("No ZIP codes found within " + radius + " miles of this store.");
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

        if (dto.getBusinessHours() != null) {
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

        storeRepo.save(store);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body("Store with auto-fetched zip codes and business hours added successfully");
    }

    @Override
    public ResponseEntity<List<StoreLocationDTO>> getAllStores() {
        List<StoreLocationDTO> stores = storeRepo.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(stores);
    }

    @Override
    public ResponseEntity<StoreLocationDTO> getStoreById(Long id) {
        return storeRepo.findById(id)
                .map(store -> ResponseEntity.ok(mapToDto(store)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Override
    public ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto, Integer radius) {
        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
        if (optionalStore.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
        }

        StoreLocation existingStore = optionalStore.get();

        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Duplicate store: Another store with the same name and address already exists.");
        }

        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Duplicate store: Another store with the same location already exists.");
        }

        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid location: Only US-based store locations are allowed.");
        }

        existingStore.setName(dto.getName());
        existingStore.setAddress(dto.getAddress());
        existingStore.setLatitude(dto.getLatitude());
        existingStore.setLongitude(dto.getLongitude());
        existingStore.setRadius(radius);

        existingStore.getDeliveryZipCodes().clear();
        existingStore.getBusinessHours().clear();
        storeRepo.saveAndFlush(existingStore);

        if (radius != null && radius > 0) {
            List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
            if (zipData.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("No ZIP codes found within " + radius + " miles of this store.");
            }

            List<StoreZipCode> newZipList = zipData.stream().map(z -> {
                StoreZipCode zip = new StoreZipCode();
                zip.setZipCode(z.getZipCode());
                zip.setCity(z.getCity());
                zip.setState(z.getState());
                zip.setStore(existingStore);
                return zip;
            }).collect(Collectors.toList());
            existingStore.getDeliveryZipCodes().addAll(newZipList);
        }

        if (dto.getBusinessHours() != null) {
            validateBusinessHoursUniqueness(dto.getBusinessHours());
            List<BusinessHour> hourEntities = dto.getBusinessHours().stream().map(bhDto -> {
                BusinessHour bh = new BusinessHour();
                bh.setDay(bhDto.getDay());
                bh.setOpenTime(bhDto.getOpenTime());
                bh.setCloseTime(bhDto.getCloseTime());
                bh.setStore(existingStore);
                return bh;
            }).collect(Collectors.toList());
            existingStore.getBusinessHours().addAll(hourEntities);
        }

        storeRepo.save(existingStore);
        return ResponseEntity.ok("Store updated successfully");
    }

    @Override
    public ResponseEntity<String> deleteStore(Long id) {
        if (!storeRepo.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
        }
        storeRepo.deleteById(id);
        return ResponseEntity.ok("Store deleted successfully");
    }

    private StoreLocationDTO mapToDto(StoreLocation store) {
        StoreLocationDTO dto = new StoreLocationDTO();
        dto.setId(store.getId());
        dto.setName(store.getName());
        dto.setAddress(store.getAddress());
        dto.setLatitude(store.getLatitude());
        dto.setLongitude(store.getLongitude());
        dto.setRadius(store.getRadius());

        List<StoreZipCodeDTO> zipList = store.getDeliveryZipCodes().stream().map(z -> {
            StoreZipCodeDTO zipDto = new StoreZipCodeDTO();
            zipDto.setZipCode(z.getZipCode());
            zipDto.setCity(z.getCity());
            zipDto.setState(z.getState());
            return zipDto;
        }).collect(Collectors.toList());
        dto.setDeliveryZipCodes(zipList);

        List<BusinessHourDTO> hourList = store.getBusinessHours().stream().map(bh -> {
            BusinessHourDTO bhDto = new BusinessHourDTO();
            bhDto.setDay(bh.getDay());
            bhDto.setOpenTime(bh.getOpenTime());
            bhDto.setCloseTime(bh.getCloseTime());
            return bhDto;
        }).collect(Collectors.toList());
        dto.setBusinessHours(hourList);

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



//package com.rental.serviceimpl;
//
//import com.rental.dto.GeoZipDataDTO;
//import com.rental.dto.StoreLocationDTO;
//import com.rental.dto.StoreZipCodeDTO;
//import com.rental.entity.StoreLocation;
//import com.rental.entity.StoreZipCode;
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
//    	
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
//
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
//
//        store.setDeliveryZipCodes(zipEntities);
//        storeRepo.save(store);
//
//        return ResponseEntity.status(HttpStatus.CREATED)
//                .body("Store with auto-fetched zip codes, cities, and states (within " + radius + " miles) added successfully");
//    }
//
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
//        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
//        return optionalStore.map(store -> ResponseEntity.ok(mapToDto(store)))
//                .orElseGet(() -> ResponseEntity.notFound().build());
//    }
//    
//
//    
//    @Override
//    public ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto, Integer radius) {
//        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
//        if (optionalStore.isEmpty()) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
//        }
//
//        String countryCode = geoNamesClient.getCountryCode(dto.getLatitude(), dto.getLongitude());
//        if (countryCode == null || !"US".equalsIgnoreCase(countryCode)) {
//            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                    .body("Invalid location: Only US-based store locations are allowed.");
//        }
//
//        Optional<StoreLocation> duplicateByNameAddr = storeRepo.findByNameAndAddress(dto.getName(), dto.getAddress());
//        if (duplicateByNameAddr.isPresent() && !duplicateByNameAddr.get().getId().equals(id)) {
//            return ResponseEntity.status(HttpStatus.CONFLICT)
//                    .body("Duplicate store: Another store with the same name and address already exists.");
//        }
//
//      
//        Optional<StoreLocation> duplicateByLatLng = storeRepo.findByLatitudeAndLongitude(dto.getLatitude(), dto.getLongitude());
//        if (duplicateByLatLng.isPresent() && !duplicateByLatLng.get().getId().equals(id)) {
//            return ResponseEntity.status(HttpStatus.CONFLICT)
//                    .body("Duplicate store: Another store with the same location already exists.");
//        }
//
//        StoreLocation existingStore = optionalStore.get();
//
//        boolean isSameStoreData =
//                existingStore.getName().equals(dto.getName()) &&
//                existingStore.getAddress().equals(dto.getAddress()) &&
//                Objects.equals(existingStore.getLatitude(), dto.getLatitude()) &&
//                Objects.equals(existingStore.getLongitude(), dto.getLongitude()) &&
//                Objects.equals(existingStore.getRadius(), radius);
//
//        if (isSameStoreData) {
//            return ResponseEntity.ok("No changes detected. Store remains unchanged.");
//        }
//
//        existingStore.setName(dto.getName());
//        existingStore.setAddress(dto.getAddress());
//        existingStore.setLatitude(dto.getLatitude());
//        existingStore.setLongitude(dto.getLongitude());
//        existingStore.setRadius(radius);
//
//      
//        if (radius != null && radius > 0) {
//            List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
//            if (zipData.isEmpty()) {
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                        .body("No ZIP codes found within " + radius + " miles of this store.");
//            }
//
//            existingStore.getDeliveryZipCodes().clear();
//            storeRepo.saveAndFlush(existingStore);
//
//            List<StoreZipCode> newZipList = zipData.stream().map(z -> {
//                StoreZipCode zip = new StoreZipCode();
//                zip.setZipCode(z.getZipCode());
//                zip.setCity(z.getCity());
//                zip.setState(z.getState());
//                zip.setStore(existingStore);
//                return zip;
//            }).collect(Collectors.toList());
//
//            existingStore.getDeliveryZipCodes().addAll(newZipList);
//        }
//
//        storeRepo.save(existingStore);
//        return ResponseEntity.ok("Store updated successfully" + (radius != null ? " with updated ZIP codes." : "."));
//    }
//
//
//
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
//
//        dto.setDeliveryZipCodes(zipList);
//        return dto;
//    }
//} 
//
