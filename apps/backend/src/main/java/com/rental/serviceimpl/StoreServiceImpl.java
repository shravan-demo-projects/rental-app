package com.rental.serviceimpl;

import com.rental.dto.GeoZipDataDTO;
import com.rental.dto.StoreLocationDTO;
import com.rental.dto.StoreZipCodeDTO;
import com.rental.entity.StoreLocation;
import com.rental.entity.StoreZipCode;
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
        storeRepo.save(store);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body("Store with auto-fetched zip codes, cities, and states (within " + radius + " miles) added successfully");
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
        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
        return optionalStore.map(store -> ResponseEntity.ok(mapToDto(store)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

//    @Override
//    public ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto) {
//        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
//        if (optionalStore.isEmpty()) {
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
//        }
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
//        StoreLocation existingStore = optionalStore.get();
//        existingStore.setName(dto.getName());
//        existingStore.setAddress(dto.getAddress());
//        existingStore.setLatitude(dto.getLatitude());
//        existingStore.setLongitude(dto.getLongitude());
//
//        storeRepo.save(existingStore);
//        return ResponseEntity.ok("Store updated successfully");
//    }
    
    @Override
    public ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto, Integer radius) {
        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
        if (optionalStore.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
        }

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

        StoreLocation existingStore = optionalStore.get();
        existingStore.setName(dto.getName());
        existingStore.setAddress(dto.getAddress());
        existingStore.setLatitude(dto.getLatitude());
        existingStore.setLongitude(dto.getLongitude());
        existingStore.setRadius(radius);

        // Only update zip codes if radius is provided
        if (radius != null && radius > 0) {
            List<GeoZipDataDTO> zipData = geoNamesClient.fetchNearbyZipData(dto.getLatitude(), dto.getLongitude(), radius);
            if (zipData.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body("No ZIP codes found within " + radius + " miles of this store.");
            }

            List<StoreZipCode> zipEntities = zipData.stream().map(z -> {
                StoreZipCode zip = new StoreZipCode();
                zip.setZipCode(z.getZipCode());
                zip.setCity(z.getCity());
                zip.setState(z.getState());
                zip.setStore(existingStore);
                return zip;
            }).collect(Collectors.toList());

            existingStore.getDeliveryZipCodes().clear();
            existingStore.getDeliveryZipCodes().addAll(zipEntities);
        }

        storeRepo.save(existingStore);
        return ResponseEntity.ok("Store updated successfully" + (radius != null ? " with updated ZIP codes." : "."));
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
        return dto;
    }
} 

