package com.rental.controller;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;
import com.rental.serviceimpl.ProductServiceImpl;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/products")
public class ProductController {

    @Autowired
    private ProductServiceImpl productService;

    @PostMapping("/specifications")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> addProductSpecifications(@Valid @RequestBody ProductSpecificationDto productSpecificationDto) {
        return productService.addProductSpecifications(productSpecificationDto);
    }

    @PutMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateProductSpecifications(@PathVariable Long id,@Valid @RequestBody ProductSpecificationDto productSpecificationDto) {
        return productService.updateProductSpecifications(id, productSpecificationDto);
    }

    @DeleteMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> deleteProductSpecifications(@PathVariable Long id) {
        return productService.deleteProductSpecifications(id);
    }

    @GetMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ProductSpecificationDto> getProductSpecifications(@PathVariable Long id) {
        return productService.getProductSpecifications(id);
    }

    //---------------------------

    @PostMapping("/product")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> addProduct(@Valid @RequestBody ProductDto productDto) {
        return productService.addProduct(productDto);
    }

    @PutMapping("/product/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> updateProduct(@PathVariable Long id, @Valid @RequestBody ProductDto productDto) {
        return productService.updateProduct(id, productDto);
    }

    @DeleteMapping("/product/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> deleteProduct(@PathVariable Long id) {
        return productService.deleteProduct(id);
    }
    
    @PutMapping("/reactivate/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<String> reactivateProduct(@PathVariable Long id) {
        return productService.reactivateProduct(id);
    }

    @GetMapping("/product/{id}")
    public ResponseEntity<ProductDto> getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }
    
    @GetMapping("/getallproducts")
    public ResponseEntity<Page<ProductDto>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir,
            @RequestParam(required = false) String keyword
    ) {
        Page<ProductDto> products = productService.getAllProducts(page, size, sortBy, sortDir, keyword);
        return ResponseEntity.ok(products);
    }
   
    
}
