package com.rental.service;

import com.rental.dto.DeliverySlotConfigDto;
import java.util.List;

public interface DeliverySlotConfigService {
    DeliverySlotConfigDto createAndSaveSlots(DeliverySlotConfigDto dto);
    List<DeliverySlotConfigDto> getAllConfigs();
    DeliverySlotConfigDto getConfigById(Long id);
    DeliverySlotConfigDto updateConfig(Long id, DeliverySlotConfigDto dto);
    void deleteConfig(Long id);
}