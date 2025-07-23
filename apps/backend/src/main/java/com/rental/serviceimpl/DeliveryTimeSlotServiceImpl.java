package com.rental.serviceimpl;

import com.rental.entity.DeliverySlotConfig;
import com.rental.entity.DeliveryTimeSlot;
import com.rental.repository.DeliveryTimeSlotRepository;
import com.rental.service.DeliveryTimeSlotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class DeliveryTimeSlotServiceImpl implements DeliveryTimeSlotService {

    private static final Logger logger = LoggerFactory.getLogger(DeliveryTimeSlotServiceImpl.class);

    @Autowired
    private DeliveryTimeSlotRepository timeSlotRepository;

    @Override
    public void regenerateSlots(DeliverySlotConfig config) {
        logger.debug("Regenerating delivery time slots for config ID: {}", config.getId());
        timeSlotRepository.deleteAll();
        logger.info("Deleted existing delivery time slots before regeneration.");

        LocalTime startTime = config.getDeliveryServicesStartTime();
        LocalTime endTime = config.getDeliveryServicesEndTime();
        Integer interval = config.getSlotInterval();

        List<DeliveryTimeSlot> slotList = new ArrayList<>();
        LocalTime current = startTime;

        while (current.plusMinutes(interval).compareTo(endTime) <= 0) {
            LocalTime slotEnd = current.plusMinutes(interval);
            String label = current + " - " + slotEnd;
            DeliveryTimeSlot slot = new DeliveryTimeSlot(current, slotEnd, label);
            slotList.add(slot);
            current = slotEnd;
        }

        timeSlotRepository.saveAll(slotList);
        logger.info("Generated {} delivery time slots.", slotList.size());
    }

    @Override
    public void clearAllSlots() {
        logger.debug("Clearing all delivery time slots.");
        timeSlotRepository.deleteAll();
        logger.info("All delivery time slots cleared.");
    }
}
