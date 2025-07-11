package com.rental.service;

import com.rental.dto.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import java.math.BigDecimal;

public interface DeliveryAddressService {

    ResponseEntity<SuccessResponse> addDeliveryAddressForUser(DeliveryAddressDTO dto);

    ResponseEntity<SuccessResponse> getAddressesByUser(Long userId);

    ResponseEntity<SuccessResponse> addDeliveryAddressForGuest(DeliveryAddressDTO dto);

    ResponseEntity<SuccessResponse> getAddressBySessionId(String sessionId);

    ResponseEntity<SuccessResponse> updateDeliveryAddress(Long addressId, DeliveryAddressDTO dto);

    ResponseEntity<SuccessResponse> deleteDeliveryAddress(Long addressId);

    ResponseEntity<SuccessResponse> updateGuestDeliveryAddress(Long addressId, String sessionId,
                                                               DeliveryAddressDTO dto);

    ResponseEntity<SuccessResponse> deleteGuestDeliveryAddress(Long addressId, String sessionId);

    ResponseEntity<SuccessResponse> mergeAddresses(MergeAddressRequest mergeRequest);

    boolean isDeliverable(BigDecimal latitude, BigDecimal longitude);
}

