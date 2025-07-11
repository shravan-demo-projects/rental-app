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