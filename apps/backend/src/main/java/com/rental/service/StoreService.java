package com.rental.service;

import com.rental.dto.DeliverabilityResponse;

import com.rental.dto.StoreLocationDTO;
import java.util.List;

public interface StoreService {

    Long addStoreWithZipCodes(StoreLocationDTO dto, int radius);
    List<StoreLocationDTO> getAllStores();
    StoreLocationDTO getStoreById(Long id);
    Long updateStore(Long id, StoreLocationDTO dto, Integer radius);
    void deleteStore(Long id);
    
    // NEW: pre-check deliverability for a given ZIP/lat/lon
DeliverabilityResponse checkDeliverability(String zip, Double lat, Double lon);

}