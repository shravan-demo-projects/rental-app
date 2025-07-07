//package com.rental.service;
//
//import com.rental.dto.DeliveryAddressDTO;
//import com.rental.dto.MergeAddressRequest;
//
//import java.math.BigDecimal;
//
//import org.springframework.http.ResponseEntity;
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
//    ResponseEntity<String> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto);
//
//    ResponseEntity<String> deleteDeliveryAddress(Long addressId);
//
//    ResponseEntity<String> updateGuestDeliveryAddress(Long addressId, String sessionId, DeliveryAddressDTO dto);
//   
//    ResponseEntity<String> deleteGuestDeliveryAddress(Long addressId, String sessionId);
//    
//	boolean isDeliverable(BigDecimal latitude, BigDecimal longitude);
//	
//	ResponseEntity<String> mergeAddresses(MergeAddressRequest request);
//
// 
//    
//}

package com.rental.service;

import com.rental.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;

public interface DeliveryAddressService {

    ResponseEntity<SuccessResponse> addDeliveryAddressForUser(DeliveryAddressDTO dto, HttpServletRequest request);

    ResponseEntity<SuccessResponse> getAddressesByUser(Long userId, HttpServletRequest request);

    ResponseEntity<SuccessResponse> addDeliveryAddressForGuest(DeliveryAddressDTO dto, HttpServletRequest request);

    ResponseEntity<SuccessResponse> getAddressBySessionId(String sessionId, HttpServletRequest request);

    ResponseEntity<SuccessResponse> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto, HttpServletRequest request);

    ResponseEntity<SuccessResponse> deleteDeliveryAddress(Long addressId, HttpServletRequest request);

    ResponseEntity<SuccessResponse> updateGuestDeliveryAddress(Long addressId, String sessionId,
                                                               DeliveryAddressDTO dto, HttpServletRequest request);

    ResponseEntity<SuccessResponse> deleteGuestDeliveryAddress(Long addressId, String sessionId,
                                                               HttpServletRequest request);

    ResponseEntity<SuccessResponse> mergeAddresses(MergeAddressRequest mergeRequest, HttpServletRequest request);

    /* unchanged utility */
    boolean isDeliverable(BigDecimal latitude, BigDecimal longitude);
}

