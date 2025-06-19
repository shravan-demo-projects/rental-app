package com.rental.service;

import com.rental.dto.DriverDTO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface DriverService {

    DriverDTO createDriver(DriverDTO dto);

    List<LocalDate> getMergedAvailableDates();

    Map<Long, String> getDriverStatuses(LocalDate date);
}
