package com.rental.service;

import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;
import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;
import java.util.List;

public interface ProductService {

    void updateProduct(Long id, ProductDto dto, MultipartFile[] files);

    ProductDto getProduct(Long id);

    ProductDto getProductDto(Long id);

    List<ProductDto> getAllProductsForUsers(); 

    void setProductActive(Long productId, boolean active);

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