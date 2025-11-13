package com.rental.service;

import com.rental.dto.DeliverabilityResponse;

import com.rental.dto.StoreLocationDTO;
import org.springframework.data.domain.Page;
import java.util.List;
import java.util.Map;

public interface StoreService {

    Long addStoreWithZipCodes(StoreLocationDTO dto, int radius);
    List<StoreLocationDTO> getAllStores();
    Page<StoreLocationDTO> getAllStoresPaged(int page, int size, String sortBy, String sortDir, Map<String, String> filters);
    StoreLocationDTO getStoreById(Long id);
    List<StoreLocationDTO> getStoresByName(String name);
    List<StoreLocationDTO> getStoresByAddress(String address);
    List<StoreLocationDTO> getStoresByCity(String city);
    List<StoreLocationDTO> getStoresByState(String state);
    List<StoreLocationDTO> getStoresByRadius(String radius);
    Long updateStore(Long id, StoreLocationDTO dto, Integer radius);
    void deleteStore(Long id);
    
    // NEW: pre-check deliverability for a given ZIP/lat/lon
DeliverabilityResponse checkDeliverability(String zip, Double lat, Double lon);

}