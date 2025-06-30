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

import java.math.BigDecimal;

import org.springframework.http.ResponseEntity;

public interface DeliveryAddressService {

    ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto);

    ResponseEntity<?> getAddressesByUser(Long userId);

    ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto);

    ResponseEntity<?> getAddressBySessionId(String sessionId);

    ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto);

    ResponseEntity<String> deleteDeliveryAddress(Long addressId);

	/**
	 * Public method to check if a location is deliverable. This is the method
	 * that is required by the DeliveryAddressService interface and is used by
	 * other services like RentalServiceImpl.
	 * It checks if the location is within the delivery range of any store,
	 * regardless of zip code.
	 *
	 * @param latitude  The latitude of the customer's address.
	 * @param longitude The longitude of the customer's address.
	 * @return true if the location is deliverable by at least one store, false otherwise.
	 */
	boolean isDeliverable(BigDecimal latitude, BigDecimal longitude);
 
    
}
