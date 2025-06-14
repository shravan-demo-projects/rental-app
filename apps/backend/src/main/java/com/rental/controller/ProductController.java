package com.rental.controller;

import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;
import com.rental.service.ProductService;
import jakarta.validation.Valid;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/product")
public class ProductController {

    @Autowired
    private ProductService productService;

    @PostMapping("/specifications")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Long> addSpecification(@Valid @RequestBody ProductSpecificationDto dto) {
        return productService.addSpecification(dto);
    }

    @PutMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateSpecification(@PathVariable Long id, @Valid @RequestBody ProductSpecificationDto dto) {
        return productService.updateSpecification(id, dto);
    }

    @DeleteMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> deleteSpecification(@PathVariable Long id) {
        return productService.deleteSpecification(id);
    }

    @GetMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ProductSpecificationDto> getSpecification(@PathVariable Long id) {
        return productService.getSpecification(id);
    }

    @PostMapping(value = "/", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> addProduct(
            @RequestPart("productDto") ProductDto dto,
            @RequestPart(value = "files", required = false) MultipartFile[] files) {
  
        return productService.addProduct(dto, files);
    	
    }
    
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateProduct(
            @PathVariable Long id,
            @RequestPart("productDto") ProductDto dto,
            @RequestPart(value = "files", required = false) MultipartFile[] files) {
        return productService.updateProduct(id, dto, files);
    }


    @DeleteMapping("/softdelete/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> softDeleteProduct(@PathVariable Long id) {
        return productService.softDeleteProduct(id);
    }
    
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> deleteProduct(@PathVariable Long id) {
        return productService.deleteProduct(id);
    }

    @PutMapping("/reactivate/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> reactivateProduct(@PathVariable Long id) {
        return productService.reactivateProduct(id);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDto> getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }

//    @GetMapping("/getallproducts")
//    public ResponseEntity<Page<ProductDto>> getAllProducts(
//            @RequestParam(defaultValue = "0") int page,
//            @RequestParam(defaultValue = "10") int size,
//            @RequestParam(defaultValue = "name") String sortBy,
//            @RequestParam(defaultValue = "asc") String sortDir,
//            @RequestParam(required = false) String keyword) {
//        return ResponseEntity.ok(productService.getAllProducts(page, size, sortBy, sortDir, keyword));
//    }
    
    @GetMapping("/getallproducts")
    public ResponseEntity<Page<ProductDto>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam Map<String, String> filters) {

        filters.remove("page");
        filters.remove("size");
        filters.remove("sortBy");
        filters.remove("sortDir");

        Page<ProductDto> products = productService.getAllProducts(page, size, sortBy, sortDir, filters);
        return ResponseEntity.ok(products);
    }
}

