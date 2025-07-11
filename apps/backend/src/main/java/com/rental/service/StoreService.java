package com.rental.service;

import com.rental.dto.StoreLocationDTO;
import java.util.List;

public interface StoreService {

    Long addStoreWithZipCodes(StoreLocationDTO dto, int radius);
    List<StoreLocationDTO> getAllStores();
    StoreLocationDTO getStoreById(Long id);
    void updateStore(Long id, StoreLocationDTO dto, Integer radius);
    void deleteStore(Long id);
}