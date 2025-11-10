package com.rental.controller;
import com.rental.entity.Product;
import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;
import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.globalexception.ResourceNotFoundException;
import com.rental.repository.ProductRepository;
import com.rental.service.ProductService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

@RestController
@RequestMapping("/product")
@Validated
public class ProductController {

    @Autowired
    private ProductService productService;
    @Autowired
    private ProductRepository productRepository;

    @PostMapping("/specifications")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> addSpecification(@Valid @RequestBody ProductSpecificationDto dto) {
        Long specificationId = productService.addSpecification(dto);
        return ResponseBuilder.build(HttpStatus.CREATED, "Specification added successfully.", specificationId);
    }

    @PutMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> updateSpecification(@Valid @PathVariable Long id, @Valid @RequestBody ProductSpecificationDto dto) {
        productService.updateSpecification(id, dto);
        return ResponseBuilder.build(HttpStatus.OK, "Specification updated successfully.", null);
    }

    @DeleteMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> deleteSpecification(@Valid @PathVariable Long id) {
        productService.deleteSpecification(id);
        return ResponseBuilder.build(HttpStatus.OK, "Specification deleted successfully.", null);
    }

    // @PutMapping("/{id}/status")
    // @PreAuthorize("hasAuthority('ADMIN')")
    // public ResponseEntity<?> updateProductStatus(@PathVariable Long id, @RequestParam boolean active) {
    //     Product product = productRepository.findById(id)
    //         .orElseThrow(() -> new RuntimeException("Product not found"));
    //     product.setActive(active);
    //     productRepository.save(product);
    //     return ResponseEntity.ok(Map.of("success", true, "status", active));
    // }

    @GetMapping("/specifications/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> getSpecification(@Valid @PathVariable Long id) {
        ProductSpecificationDto specificationDto = productService.getSpecification(id);
        return ResponseBuilder.build(HttpStatus.OK, "Specification fetched successfully.", specificationDto);
    }

    @PostMapping(value = "/", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> addProduct(
            @Valid @RequestPart("productDto") ProductDto dto,
            @RequestPart(value = "files", required = false) MultipartFile[] files) {
        productService.addProduct(dto, files);
        return ResponseBuilder.build(HttpStatus.CREATED, "Product added successfully.", null);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> updateProduct(
    		@PathVariable Long id,
            @Valid @RequestPart("productDto") ProductDto dto,
            @RequestPart(value = "files", required = false) MultipartFile[] files) {
        productService.updateProduct(id, dto, files);
        return ResponseBuilder.build(HttpStatus.OK, "Product updated successfully.", null);
    }

    @DeleteMapping("/softdelete/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> softDeleteProduct(@Valid @PathVariable Long id) {
        productService.softDeleteProduct(id);
        return ResponseBuilder.build(HttpStatus.OK, "Product marked as inactive.", null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> deleteProduct(@Valid @PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseBuilder.build(HttpStatus.OK, "Product deleted successfully.", null);
    }

    @PutMapping("/reactivate/{id}")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<SuccessResponse> reactivateProduct(@Valid @PathVariable Long id) {
        productService.reactivateProduct(id);
        return ResponseBuilder.build(HttpStatus.OK, "Product reactivated successfully.", null);
    }

    @GetMapping
    public ResponseEntity<List<ProductDto>> listProducts() {
        return ResponseEntity.ok(productService.getAllProductsForUsers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SuccessResponse> getProduct(@Valid @PathVariable Long id) {
        ProductDto productDto = productService.getProduct(id);
        return ResponseBuilder.build(HttpStatus.OK, "Product fetched successfully.", productDto);
    }

    @GetMapping("/getallproducts")
    public ResponseEntity<SuccessResponse> getAllProducts(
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
        return ResponseBuilder.build(HttpStatus.OK, "Products fetched successfully.", products);
    }
    @PatchMapping("/{id}/status")
    // @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<Void> updateStatus(@PathVariable Long id, @RequestBody StatusToggleRequest req) {
        productService.setProductActive(id, req.isActive());
        return ResponseEntity.noContent().build();
    }
    public static class StatusToggleRequest {
        private boolean active;
        public boolean isActive() { return active; }
        public void setActive(boolean active) { this.active = active; }
    }
}