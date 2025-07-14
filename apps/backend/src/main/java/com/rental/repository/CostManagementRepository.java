package com.rental.repository;

import com.rental.entity.CostManagement;

import java.util.List;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CostManagementRepository extends JpaRepository<CostManagement, Long> {
    boolean existsByCategory(String category);

	List<CostManagement> findByCategoryIn(Set<String> productCategories);
}
