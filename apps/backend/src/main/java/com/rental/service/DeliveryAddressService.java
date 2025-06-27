//package com.rental.service;
//
//import com.rental.dto.DeliveryAddressDTO;
//import org.springframework.http.ResponseEntity;
//
//import java.math.BigDecimal;
//
//public interface DeliveryAddressService {
//
//    ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto);
//
//    ResponseEntity<?> getAddressesByUser(Long userId);
//
//    ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto);
//
//    ResponseEntity<?> getAddressBySessionId(String sessionId);
//
//    boolean isDeliverable(BigDecimal lat, BigDecimal lon);
//
//    ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto);
//
//    ResponseEntity<String> deleteDeliveryAddress(Long addressId);
//}


package com.rental.service;

import com.rental.dto.DeliveryAddressDTO;
import org.springframework.http.ResponseEntity;

public interface DeliveryAddressService {

    ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto);

    ResponseEntity<?> getAddressesByUser(Long userId);

    ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto);

    ResponseEntity<?> getAddressBySessionId(String sessionId);

    ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto);

    ResponseEntity<String> deleteDeliveryAddress(Long addressId);
}
