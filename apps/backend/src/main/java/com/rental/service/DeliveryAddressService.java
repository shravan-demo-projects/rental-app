//package com.rental.service;
//
//import java.util.List;
//
//import org.springframework.http.ResponseEntity;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.entity.DeliveryAddress;
//
//public interface DeliveryAddressService {
//	
//	ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto);
//	ResponseEntity<List<DeliveryAddress>> getAddressesByUser(Long userId);
//
//	ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto);
//	ResponseEntity<DeliveryAddress> getAddressBySessionId(String sessionId);
//
//
//}

 package com.rental.service;

import com.rental.dto.DeliveryAddressDTO;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;

/**
 * Service interface for managing delivery addresses.
 */
public interface DeliveryAddressService {

    /**
     * Adds a delivery address for a registered user.
     * @param dto The DeliveryAddressDTO containing address details and user ID.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> addDeliveryAddressForUser(DeliveryAddressDTO dto);

    /**
     * Retrieves all delivery addresses for a registered user.
     * @param userId The ID of the user.
     * @return ResponseEntity containing a list of DeliveryAddress entities or an error.
     */
    ResponseEntity<?> getAddressesByUser(Long userId);

    /**
     * Adds a delivery address for a guest user.
     * @param dto The DeliveryAddressDTO containing address details and session ID.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> addDeliveryAddressForGuest(DeliveryAddressDTO dto);

    /**
     * Retrieves delivery addresses for a guest user based on session ID.
     * @param sessionId The session ID of the guest.
     * @return ResponseEntity containing a list of DeliveryAddress entities or an error.
     */
    ResponseEntity<?> getAddressBySessionId(String sessionId);

    /**
     * Checks if a given latitude and longitude is within a 20-mile radius of any active store.
     * This uses the Haversine formula for distance calculation.
     * @param lat The latitude of the delivery address.
     * @param lon The longitude of the delivery address.
     * @return True if deliverable, false otherwise.
     */
    boolean isDeliverable(BigDecimal lat, BigDecimal lon);

    /**
     * Updates an existing delivery address.
     * @param addressId The ID of the address to update.
     * @param dto The DTO with updated address details.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto);

    /**
     * Deletes a delivery address by its ID.
     * @param addressId The ID of the address to delete.
     * @return ResponseEntity indicating success or failure.
     */
    ResponseEntity<String> deleteDeliveryAddress(Long addressId);
}
