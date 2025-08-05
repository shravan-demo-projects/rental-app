package com.rental.serviceimpl;

import com.rental.dto.WeeklyRateConfigDTO;
import com.rental.entity.WeeklyRateConfig;
import com.rental.globalexception.WeeklyRateConfigAlreadyExistsException;
import com.rental.globalexception.WeeklyRateConfigNotFoundException;
import com.rental.repository.WeeklyRateConfigRepository;
import com.rental.service.WeeklyRateConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WeeklyRateConfigServiceImpl implements WeeklyRateConfigService {

    private static final Logger log = LoggerFactory.getLogger(WeeklyRateConfigServiceImpl.class);

    private final WeeklyRateConfigRepository repo;

    public WeeklyRateConfigServiceImpl(WeeklyRateConfigRepository repo) {
        this.repo = repo;
    }

    @Override
    @Transactional
    public WeeklyRateConfigDTO create(WeeklyRateConfigDTO dto) {
        log.info("Creating WeeklyRateConfig");
        if (repo.count() > 0) {
            throw new WeeklyRateConfigAlreadyExistsException("Weekly rate config already exists. Update it instead.");
        }
        WeeklyRateConfig entity = toEntity(dto);
        WeeklyRateConfig saved = repo.save(entity);
        log.info("WeeklyRateConfig created with id {}", saved.getId());
        return toDto(saved);
    }

    @Override
    @Transactional
    public WeeklyRateConfigDTO update(Long id, WeeklyRateConfigDTO dto) {
        WeeklyRateConfig existing = repo.findById(id)
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Config not found with ID: " + id));
        existing.setBaseWeekAmount(dto.getBaseWeekAmount());
        existing.setRecursiveAmount(dto.getRecursiveAmount());
        WeeklyRateConfig updated = repo.save(existing);
        log.info("WeeklyRateConfig {} updated", id);
        return toDto(updated);
    }

    @Override
    public WeeklyRateConfigDTO get() {
        WeeklyRateConfig cfg = repo.findAll().stream().findFirst()
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Weekly rate configuration not found."));
        return toDto(cfg);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        WeeklyRateConfig cfg = repo.findById(id)
                .orElseThrow(() -> new WeeklyRateConfigNotFoundException("Config not found with ID: " + id));
        repo.delete(cfg);
        log.info("WeeklyRateConfig {} deleted", id);
    }

    private WeeklyRateConfig toEntity(WeeklyRateConfigDTO dto) {
        WeeklyRateConfig e = new WeeklyRateConfig();
        e.setBaseWeekAmount(dto.getBaseWeekAmount());
        e.setRecursiveAmount(dto.getRecursiveAmount());
        return e;
    }

    private WeeklyRateConfigDTO toDto(WeeklyRateConfig e) {
        WeeklyRateConfigDTO dto = new WeeklyRateConfigDTO();
        dto.setId(e.getId());
        dto.setBaseWeekAmount(e.getBaseWeekAmount());
        dto.setRecursiveAmount(e.getRecursiveAmount());
        return dto;
    }
}
