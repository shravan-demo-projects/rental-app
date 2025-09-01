package com.rental.serviceimpl;

import com.rental.dto.CostManagementDTO;
import com.rental.entity.CostManagement;
import com.rental.repository.CostManagementRepository;
import com.rental.repository.ProductRepository;
import com.rental.service.CostManagementService;
import com.rental.globalexception.CostConfigurationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CostManagementServiceImpl implements CostManagementService {

	@Autowired
    private CostManagementRepository costManagementRepo;

	@Autowired
	private ProductRepository productRepo;
	
	private static final Logger log=LoggerFactory.getLogger(CostManagementServiceImpl.class);

    @Override
    public CostManagementDTO createCost(CostManagementDTO dto) {
        if (costManagementRepo.existsByCategory(dto.getCategory())) {
            throw new CostConfigurationException("Category already exists: " + dto.getCategory());
        }

        CostManagement entity = new CostManagement();
        entity.setCategory(dto.getCategory());
        entity.setSecurityDeposit(dto.getSecurityDeposit());

        CostManagement saved = costManagementRepo.save(entity);
        return mapToDTO(saved);
    }

    @Override
    public List<CostManagementDTO> getAllCosts() {
        return costManagementRepo.findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }
    
//    @Override
//    public List<CostManagementDTO> getAllCosts() {
//        List<CostManagement> entities = costManagementRepo.findAll();
//
//        if (entities == null || entities.isEmpty()) {
//            log.warn("No CostManagement records found in database.");
//            return Collections.emptyList(); // Or throw custom exception if required
//        }
//
//        return entities.stream()
//                .filter(Objects::nonNull) // prevent accidental null entries
//                .map(this::mapToDTO)
//                .filter(Objects::nonNull) // ensure DTO mapping worked
//                .collect(Collectors.toList());
//    }


    @Override
    public CostManagementDTO updateCost(Long id, CostManagementDTO dto) {
        CostManagement existing = costManagementRepo.findById(id)
                .orElseThrow(() -> new CostConfigurationException("Cost config not found with ID: " + id));

        boolean isCategoryTakenByOther = costManagementRepo.existsByCategory(dto.getCategory()) &&
                                         !existing.getCategory().equalsIgnoreCase(dto.getCategory());

        if (isCategoryTakenByOther) {
            throw new CostConfigurationException("Another config already exists with category: " + dto.getCategory());
        }

        existing.setCategory(dto.getCategory());
        existing.setSecurityDeposit(dto.getSecurityDeposit());

        CostManagement updated = costManagementRepo.save(existing);
        return mapToDTO(updated);
    }

    @Override
    public void deleteCost(Long id) {
        if (!costManagementRepo.existsById(id)) {
            throw new CostConfigurationException("Cannot delete. Cost config not found with ID: " + id);
        }
        costManagementRepo.deleteById(id);
    }

    public Set<String> getAllProductCategories() {
        return productRepo.findDistinctCategories();
    }
    
    private CostManagementDTO mapToDTO(CostManagement entity) {
        CostManagementDTO dto = new CostManagementDTO();
        dto.setId(entity.getId());
        dto.setCategory(entity.getCategory());
        dto.setSecurityDeposit(entity.getSecurityDeposit());
        return dto;
    }
}