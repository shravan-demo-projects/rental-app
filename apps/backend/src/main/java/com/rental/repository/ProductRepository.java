package com.rental.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.rental.entity.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>,JpaSpecificationExecutor<Product>{

//	  @Query("SELECT p FROM Product p WHERE " +
//	           "LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
//	           "LOWER(p.brand) LIKE LOWER(CONCAT('%', :keyword, '%'))")
//	    Page<Product> search(@Param("keyword") String keyword, Pageable pageable);
	
}