//package com.rental.serviceimpl;
//
//import com.rental.dto.CostManagementDTO;
//import com.rental.entity.CostManagement;
//import com.rental.repository.CostManagementRepository;
//import com.rental.service.CostManagementService;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.stereotype.Service;
//
//import java.util.List;
//import java.util.stream.Collectors;
//
//@Service
//public class CostManagementServiceImpl implements CostManagementService {
//
//    @Autowired
//    private CostManagementRepository costManagementRepo;
//
//    @Override
//    public CostManagementDTO createCost(CostManagementDTO dto) {
//        if (costManagementRepo.existsByCategory(dto.getCategory())) {
//            throw new RuntimeException("Category already exists: " + dto.getCategory());
//        }
//
//        CostManagement entity = new CostManagement();
//        entity.setCategory(dto.getCategory());
//        entity.setSecurityDeposit(dto.getSecurityDeposit());
//
//        CostManagement saved = costManagementRepo.save(entity);
//        return mapToDTO(saved);
//    }
//
//    @Override
//    public List<CostManagementDTO> getAllCosts() {
//        return costManagementRepo.findAll()
//                .stream()
//                .map(this::mapToDTO)
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public CostManagementDTO updateCost(Long id, CostManagementDTO dto) {
//        CostManagement existing = costManagementRepo.findById(id)
//                .orElseThrow(() -> new RuntimeException("Cost config not found with ID: " + id));
//
//        boolean isCategoryTakenByOther = costManagementRepo.existsByCategory(dto.getCategory()) &&
//                                         !existing.getCategory().equalsIgnoreCase(dto.getCategory());
//
//        if (isCategoryTakenByOther) {
//            throw new RuntimeException("Another config already exists with category: " + dto.getCategory());
//        }
//
//        existing.setCategory(dto.getCategory());
//        existing.setSecurityDeposit(dto.getSecurityDeposit());
//
//        CostManagement updated = costManagementRepo.save(existing);
//        return mapToDTO(updated);
//    }
//
//    @Override
//    public void deleteCost(Long id) {
//        if (!costManagementRepo.existsById(id)) {
//            throw new RuntimeException("Cannot delete. Cost config not found with ID: " + id);
//        }
//        costManagementRepo.deleteById(id);
//    }
//    
//    private CostManagementDTO mapToDTO(CostManagement entity) {
//        CostManagementDTO dto = new CostManagementDTO();
//        dto.setId(entity.getId());
//        dto.setCategory(entity.getCategory());
//        dto.setSecurityDeposit(entity.getSecurityDeposit());
//        return dto;
//    }
//}


package com.rental.serviceimpl;

import com.rental.dto.CostManagementDTO;
import com.rental.entity.CostManagement;
import com.rental.repository.CostManagementRepository;
import com.rental.repository.ProductRepository;
import com.rental.service.CostManagementService;
import com.rental.globalexception.CostConfigurationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CostManagementServiceImpl implements CostManagementService {

	@Autowired
    private CostManagementRepository costManagementRepo;

	@Autowired
	private ProductRepository productRepo;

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