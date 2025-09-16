package com.rental.service;

import com.rental.dto.WeeklyRateConfigDTO;

public interface WeeklyRateConfigService {
    WeeklyRateConfigDTO create(WeeklyRateConfigDTO dto);
    WeeklyRateConfigDTO update(Long id, WeeklyRateConfigDTO dto);
    WeeklyRateConfigDTO get();
    void delete(Long id);
}
