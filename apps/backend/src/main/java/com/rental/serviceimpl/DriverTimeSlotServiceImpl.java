package com.rental.serviceimpl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.rental.dto.DriverTimeSlotDTO;
import com.rental.entity.DeliverySlotConfig;
import com.rental.entity.Driver;
import com.rental.entity.DriverAvailability;
import com.rental.entity.DriverTimeSlot;
import com.rental.repository.DeliverySlotConfigRepository;
import com.rental.repository.DriverTimeSlotRepository;
import com.rental.service.DriverTimeSlotService;

import jakarta.transaction.Transactional;

@Service
@Transactional
public class DriverTimeSlotServiceImpl implements DriverTimeSlotService {
 @Autowired private DriverTimeSlotRepository slotRepo;
 @Autowired private DeliverySlotConfigRepository cfgRepo;

 @Override
 public void regenerateSlotsForDriver(Driver driver) {
     slotRepo.deleteByDriver(driver);
     
     DeliverySlotConfig cfg = cfgRepo.findAll().stream().findFirst()
         .orElseThrow(() -> new IllegalStateException("No slot config"));

     int interval = cfg.getSlotInterval();
     LocalTime svcStart = cfg.getDeliveryServicesStartTime();
     LocalTime svcEnd   = cfg.getDeliveryServicesEndTime();

     for (DriverAvailability av : driver.getDriverAvailabilities()) {
         for (LocalDate d = av.getAvailableFrom();
              !d.isAfter(av.getAvailableTo());
              d = d.plusDays(1)) {

           LocalTime cursor = svcStart.isAfter(av.getStartTime())
                              ? svcStart
                              : av.getStartTime();
           LocalTime endBound = svcEnd.isBefore(av.getEndTime())
                              ? svcEnd
                              : av.getEndTime();

           while (!cursor.plusMinutes(interval).isAfter(endBound)) {
             DriverTimeSlot slot = new DriverTimeSlot();
             slot.setDriver(driver);
             slot.setDate(d);
             slot.setStartTime(cursor);
             slot.setEndTime(cursor.plusMinutes(interval));
             slotRepo.save(slot);
             cursor = cursor.plusMinutes(interval);
           }
           System.out.println(cursor+" "+endBound);
         }
     }
 }

 @Override
 public List<DriverTimeSlotDTO> getAvailableSlots(
         Driver driver, LocalDate from, LocalDate to) {
     return slotRepo.findByDriverAndDateBetweenAndAvailableTrue(driver, from, to).stream()
         .map(s -> new DriverTimeSlotDTO(s.getDate(), s.getStartTime(), s.getEndTime()))
         .toList();
 }

 @Override
 public void markSlotUnavailable(
         Driver driver, LocalDate date, LocalTime start, LocalTime end) {
     slotRepo.findByDriverAndDateAndStartTimeAndEndTime(driver, date, start, end)
         .ifPresent(s -> {
             s.setAvailable(false);
             slotRepo.save(s);
         });
 }
}
