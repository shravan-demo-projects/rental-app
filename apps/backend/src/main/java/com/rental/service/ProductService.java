package com.rental.service;

import java.util.Map;

import org.springframework.data.domain.Page;

import org.springframework.http.ResponseEntity;

import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;


public interface ProductService {

	    public ResponseEntity<String> addProductSpecifications(ProductSpecificationDto productSpecificationDto);
	
	    public ResponseEntity<String> updateProductSpecifications(Long id,ProductSpecificationDto productSpecificationDto);
	
	    public ResponseEntity<ProductSpecificationDto> getProductSpecifications(Long id);
	
	    public ResponseEntity<String> deleteProductSpecifications(Long id); 
	    
	    public ResponseEntity<String> addProduct(ProductDto productDto);
	    
	    public ResponseEntity<String> updateProduct(Long id, ProductDto productDto);
	
	    public ResponseEntity<String> deleteProduct(Long id);
	    
	    public ResponseEntity<ProductDto> getProduct(Long id);
	    
	    public ResponseEntity<String> reactivateProduct(Long id);
	    
	    public Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, String keyword);
	
	   }
