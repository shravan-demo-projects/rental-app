package com.rental.serviceimpl;

import com.rental.dto.StoreLocationDTO;
import com.rental.dto.StoreZipCodeDTO;
import com.rental.entity.StoreLocation;
import com.rental.entity.StoreZipCode;
import com.rental.repository.StoreLocationRepository;
import com.rental.repository.StoreZipCodeRepository;
import com.rental.service.StoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class StoreServiceImpl implements StoreService {

    @Autowired
    private StoreLocationRepository storeRepo;

    @Override
    public ResponseEntity<String> addStoreWithZipCodes(StoreLocationDTO dto) {
        StoreLocation store = mapToEntity(dto);
        storeRepo.save(store);
        return new ResponseEntity<>("Store with zip codes added successfully", HttpStatus.CREATED);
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

    @Override
    public ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto) {
        Optional<StoreLocation> optionalStore = storeRepo.findById(id);
        if (optionalStore.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Store not found");
        }

        StoreLocation store = mapToEntity(dto);
        store.setId(id);
        storeRepo.save(store);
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

    private StoreLocation mapToEntity(StoreLocationDTO dto) {
        StoreLocation store = new StoreLocation();
        store.setName(dto.getName());
        store.setAddress(dto.getAddress());
        store.setLatitude(dto.getLatitude());
        store.setLongitude(dto.getLongitude());

        List<StoreZipCode> zipList = new ArrayList<>();
        for (StoreZipCodeDTO z : dto.getDeliveryZipCodes()) {
            StoreZipCode zip = new StoreZipCode();
            zip.setStore(store);
            zip.setZipCode(z.getZipCode());
            zip.setCity(z.getCity());
            zip.setState(z.getState());
            zipList.add(zip);
        }
        store.setDeliveryZipCodes(zipList);
        return store;
    }

    private StoreLocationDTO mapToDto(StoreLocation store) {
        StoreLocationDTO dto = new StoreLocationDTO();
        dto.setId(store.getId());
        dto.setName(store.getName());
        dto.setAddress(store.getAddress());
        dto.setLatitude(store.getLatitude());
        dto.setLongitude(store.getLongitude());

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