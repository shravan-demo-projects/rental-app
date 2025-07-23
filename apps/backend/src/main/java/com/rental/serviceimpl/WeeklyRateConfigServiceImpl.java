//package com.rental.serviceimpl;
//
//import com.rental.dto.WeeklyRateDTO;
//import com.rental.entity.WeeklyRate;
//import com.rental.repository.WeeklyRateRepository;
//import com.rental.service.WeeklyRateService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//public class WeeklyRateServiceImpl implements WeeklyRateService {
//
//	@Autowired
//    private WeeklyRateRepository weeklyRateRepo;
//
//    @Override
//    public WeeklyRateDTO createWeeklyRate(WeeklyRateDTO dto) {
//        validateDto(dto);
//
//        if (weeklyRateRepo.existsByWeek(dto.getWeek())) {
//            throw new IllegalArgumentException("Weekly rate for week " + dto.getWeek() + " already exists.");
//        }
//
//        WeeklyRate entity = new WeeklyRate();
//        entity.setWeek(dto.getWeek());
//        entity.setRate(dto.getRate());
//
//        WeeklyRate saved = weeklyRateRepo.save(entity);
//        return toDto(saved);
//    }
//
//    @Override
//    public WeeklyRateDTO updateWeeklyRate(Long id, WeeklyRateDTO dto) {
//        validateDto(dto);
//
//        WeeklyRate existing = weeklyRateRepo.findById(id)
//                .orElseThrow(() -> new IllegalArgumentException("Weekly rate with ID " + id + " not found."));
//
//        if (weeklyRateRepo.existsByWeek(dto.getWeek()) && dto.getWeek()!=(existing.getWeek())) {
//            throw new IllegalArgumentException("Weekly rate for week " + dto.getWeek() + " already exists.");
//        }
//
//        existing.setWeek(dto.getWeek());
//        existing.setRate(dto.getRate());
//
//        WeeklyRate updated = weeklyRateRepo.save(existing);
//        return toDto(updated);
//    }
//
//    @Override
//    public ResponseEntity<String> deleteWeeklyRate(Long id) {
//        if (!weeklyRateRepo.existsById(id)) {
//            throw new IllegalArgumentException("Weekly rate with ID " + id + " not found.");
//        }
//        weeklyRateRepo.deleteById(id);
//        return new ResponseEntity<String>("WeeklyRate Deleted Successfully",HttpStatus.OK);
//    }
//
//    @Override
//    public List<WeeklyRateDTO> getAllWeeklyRates() {
//        return weeklyRateRepo.findAll()
//                .stream()
//                .map(this::toDto)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public WeeklyRateDTO getWeeklyRateById(Long id) {
//        WeeklyRate rate = weeklyRateRepo.findById(id)
//                .orElseThrow(() -> new IllegalArgumentException("Weekly rate with ID " + id + " not found."));
//        return toDto(rate);
//    }
//
//    private WeeklyRateDTO toDto(WeeklyRate rate) {
//        WeeklyRateDTO dto = new WeeklyRateDTO();
//        dto.setId(rate.getId());
//        dto.setWeek(rate.getWeek());
//        dto.setRate(rate.getRate());
//        return dto;
//    }
//
//    private void validateDto(WeeklyRateDTO dto) {
//        if (dto == null) {
//            throw new IllegalArgumentException("fields cannot be null.");
//        }
//        if (dto.getWeek() <= 0) {
//            throw new IllegalArgumentException("Week number must be greater than 0.");
//        }
//        if (dto.getRate() == null) {
//            throw new IllegalArgumentException("Rate must not be null.");
//        }
//        if (dto.getRate().compareTo(BigDecimal.ZERO) < 0) {
//            throw new IllegalArgumentException("Rate must be a positive number or zero.");
//        }
//    }
//}
// src/main/java/com/rental/serviceimpl/WeeklyRateConfigServiceImpl.java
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
