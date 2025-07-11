package com.rental.service;

import com.rental.dto.WeeklyRateDTO;

import java.util.List;

import org.springframework.http.ResponseEntity;

public interface WeeklyRateService {
    WeeklyRateDTO createWeeklyRate(WeeklyRateDTO dto);
    WeeklyRateDTO updateWeeklyRate(Long id, WeeklyRateDTO dto);
    ResponseEntity<String> deleteWeeklyRate(Long id);
    List<WeeklyRateDTO> getAllWeeklyRates();
    WeeklyRateDTO getWeeklyRateById(Long id);
}
