package com.rental.service;

import com.rental.entity.DeliverySlotConfig;

public interface DeliveryTimeSlotService {
	
    void regenerateSlots(DeliverySlotConfig config);
    
    void clearAllSlots();
}