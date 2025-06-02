package com.rental.serviceimpl;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;
import com.rental.entity.Product;
import com.rental.entity.ProductSpecification;
import com.rental.repository.ProductRepository;
import com.rental.repository.ProductSpecificationRepository;
import com.rental.service.ProductService;

import jakarta.transaction.Transactional;
@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);

    @Autowired 
    private ProductRepository productRepo;
    
    @Autowired 
    private ProductSpecificationRepository specRepo;

    @Value("${file.upload-dir}")
    private String uploadDir;


    @Override
    public ResponseEntity<Long> addSpecification(ProductSpecificationDto dto) {
    	ProductSpecification specification=mapToEntity(dto);
        specRepo.save(specification);
        logger.info("Specification added.");
        return ResponseEntity.status(HttpStatus.CREATED).body(specification.getId());
    }

    @Override
    public ResponseEntity<String> updateSpecification(Long id, ProductSpecificationDto dto) {
        return specRepo.findById(id)
                .map(spec -> {
                    updateSpec(spec, dto);
                    specRepo.save(spec);
                    logger.info("Specification {} updated.", id);
                    return ResponseEntity.ok("Specification updated successfully.");
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Specification not found."));
    }

    @Override
    public ResponseEntity<String> deleteSpecification(Long id) {
        if (!specRepo.existsById(id)) {
            logger.warn("Specification {} not found.", id);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Specification not found.");
        }
        specRepo.deleteById(id);
        logger.info("Specification {} deleted.", id);
        return ResponseEntity.ok("Specification deleted successfully.");
    }

    @Override
    public ResponseEntity<ProductSpecificationDto> getSpecification(Long id) {
        return specRepo.findById(id)
                .map(spec -> ResponseEntity.ok(mapToDto(spec)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @Override
    public ResponseEntity<String> addProduct(ProductDto dto) {
        return specRepo.findById(dto.getSpecificationId())
                .map(spec -> {
                    Product product = mapToEntity(dto);
                    product.setSpecification(spec);
                    product.setCreatedAt(LocalDateTime.now());
                    product.setUpdatedAt(LocalDateTime.now());
                    product.setIsActive(true);
                    productRepo.save(product);
                    logger.info("Product {} added.", product.getId());
                    return ResponseEntity.status(HttpStatus.CREATED).body("Product added successfully.");
                })
                .orElseGet(() -> ResponseEntity.badRequest().body("Specification not found."));
    }

    @Override
    public ResponseEntity<String> updateProduct(Long id, ProductDto dto) {
        return productRepo.findById(id)
                .map(product -> {
                    updateProduct(product, dto);
                    if (dto.getSpecificationId() != null) {
                        specRepo.findById(dto.getSpecificationId())
                                .ifPresent(product::setSpecification);
                    }
                    product.setUpdatedAt(LocalDateTime.now());
                    productRepo.save(product);
                    logger.info("Product {} updated.", id);
                    return ResponseEntity.ok("Product updated successfully.");
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found."));
    }

    @Override
    @Transactional
    public ResponseEntity<String> softDeleteProduct(Long id) {
        return productRepo.findById(id)
                .map(product -> {
                    if (!Boolean.TRUE.equals(product.getIsActive())) {
                        return ResponseEntity.badRequest().body("Product is already inactive.");
                    }
                    product.setIsActive(false);
                    productRepo.save(product);
                    logger.info("Product {} soft-deleted.", id);
                    return ResponseEntity.ok("Product marked as inactive.");
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found."));
    }

    @Override
    @Transactional
    public ResponseEntity<String> reactivateProduct(Long id) {
        return productRepo.findById(id)
                .map(product -> {
                    if (Boolean.TRUE.equals(product.getIsActive())) {
                        return ResponseEntity.badRequest().body("Product is already active.");
                    }
                    product.setIsActive(true);
                    productRepo.save(product);
                    logger.info("Product {} reactivated.", id);
                    return ResponseEntity.ok("Product reactivated successfully.");
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found."));
    }

    @Override
    public ResponseEntity<ProductDto> getProduct(Long id) {
        return productRepo.findById(id)
                .map(product -> ResponseEntity.ok(mapToDto(product)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @Override
    public Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, String keyword) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortDir), sortBy));
        Page<Product> products = (keyword != null && !keyword.isBlank()) ? productRepo.search(keyword, pageable) : productRepo.findAll(pageable);
        return products.map(this::mapToDto);
    }

    @Override
    public ResponseEntity<?> uploadProductImages(Long productId, MultipartFile[] files) {
        Optional<Product> productOpt = productRepo.findById(productId);
        if (productOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found.");
        }

        Product product = productOpt.get();

        if (files == null || files.length == 0) {
            return ResponseEntity.badRequest().body("No files uploaded.");
        }

        List<String> imageUrls = new ArrayList<>();

        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue;
            }

            String originalFilename = file.getOriginalFilename();
            String fileExtension = getFileExtension(originalFilename).toLowerCase();

            if (!fileExtension.equals("jpg") && !fileExtension.equals("jpeg") && !fileExtension.equals("png")) {
                return ResponseEntity.badRequest().body("Invalid file format. Only JPG and PNG are allowed.");
            }

            try {
                String newFilename = UUID.randomUUID().toString() + "." + fileExtension;
                

                File dir = new File(uploadDir);
                if (!dir.exists()) {
                    dir.mkdirs();
                }

                File destination = new File(uploadDir + newFilename);
                file.transferTo(destination);

                String imageUrl = "/images/" + newFilename;
                imageUrls.add(imageUrl);

            } catch (IOException e) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("Error uploading files: " + e.getMessage());
            }
        }

        if (!imageUrls.isEmpty()) {
            Set<String> existingImages = product.getImages() != null ? product.getImages() : new HashSet<>();
            existingImages.addAll(imageUrls);
            product.setImages(existingImages);
            product.setUpdatedAt(LocalDateTime.now());
            productRepo.save(product);
        }

        return ResponseEntity.ok(Map.of("images", imageUrls));
    }

    private String getFileExtension(String filename) {
        return filename.substring(filename.lastIndexOf(".") + 1);
    }


    private ProductSpecification mapToEntity(ProductSpecificationDto dto) {
        ProductSpecification spec = new ProductSpecification();
        spec.setWeightCapacity(dto.getWeightCapacity());
        spec.setColor(dto.getColor());
        spec.setFrameMaterial(dto.getFrameMaterial());
        spec.setUpholsteryMaterial(dto.getUpholsteryMaterial());
        spec.setArmType(dto.getArmType());
        spec.setSeatDimensions(dto.getSeatDimensions());
        spec.setSeatHeight(dto.getSeatHeight());
        spec.setBackDimensions(dto.getBackDimensions());
        spec.setFoldedDimensions(dto.getFoldedDimensions());
        spec.setRearWheelSize(dto.getRearWheelSize());
        spec.setFrontWheelSize(dto.getFrontWheelSize());
        spec.setLockType(dto.getLockType());
        spec.setFootrestAdjustable(dto.getFootrestAdjustable());
        spec.setSeatBeltIncluded(dto.getSeatBeltIncluded());
        spec.setStoragePouchSize(dto.getStoragePouchSize());
        spec.setWarranty(dto.getWarranty());
        spec.setCountryOfOrigin(dto.getCountryOfOrigin());
        return spec;
    }

    private ProductSpecificationDto mapToDto(ProductSpecification spec) {
        ProductSpecificationDto dto = new ProductSpecificationDto();
        dto.setWeightCapacity(spec.getWeightCapacity());
        dto.setColor(spec.getColor());
        dto.setFrameMaterial(spec.getFrameMaterial());
        dto.setUpholsteryMaterial(spec.getUpholsteryMaterial());
        dto.setArmType(spec.getArmType());
        dto.setSeatDimensions(spec.getSeatDimensions());
        dto.setSeatHeight(spec.getSeatHeight());
        dto.setBackDimensions(spec.getBackDimensions());
        dto.setFoldedDimensions(spec.getFoldedDimensions());
        dto.setRearWheelSize(spec.getRearWheelSize());
        dto.setFrontWheelSize(spec.getFrontWheelSize());
        dto.setLockType(spec.getLockType());
        dto.setFootrestAdjustable(spec.getFootrestAdjustable());
        dto.setSeatBeltIncluded(spec.getSeatBeltIncluded());
        dto.setStoragePouchSize(spec.getStoragePouchSize());
        dto.setWarranty(spec.getWarranty());
        dto.setCountryOfOrigin(spec.getCountryOfOrigin());
        return dto;
    }

    private Product mapToEntity(ProductDto dto) {
        Product product = new Product();
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setBrand(dto.getBrand());
        product.setCategory(dto.getCategory());
        product.setSku(dto.getSku());
        product.setTags(dto.getTags());
        product.setImages(dto.getImages());
        
        
        product.setPrice(dto.getPrice());
        product.setDiscountPercentage(dto.getDiscountPercentage());
        
        product.setStockQuantity(dto.getStockQuantity());
        product.setAvailableQuantity(dto.getAvailableQuantity());
        product.setIsActive(dto.getIsActive());
        return product;
    }

    private ProductDto mapToDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setBrand(product.getBrand());
        dto.setCategory(product.getCategory());
        dto.setSku(product.getSku());
        dto.setTags(product.getTags());
        dto.setImages(product.getImages());
        
        
        dto.setPrice(product.getPrice());
        dto.setDiscountPercentage(product.getDiscountPercentage());
        dto.setFinalPrice(product.getFinalPrice());
        
        
        dto.setStockQuantity(product.getStockQuantity());
        dto.setAvailableQuantity(product.getAvailableQuantity());
        dto.setIsActive(product.getIsActive());
        if (product.getSpecification() != null) {
            dto.setSpecificationId(product.getSpecification().getId());
            dto.setProductSpecificationDto(mapToDto(product.getSpecification()));
        }
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());
        return dto;
    }

    private void updateSpec(ProductSpecification spec, ProductSpecificationDto dto) {
        spec.setWeightCapacity(dto.getWeightCapacity());
        spec.setColor(dto.getColor());
        spec.setFrameMaterial(dto.getFrameMaterial());
        spec.setUpholsteryMaterial(dto.getUpholsteryMaterial());
        spec.setArmType(dto.getArmType());
        spec.setSeatDimensions(dto.getSeatDimensions());
        spec.setSeatHeight(dto.getSeatHeight());
        spec.setBackDimensions(dto.getBackDimensions());
        spec.setFoldedDimensions(dto.getFoldedDimensions());
        spec.setRearWheelSize(dto.getRearWheelSize());
        spec.setFrontWheelSize(dto.getFrontWheelSize());
        spec.setLockType(dto.getLockType());
        spec.setFootrestAdjustable(dto.getFootrestAdjustable());
        spec.setSeatBeltIncluded(dto.getSeatBeltIncluded());
        spec.setStoragePouchSize(dto.getStoragePouchSize());
        spec.setWarranty(dto.getWarranty());
        spec.setCountryOfOrigin(dto.getCountryOfOrigin());
    }


    private void updateProduct(Product product, ProductDto dto) {
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setBrand(dto.getBrand());
        product.setCategory(dto.getCategory());
        product.setSku(dto.getSku());
        product.setTags(dto.getTags());
        product.setImages(dto.getImages());
        
        product.setPrice(dto.getPrice());
        product.setDiscountPercentage(dto.getDiscountPercentage());
        
        product.setStockQuantity(dto.getStockQuantity());
        product.setAvailableQuantity(dto.getAvailableQuantity());
    }

	
	
}

