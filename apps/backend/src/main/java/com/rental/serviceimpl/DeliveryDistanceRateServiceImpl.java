//package com.rental.serviceimpl;
//
//import com.rental.dto.DeliveryDistanceRateDTO;
//import com.rental.entity.DeliveryDistanceRate;
//import com.rental.repository.DeliveryDistanceRateRepository;
//import com.rental.service.DeliveryDistanceRateService;
//import lombok.RequiredArgsConstructor;
//
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.util.List;
//import java.util.Optional;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class DeliveryDistanceRateServiceImpl implements DeliveryDistanceRateService {
//
//	@Autowired
//    private DeliveryDistanceRateRepository deliveryDistanceRateRepo;
//	
//    @Override
//    public DeliveryDistanceRateDTO createDeliveryRate(DeliveryDistanceRateDTO dto) {
//        validateDto(dto);
//
//    
//        boolean exists = deliveryDistanceRateRepo.existsByMaxMilesGreaterThanEqual(dto.getMaxMiles())
//                        && deliveryDistanceRateRepo.findAll().stream().anyMatch(r -> r.getMaxMiles() == dto.getMaxMiles());
//
//        if (exists) {
//            throw new IllegalArgumentException("Rate for maxMiles = " + dto.getMaxMiles() + " already exists.");
//        }
//
//        Optional<DeliveryDistanceRate> latest = deliveryDistanceRateRepo.findTopByOrderByMaxMilesDesc();
//        if (latest.isPresent() && dto.getMaxMiles() <= latest.get().getMaxMiles()) {
//            throw new IllegalArgumentException("maxMiles must be greater than the current highest: " + latest.get().getMaxMiles());
//        }
//
//        DeliveryDistanceRate entity = new DeliveryDistanceRate();
//        entity.setMaxMiles(dto.getMaxMiles());
//        entity.setCharge(dto.getCharge());
//
//        DeliveryDistanceRate saved = deliveryDistanceRateRepo.save(entity);
//        return toDto(saved);
//    }
//
//    @Override
//    public DeliveryDistanceRateDTO updateDeliveryRate(Long id, DeliveryDistanceRateDTO dto) {
//        validateDto(dto);
//
//        DeliveryDistanceRate existing = deliveryDistanceRateRepo.findById(id)
//                .orElseThrow(() -> new IllegalArgumentException("Delivery distance rate with ID " + id + " not found."));
//
//        deliveryDistanceRateRepo.findAll().stream()
//                .filter(r -> !r.getId().equals(id))
//                .filter(r -> r.getMaxMiles() == dto.getMaxMiles())
//                .findFirst()
//                .ifPresent(r -> {
//                    throw new IllegalArgumentException("Another entry already exists with maxMiles = " + dto.getMaxMiles());
//                });
//
//        Optional<DeliveryDistanceRate> latest = deliveryDistanceRateRepo.findTopByOrderByMaxMilesDesc();
//        if (latest.isPresent()
//                && !existing.getId().equals(latest.get().getId())
//                && dto.getMaxMiles() <= latest.get().getMaxMiles()) {
//            throw new IllegalArgumentException("Updated maxMiles must be greater than the current highest: " + latest.get().getMaxMiles());
//        }
//
//        existing.setMaxMiles(dto.getMaxMiles());
//        existing.setCharge(dto.getCharge());
//
//        DeliveryDistanceRate updated = deliveryDistanceRateRepo.save(existing);
//        return toDto(updated);
//    }
//
//    @Override
//    public void deleteDeliveryRate(Long id) {
//        if (!deliveryDistanceRateRepo.existsById(id)) {
//            throw new IllegalArgumentException("Delivery distance rate with ID " + id + " not found.");
//        }
//        deliveryDistanceRateRepo.deleteById(id);
//    }
//
//    @Override
//    public List<DeliveryDistanceRateDTO> getAllDeliveryRates() {
//        return deliveryDistanceRateRepo.findAll()
//                .stream()
//                .map(this::toDto)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public DeliveryDistanceRateDTO getDeliveryRateById(Long id) {
//        DeliveryDistanceRate rate = deliveryDistanceRateRepo.findById(id)
//                .orElseThrow(() -> new IllegalArgumentException("Delivery distance rate with ID " + id + " not found."));
//        return toDto(rate);
//    }
//
//    private DeliveryDistanceRateDTO toDto(DeliveryDistanceRate rate) {
//        DeliveryDistanceRateDTO dto = new DeliveryDistanceRateDTO();
//        dto.setId(rate.getId());
//        dto.setMaxMiles(rate.getMaxMiles());
//        dto.setCharge(rate.getCharge());
//        return dto;
//    }
//
//    private void validateDto(DeliveryDistanceRateDTO dto) {
//        if (dto == null) {
//            throw new IllegalArgumentException("fields cannot be null.");
//        }
//        if (dto.getMaxMiles() <= 0) {
//            throw new IllegalArgumentException("maxMiles must be greater than 0.");
//        }
//        if (dto.getCharge() == null) {
//            throw new IllegalArgumentException("Charge must not be null.");
//        }
//        if (dto.getCharge().compareTo(BigDecimal.ZERO) < 0) {
//            throw new IllegalArgumentException("Charge must be zero or a positive number.");
//        }
//        if (dto.getCharge().scale() > 2) {
//            throw new IllegalArgumentException("Charge must have at most 2 decimal places.");
//        }
//    }
//}


//====================
package com.rental.serviceimpl;

import com.rental.dto.DeliveryDistanceRateDTO;
import com.rental.entity.DeliveryDistanceRate;
import com.rental.globalexception.DeliveryRateNotFoundException;
import com.rental.globalexception.DuplicateDeliveryRateException;
import com.rental.globalexception.InvalidDeliveryRateException;
import com.rental.repository.DeliveryDistanceRateRepository;
import com.rental.service.DeliveryDistanceRateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class DeliveryDistanceRateServiceImpl implements DeliveryDistanceRateService {

    private final DeliveryDistanceRateRepository deliveryDistanceRateRepo;

    public DeliveryDistanceRateServiceImpl(DeliveryDistanceRateRepository deliveryDistanceRateRepo) {
        this.deliveryDistanceRateRepo = deliveryDistanceRateRepo;
    }

    @Override
    @Transactional 
    public DeliveryDistanceRateDTO createDeliveryRate(DeliveryDistanceRateDTO dto) {
        validateDto(dto);
    
        if (deliveryDistanceRateRepo.existsByMaxMiles(dto.getMaxMiles())) {
            throw new DuplicateDeliveryRateException("Rate for maxMiles = " + dto.getMaxMiles() + " already exists.");
        }

        Optional<DeliveryDistanceRate> latest = deliveryDistanceRateRepo.findTopByOrderByMaxMilesDesc();
        if (latest.isPresent() && dto.getMaxMiles() <= latest.get().getMaxMiles()) {
            throw new InvalidDeliveryRateException("maxMiles must be greater than the current highest: " + latest.get().getMaxMiles());
        }

        DeliveryDistanceRate entity = new DeliveryDistanceRate();
        entity.setMaxMiles(dto.getMaxMiles());
        entity.setCharge(dto.getCharge());

        DeliveryDistanceRate saved = deliveryDistanceRateRepo.save(entity);
        return toDto(saved);
    }

    @Override
    @Transactional
    public DeliveryDistanceRateDTO updateDeliveryRate(Long id, DeliveryDistanceRateDTO dto) {
        validateDto(dto);

        DeliveryDistanceRate current = deliveryDistanceRateRepo.findById(id)
                .orElseThrow(() -> new DeliveryRateNotFoundException("Delivery distance rate with ID " + id + " not found."));

        Optional<DeliveryDistanceRate> duplicateByMaxMiles = deliveryDistanceRateRepo.findByMaxMiles(dto.getMaxMiles());
        if (duplicateByMaxMiles.isPresent() && !duplicateByMaxMiles.get().getId().equals(id)) {
            throw new DuplicateDeliveryRateException("Another entry already exists with maxMiles = " + dto.getMaxMiles());
        }

        // Fetch all ordered by maxMiles
        List<DeliveryDistanceRate> allRates = deliveryDistanceRateRepo.findAllByOrderByMaxMilesAsc();

        DeliveryDistanceRate previous = null;
        DeliveryDistanceRate next = null;

        for (int i = 0; i < allRates.size(); i++) {
            if (allRates.get(i).getId().equals(id)) {
                if (i > 0) previous = allRates.get(i - 1);
                if (i < allRates.size() - 1) next = allRates.get(i + 1);
                break;
            }
        }

        if (previous != null && dto.getMaxMiles() <= previous.getMaxMiles()) {
            throw new InvalidDeliveryRateException("maxMiles must be greater than previous slab: " + previous.getMaxMiles());
        }
        if (next != null && dto.getMaxMiles() >= next.getMaxMiles()) {
            throw new InvalidDeliveryRateException("maxMiles must be less than next slab: " + next.getMaxMiles());
        }

        current.setMaxMiles(dto.getMaxMiles());
        current.setCharge(dto.getCharge());

        DeliveryDistanceRate updated = deliveryDistanceRateRepo.save(current);
        return toDto(updated);
    }

    
    @Override
    @Transactional
    public void deleteDeliveryRate(Long id) {
        if (!deliveryDistanceRateRepo.existsById(id)) {
            throw new DeliveryRateNotFoundException("Delivery distance rate with ID " + id + " not found.");
        }
        deliveryDistanceRateRepo.deleteById(id);
    }

    @Override
    public List<DeliveryDistanceRateDTO> getAllDeliveryRates() {
        return deliveryDistanceRateRepo.findAll()
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public DeliveryDistanceRateDTO getDeliveryRateById(Long id) {
        DeliveryDistanceRate rate = deliveryDistanceRateRepo.findById(id)
                .orElseThrow(() -> new DeliveryRateNotFoundException("Delivery distance rate with ID " + id + " not found."));
        return toDto(rate);
    }

    private DeliveryDistanceRateDTO toDto(DeliveryDistanceRate rate) {
        DeliveryDistanceRateDTO dto = new DeliveryDistanceRateDTO();
        dto.setId(rate.getId());
        dto.setMaxMiles(rate.getMaxMiles());
        dto.setCharge(rate.getCharge());
        return dto;
    }

    private void validateDto(DeliveryDistanceRateDTO dto) {
      
        if (dto == null) {
            throw new InvalidDeliveryRateException("Delivery rate data cannot be null.");
        }
        if (dto.getMaxMiles() <= 0) { 
            throw new InvalidDeliveryRateException("maxMiles must be greater than 0.");
        }
        if (dto.getCharge() == null) {
            throw new InvalidDeliveryRateException("Charge must not be null.");
        }
        if (dto.getCharge().compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidDeliveryRateException("Charge must be zero or a positive number.");
        }
        if (dto.getCharge().scale() > 2) {
            throw new InvalidDeliveryRateException("Charge must have at most 2 decimal places.");
        }
    }
}