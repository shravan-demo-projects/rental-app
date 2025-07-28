package com.rental.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import com.rental.dto.DriverTimeSlotDTO;
import com.rental.entity.Driver;

public interface DriverTimeSlotService {
 void regenerateSlotsForDriver(Driver driver);
 List<DriverTimeSlotDTO> getAvailableSlots(Driver driver, LocalDate from, LocalDate to);
 void markSlotUnavailable(Driver driver, LocalDate date, LocalTime start, LocalTime end);
}
