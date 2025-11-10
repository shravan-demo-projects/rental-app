package com.rental.repository;

import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.rental.entity.Product;
import java.util.List;

import jakarta.transaction.Transactional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>,JpaSpecificationExecutor<Product>{

	@Query("SELECT DISTINCT p.category FROM Product p WHERE p.category IS NOT NULL")
    Set<String> findDistinctCategories();

	    @Modifying
	    @Transactional
	    @Query(value = "DELETE FROM store_product_map WHERE store_id = :storeId", nativeQuery = true)
	    void deleteMappingsForStore(@Param("storeId") Long storeId);

	List<Product> findByActiveTrue(); 
		boolean existsBySku(String sku);
	

}