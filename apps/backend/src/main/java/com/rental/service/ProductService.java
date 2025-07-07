//package com.rental.service;
//import java.util.Map;
//
//import org.springframework.data.domain.Page;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.multipart.MultipartFile;
//
//import com.rental.dto.ProductDto;
//import com.rental.dto.ProductSpecificationDto;
//
//
//public interface ProductService {
//	
//	   public ResponseEntity<String> updateProduct(Long id, ProductDto dto, MultipartFile[] files);
//	    
//	    public ResponseEntity<ProductDto> getProduct(Long id);
//	    
//	    public ResponseEntity<String> reactivateProduct(Long id);
//	    
//	    Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, Map<String, String> filters);
//	    
//	    public ResponseEntity<Long> addSpecification(ProductSpecificationDto dto);
//	    
//	    public ResponseEntity<String> updateSpecification(Long id, ProductSpecificationDto dto);
//	    
//	    public ResponseEntity<String> deleteSpecification(Long id);
//	    
//	    public ResponseEntity<ProductSpecificationDto> getSpecification(Long id);
//	    
//	    public ResponseEntity<String> softDeleteProduct(Long id);
//	    
//	    public ResponseEntity<String> addProduct(ProductDto dto, MultipartFile[] files);
//
//		public ResponseEntity<String> deleteProduct(Long id);
//
//	    
//	   }
package com.rental.service;

import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;
import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;

public interface ProductService {

    void updateProduct(Long id, ProductDto dto, MultipartFile[] files);

    ProductDto getProduct(Long id);

    void reactivateProduct(Long id);

    Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, Map<String, String> filters);

    Long addSpecification(ProductSpecificationDto dto);

    void updateSpecification(Long id, ProductSpecificationDto dto);

    void deleteSpecification(Long id);

    ProductSpecificationDto getSpecification(Long id);

    void softDeleteProduct(Long id);

    void addProduct(ProductDto dto, MultipartFile[] files);

    void deleteProduct(Long id);
}