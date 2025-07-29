package com.rental.serviceimpl;

import com.rental.dto.DeliverySlotConfigDto;
import com.rental.dto.DeliveryTimeSlotDTO;
import com.rental.entity.DeliverySlotConfig;
import com.rental.entity.DeliveryTimeSlot;
import com.rental.globalexception.DeliverySlotConfigNotFoundException;
import com.rental.globalexception.DuplicateDeliverySlotConfigException;
import com.rental.globalexception.InvalidDeliverySlotConfigException;
import com.rental.repository.DeliverySlotConfigRepository;
import com.rental.repository.DeliveryTimeSlotRepository;
import com.rental.service.DeliverySlotConfigService;
import com.rental.service.DeliveryTimeSlotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class DeliverySlotConfigServiceImpl implements DeliverySlotConfigService {

    private static final Logger logger = LoggerFactory.getLogger(DeliverySlotConfigServiceImpl.class);

    @Autowired
    private DeliverySlotConfigRepository deliverySlotConfigRepo;

    @Autowired
    private DeliveryTimeSlotService deliveryTimeSlotService;
    
    @Autowired
    private DeliveryTimeSlotRepository deliveryTimeSlotRepo;


    @Override
    public DeliverySlotConfigDto createAndSaveSlots(DeliverySlotConfigDto dto) {
        logger.debug("Attempting to create and save slot configuration with DTO: {}", dto);

        if (deliverySlotConfigRepo.count() > 0) {
            logger.warn("Attempt to create a new slot configuration when one already exists.");
            throw new DuplicateDeliverySlotConfigException("Only one delivery slot configuration is allowed. Please update the existing one via the PUT endpoint if changes are needed.");
        }

        validateDto(dto);

        DeliverySlotConfig config = new DeliverySlotConfig();
        config.setDeliveryServicesStartTime(dto.getDeliveryServicesStartTime());
        config.setDeliveryServicesEndTime(dto.getDeliveryServicesEndTime());
        config.setSlotInterval(dto.getSlotInterval());

        DeliverySlotConfig savedConfig = deliverySlotConfigRepo.save(config);
        logger.info("Saved new delivery slot configuration with ID: {}", savedConfig.getId());

        deliveryTimeSlotService.regenerateSlots(savedConfig);
        logger.info("Delivery time slots generated for config ID: {}", savedConfig.getId());

        return mapToDto(savedConfig);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliverySlotConfigDto> getAllConfigs() {
        logger.debug("Fetching all delivery slot configurations.");
        List<DeliverySlotConfig> configs = deliverySlotConfigRepo.findAll();
        logger.info("Found {} delivery slot configurations.", configs.size());
        return configs.stream().map(this::mapToDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeliverySlotConfigDto getConfigById(Long id) {
        logger.debug("Attempting to retrieve delivery slot configuration by ID: {}", id);
        DeliverySlotConfig config = deliverySlotConfigRepo.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Delivery slot configuration not found for ID: {}", id);
                    return new DeliverySlotConfigNotFoundException("Delivery slot configuration not found with ID: " + id);
                });
        logger.info("Successfully retrieved delivery slot configuration with ID: {}", id);
        return mapToDto(config);
    }

    @Override
    public DeliverySlotConfigDto updateConfig(Long id, DeliverySlotConfigDto dto) {
        logger.debug("Attempting to update delivery slot configuration with ID: {} with DTO: {}", id, dto);
        DeliverySlotConfig existing = deliverySlotConfigRepo.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Delivery slot configuration not found for ID: {} during update.", id);
                    return new DeliverySlotConfigNotFoundException("Delivery slot configuration not found with ID: " + id);
                });

        validateDto(dto);

        existing.setDeliveryServicesStartTime(dto.getDeliveryServicesStartTime());
        existing.setDeliveryServicesEndTime(dto.getDeliveryServicesEndTime());
        existing.setSlotInterval(dto.getSlotInterval());

        deliverySlotConfigRepo.save(existing);
        logger.info("Successfully updated delivery slot configuration with ID: {}", existing.getId());

        deliveryTimeSlotService.regenerateSlots(existing);
        logger.info("Delivery time slots regenerated after config update. Config ID: {}", existing.getId());

        return mapToDto(existing);
    }

    @Override
    public void deleteConfig(Long id) {
        logger.debug("Attempting to delete delivery slot configuration with ID: {}", id);
        DeliverySlotConfig config = deliverySlotConfigRepo.findById(id)
                .orElseThrow(() -> {
                    logger.warn("Delivery slot configuration not found for ID: {} during deletion.", id);
                    return new DeliverySlotConfigNotFoundException("Configuration not found with ID: " + id);
                });
        deliverySlotConfigRepo.deleteById(id);
        logger.info("Successfully deleted delivery slot configuration with ID: {}", config.getId());
        if (deliverySlotConfigRepo.count() == 0) {
            deliveryTimeSlotService.clearAllSlots();
            logger.info("All delivery time slots cleared as no config exists now.");
        }
    }

    private void validateDto(DeliverySlotConfigDto dto) {
        LocalTime start = dto.getDeliveryServicesStartTime();
        LocalTime end = dto.getDeliveryServicesEndTime();
        Integer interval = dto.getSlotInterval();

        if (end.isBefore(start) || end.equals(start)) {
            logger.warn("Invalid slot configuration: End time {} is before or equal to start time {}", end, start);
            throw new InvalidDeliverySlotConfigException("End time must be after start time.");
        }
//        long minutes = Duration.between(start, end).toMinutes();
//        if (minutes % interval != 0) {
//            logger.warn("Interval {} does not evenly divide the total duration {} minutes ({} - {}).", interval, minutes, start, end);
//            throw new InvalidDeliverySlotConfigException("Slot interval must evenly divide the time range (end-start). Total minutes: " + minutes);
//        }
        if (interval <= 0) {
            throw new InvalidDeliverySlotConfigException("Interval must be positive.");
        }
    }

    private DeliverySlotConfigDto mapToDto(DeliverySlotConfig config) {
        DeliverySlotConfigDto dto = new DeliverySlotConfigDto();
        dto.setDeliverySlotId(config.getId());
        dto.setDeliveryServicesStartTime(config.getDeliveryServicesStartTime());
        dto.setDeliveryServicesEndTime(config.getDeliveryServicesEndTime());
        dto.setSlotInterval(config.getSlotInterval());
        return dto;
    }
    
//    @Override
//    @Transactional(readOnly = true)
//    public List<Map<String, String>> getSlotsForCurrentConfig() {
//        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream()
//                .findFirst()
//                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));
//
//        LocalTime start = cfg.getDeliveryServicesStartTime();
//        LocalTime end   = cfg.getDeliveryServicesEndTime();
//        int interval    = cfg.getSlotInterval();
//
//        List<Map<String, String>> result = new ArrayList<>();
//        LocalTime cursor = start;
//        while (!cursor.plusMinutes(interval).isAfter(end)) {
//            LocalTime slotEnd = cursor.plusMinutes(interval);
//            String label = toLabel(cursor, slotEnd);
//            Map<String, String> m = new HashMap<>();
//            m.put("slotLabel", label);
//            result.add(m);
//            cursor = slotEnd;
//        }
//        return result;
//    }
//
//    private String toLabel(LocalTime s, LocalTime e) {
//        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("hh:mm a");
//        return (s.format(fmt) + " - " + e.format(fmt)).toLowerCase(); 
//    }
    
    @Override
    public List<Map<String, String>> getSlotsForCurrentConfig() {
        DeliverySlotConfig cfg = deliverySlotConfigRepo.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new DeliverySlotConfigNotFoundException("Delivery slot configuration not found."));

        LocalTime start = cfg.getDeliveryServicesStartTime();
        LocalTime end   = cfg.getDeliveryServicesEndTime();
        int interval    = cfg.getSlotInterval();

        List<Map<String, String>> result = new ArrayList<>();
        LocalTime cursor = start;

        while (cursor.isBefore(end)) {
            LocalTime slotEnd = cursor.plusMinutes(interval);
            if (slotEnd.isAfter(end)) {
                slotEnd = end;
            }
            String label = toLabel(cursor, slotEnd);
            result.add(Map.of("slotLabel", label));

            cursor = slotEnd;
        }

        return result;
    }

    private String toLabel(LocalTime s, LocalTime e) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("hh:mm a");
        return (s.format(fmt) + " - " + e.format(fmt)).toLowerCase();
    }


}
