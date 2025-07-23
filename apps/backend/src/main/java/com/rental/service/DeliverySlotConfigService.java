package com.rental.service;

import com.rental.dto.DeliverySlotConfigDto;
import com.rental.dto.DeliveryTimeSlotDTO;

import java.util.List;
import java.util.Map;

public interface DeliverySlotConfigService {
    DeliverySlotConfigDto createAndSaveSlots(DeliverySlotConfigDto dto);
    List<DeliverySlotConfigDto> getAllConfigs();
    DeliverySlotConfigDto getConfigById(Long id);
    DeliverySlotConfigDto updateConfig(Long id, DeliverySlotConfigDto dto);
    void deleteConfig(Long id);
    
//    List<DeliveryTimeSlotDTO> getSlotsForCurrentConfig(); 
    
 // DeliverySlotConfigService.java
    List<Map<String, String>> getSlotsForCurrentConfig();
    // or List<DeliveryTimeSlotDTO> if you prefer that DTO

}