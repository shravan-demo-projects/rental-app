package com.rental.service;

import com.rental.dto.RentalOrderRequest;
import org.springframework.http.ResponseEntity;

public interface RentalService {
    ResponseEntity<String> placeRentalOrder(RentalOrderRequest request);
}
