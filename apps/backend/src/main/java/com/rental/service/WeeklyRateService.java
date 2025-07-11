package com.rental.service;

import com.rental.dto.WeeklyRateDTO;

import java.util.List;

public interface WeeklyRateService {
    WeeklyRateDTO createWeeklyRate(WeeklyRateDTO dto);
    WeeklyRateDTO updateWeeklyRate(Long id, WeeklyRateDTO dto);
    void deleteWeeklyRate(Long id);
    List<WeeklyRateDTO> getAllWeeklyRates();
    WeeklyRateDTO getWeeklyRateById(Long id);
}
