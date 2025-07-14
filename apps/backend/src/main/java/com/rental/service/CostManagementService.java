package com.rental.service;

import com.rental.dto.CostManagementDTO;

import java.util.List;
import java.util.Set;


public interface CostManagementService {
    CostManagementDTO createCost(CostManagementDTO dto);
    List<CostManagementDTO> getAllCosts();
    CostManagementDTO updateCost(Long id, CostManagementDTO dto);
    public void deleteCost(Long id);
    public Set<String> getAllProductCategories();
    

}
