//package com.rental.service;
//
//import com.rental.dto.StoreLocationDTO;
//import org.springframework.http.ResponseEntity;
//import java.util.List;
//
//public interface StoreService {
//	
//	ResponseEntity<String> addStoreWithZipCodes(StoreLocationDTO dto, int radius);
//    ResponseEntity<List<StoreLocationDTO>> getAllStores();
//    ResponseEntity<StoreLocationDTO> getStoreById(Long id);
//    ResponseEntity<String> updateStore(Long id, StoreLocationDTO dto, Integer radius);
//    ResponseEntity<String> deleteStore(Long id);
//    
//    
//}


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