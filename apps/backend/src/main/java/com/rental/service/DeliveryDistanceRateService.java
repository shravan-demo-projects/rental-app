package com.rental.service;

import com.rental.dto.DeliveryDistanceRateDTO;

import java.util.List;

public interface DeliveryDistanceRateService {
    DeliveryDistanceRateDTO createDeliveryRate(DeliveryDistanceRateDTO dto);
    DeliveryDistanceRateDTO updateDeliveryRate(Long id, DeliveryDistanceRateDTO dto);
    void deleteDeliveryRate(Long id);
    List<DeliveryDistanceRateDTO> getAllDeliveryRates();
    DeliveryDistanceRateDTO getDeliveryRateById(Long id);
}
