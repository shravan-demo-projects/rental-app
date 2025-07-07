//package com.rental.serviceimpl;

//
//import java.io.IOException;
//import java.time.LocalDateTime;
//import java.util.HashSet;
//import java.util.Map;
//import java.util.Set;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.data.domain.Page;
//import org.springframework.data.domain.PageRequest;
//import org.springframework.data.domain.Pageable;
//import org.springframework.data.domain.Sort;
//import org.springframework.data.jpa.domain.Specification;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.stereotype.Service;
//import org.springframework.web.multipart.MultipartFile;
//import com.rental.dto.ProductDto;
//import com.rental.dto.ProductSpecificationDto;
//import com.rental.entity.Product;
//import com.rental.entity.ProductSpecification;
//import com.rental.repository.ProductRepository;
//import com.rental.repository.ProductSpecificationRepository;
//import com.rental.service.ProductFilterSpecification;
//import com.rental.service.ProductService;
//import jakarta.transaction.Transactional;
//import java.math.BigDecimal;
//
//@Service
//public class ProductServiceImpl implements ProductService {
//
//    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);
//
//    @Autowired 
//    private ProductRepository productRepo;
//
//    @Autowired 
//    private ProductSpecificationRepository specRepo;
//    
//    @Autowired
//    private S3Service s3Service; 
//
//    @Override
//    public ResponseEntity<Long> addSpecification(ProductSpecificationDto dto) {
//
//        ProductSpecification specification = mapToEntity(dto);
//        specRepo.save(specification);
//        logger.info("Specification added.");
//        return ResponseEntity.status(HttpStatus.CREATED).body(specification.getId());
//    }
//
//    @Override
//    public ResponseEntity<String> updateSpecification(Long id, ProductSpecificationDto dto) {
//        return specRepo.findById(id)
//                .map(spec -> {
//                    updateSpec(spec, dto);
//                    specRepo.save(spec);
//                    logger.info("Specification {} updated.", id);
//                    return ResponseEntity.ok("Specification updated successfully.");
//                })
//                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Specification not found."));
//    }
//
//    @Override
//    public ResponseEntity<String> deleteSpecification(Long id) {
//        if (!specRepo.existsById(id)) {
//            logger.warn("Specification {} not found.", id);
//            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Specification not found.");
//        }
//        specRepo.deleteById(id);
//        logger.info("Specification {} deleted.", id);
//        return ResponseEntity.ok("Specification deleted successfully.");
//    }
//
//    @Override
//    public ResponseEntity<ProductSpecificationDto> getSpecification(Long id) {
//        return specRepo.findById(id)
//                .map(spec -> ResponseEntity.ok(mapToDto(spec)))
//                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
//    }
//    
//    @Override
//    @Transactional
//    public ResponseEntity<String> addProduct(ProductDto dto, MultipartFile[] files) {
//        return specRepo.findById(dto.getSpecificationId())
//                .map(spec -> {
//                    Product product = mapToEntity(dto);
//                    product.setSpecification(spec);
//                    product.setCreatedAt(LocalDateTime.now());
//                    product.setUpdatedAt(LocalDateTime.now());
//                    product.setIsActive(true);
//
//                    Set<String> allImages = dto.getImages() != null ? new HashSet<>(dto.getImages()) : new HashSet<>();
//
//                    if (files != null && files.length > 0) {
//                        for (MultipartFile file : files) {
//                            if (!file.isEmpty()) {
//                                String originalFilename = file.getOriginalFilename();
//                                String extension = getFileExtension(originalFilename).toLowerCase();
//                                if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
//                                    return ResponseEntity.badRequest().body("Invalid file format: " + extension);
//                                }
//                                try {
//                                    String imageUrl = s3Service.uploadFile(file, "product-images");
//                                    allImages.add(imageUrl);
//                                } catch (IOException e) {
//                                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                                            .body("File upload error: " + e.getMessage());
//                                }
//                            }
//                        }
//                    }
//
//                    product.setImages(allImages);
//                    productRepo.save(product);
//                    logger.info("Product '{}' added with images.", product.getName());
//                    return ResponseEntity.status(HttpStatus.CREATED).body("Product added successfully.");
//                })
//                .orElseGet(() -> ResponseEntity.badRequest().body("Specification not found"));
//    }
//
//    private String getFileExtension(String filename) {
//        return filename.substring(filename.lastIndexOf('.') + 1);
//    }
//
//    @Override
//    @Transactional
//    public ResponseEntity<String> updateProduct(Long id, ProductDto dto, MultipartFile[] files) {
//        return productRepo.findById(id)
//                .map(product -> {
//                    updateProduct(product, dto);
//
//                    Set<String> updatedImages = dto.getImages() != null ? new HashSet<>(dto.getImages()) : new HashSet<>();
//                    if (files != null && files.length > 0) {
//                        for (MultipartFile file : files) {
//                            if (!file.isEmpty()) {
//                                try {
//                                    String extension = getFileExtension(file.getOriginalFilename());
//                                    if (!extension.equals("jpg") && !extension.equals("jpeg") && !extension.equals("png")) {
//                                        return ResponseEntity.badRequest().body("Invalid file format: " + extension);
//                                    }
//                                    
//                                    String imageUrl = s3Service.uploadFile(file, "product-images");
//                                    updatedImages.add(imageUrl);
//                                } catch (IOException e) {
//                                    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                                            .body("File upload failed: " + e.getMessage());
//                                }
//                            }
//                        }
//                    }
//
//                    product.setImages(updatedImages);
//                    product.setUpdatedAt(LocalDateTime.now());
//                    productRepo.save(product);
//                    return ResponseEntity.ok("Product updated successfully.");
//                })
//                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found."));
//    }
//    
//    @Override
//    @Transactional
//    public ResponseEntity<String> softDeleteProduct(Long id) {
//        return productRepo.findById(id)
//                .map(product -> {
//                    if (!Boolean.TRUE.equals(product.getIsActive())) {
//                        return ResponseEntity.badRequest().body("Product is already inactive.");
//                    }
//                    product.setIsActive(false);
//                    productRepo.save(product);
//                    logger.info("Product {} soft-deleted.", id);
//                    return ResponseEntity.ok("Product marked as inactive.");
//                })
//                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found."));
//    }
//
//    @Override
//    @Transactional
//	public ResponseEntity<String> deleteProduct(Long id) {
//		
//    	Product product =productRepo.findById(id).orElseThrow(()-> new RuntimeException("Product Not Found"));
//    	
//    	productRepo.delete(product);
//    	
//    	return new ResponseEntity<String>("Product Deleted Successfully",HttpStatus.OK);
//    	
//	}
//    
//    @Override
//    @Transactional
//    public ResponseEntity<String> reactivateProduct(Long id) {
//        return productRepo.findById(id)
//                .map(product -> {
//                    if (Boolean.TRUE.equals(product.getIsActive())) {
//                        return ResponseEntity.badRequest().body("Product is already active.");
//                    }
//                    product.setIsActive(true);
//                    productRepo.save(product);
//                    logger.info("Product {} reactivated.", id);
//                    return ResponseEntity.ok("Product reactivated successfully.");
//                })
//                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Product not found."));
//    }
//
//    @Override
//    public ResponseEntity<ProductDto> getProduct(Long id) {
//        return productRepo.findById(id)
//                .map(product -> ResponseEntity.ok(mapToDto(product)))
//                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
//    }
//
//    
//    @Override
//    public Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, Map<String, String> filters) {
//        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortDir), sortBy));
//        Specification<Product> spec = ProductFilterSpecification.getFilteredProducts(filters);
//        Page<Product> products = productRepo.findAll(spec, pageable);
//        return products.map(this::mapToDto);
//    }
//
//    
//
//    private ProductSpecification mapToEntity(ProductSpecificationDto dto) {
//        ProductSpecification spec = new ProductSpecification();
//        updateSpec(spec, dto);
//        return spec;
//    }
//
//    private ProductSpecificationDto mapToDto(ProductSpecification spec) {
//        ProductSpecificationDto dto = new ProductSpecificationDto();
//       
//        dto.setSpecificationsId(spec.getId());
//        dto.setWeightCapacity(spec.getWeightCapacity());
//        dto.setColor(spec.getColor());
//        dto.setFrameMaterial(spec.getFrameMaterial());
//        dto.setUpholsteryMaterial(spec.getUpholsteryMaterial());
//        dto.setArmType(spec.getArmType());
//        dto.setSeatDimensions(spec.getSeatDimensions());
//        dto.setSeatHeight(spec.getSeatHeight());
//        dto.setBackDimensions(spec.getBackDimensions());
//        dto.setFoldedDimensions(spec.getFoldedDimensions());
//        dto.setRearWheelSize(spec.getRearWheelSize());
//        dto.setFrontWheelSize(spec.getFrontWheelSize());
//        dto.setLockType(spec.getLockType());
//        dto.setFootrestAdjustable(spec.getFootrestAdjustable());
//        dto.setSeatBeltIncluded(spec.getSeatBeltIncluded());
//        dto.setStoragePouchSize(spec.getStoragePouchSize());
//        dto.setWarranty(spec.getWarranty());
//        dto.setCountryOfOrigin(spec.getCountryOfOrigin());
//        return dto;
//    }
//
//    private Product mapToEntity(ProductDto dto) {
//        Product product = new Product();
//        updateProduct(product, dto);
//        return product;
//    }
//
//    private ProductDto mapToDto(Product product) {
//        ProductDto dto = new ProductDto();
//
//        dto.setProductId(product.getId());
//        dto.setName(product.getName());
//        dto.setDescription(product.getDescription());
//        dto.setBrand(product.getBrand());
//        dto.setCategory(product.getCategory());
//        dto.setSku(product.getSku());
//        dto.setTags(product.getTags());
//        dto.setImages(product.getImages());
//        dto.setPrice(product.getPrice());
//        dto.setDiscountPercentage(product.getDiscountPercentage());
//        dto.setFinalPrice(product.getFinalPrice());
//        dto.setStockQuantity(product.getStockQuantity());
//        dto.setAvailableQuantity(product.getAvailableQuantity());
//        dto.setIsActive(product.getIsActive());
//        if (product.getSpecification() != null) {
//            dto.setSpecificationId(product.getSpecification().getId());
//            dto.setProductSpecificationDto(mapToDto(product.getSpecification()));
//        }
//        dto.setCreatedAt(product.getCreatedAt());
//        dto.setUpdatedAt(product.getUpdatedAt());
//        return dto;
//    }
//
//    private void updateSpec(ProductSpecification spec, ProductSpecificationDto dto) {
//        spec.setWeightCapacity(dto.getWeightCapacity());
//        spec.setColor(dto.getColor());
//        spec.setFrameMaterial(dto.getFrameMaterial());
//        spec.setUpholsteryMaterial(dto.getUpholsteryMaterial());
//        spec.setArmType(dto.getArmType());
//        spec.setSeatDimensions(dto.getSeatDimensions());
//        spec.setSeatHeight(dto.getSeatHeight());
//        spec.setBackDimensions(dto.getBackDimensions());
//        spec.setFoldedDimensions(dto.getFoldedDimensions());
//        spec.setRearWheelSize(dto.getRearWheelSize());
//        spec.setFrontWheelSize(dto.getFrontWheelSize());
//        spec.setLockType(dto.getLockType());
//        spec.setFootrestAdjustable(dto.getFootrestAdjustable());
//        spec.setSeatBeltIncluded(dto.getSeatBeltIncluded());
//        spec.setStoragePouchSize(dto.getStoragePouchSize());
//        spec.setWarranty(dto.getWarranty());
//        spec.setCountryOfOrigin(dto.getCountryOfOrigin());
//    }
//
//    private void updateProduct(Product product, ProductDto dto) {
//        dto.setProductId(product.getId());
//        product.setName(dto.getName());
//        product.setDescription(dto.getDescription());
//        product.setBrand(dto.getBrand());
//        product.setCategory(dto.getCategory());
//        product.setSku(dto.getSku());
//        product.setTags(dto.getTags());
//        product.setImages(dto.getImages());
//        product.setPrice(dto.getPrice());
//        product.setDiscountPercentage(dto.getDiscountPercentage());
//
//        BigDecimal finalPrice=calculateFinalPrice(dto.getPrice(),dto.getDiscountPercentage());
//        product.setFinalPrice(finalPrice);
//
//        product.setStockQuantity(dto.getStockQuantity());
//        
//        Integer availableQuantity=calculateAvailableQuantity(dto.getStockQuantity(),dto.getAvailableQuantity());
//        
//        product.setAvailableQuantity(availableQuantity);
//    }
//
//	
//	private Integer calculateAvailableQuantity(Integer stockQuantity, Integer availableQuantity) {
//	    if (availableQuantity == null && stockQuantity != null) {
//	        return stockQuantity;
//	    }
//	    return availableQuantity;
//	}
//
//
//	private BigDecimal calculateFinalPrice(BigDecimal price, BigDecimal discountPercentage) {
//	    if (price != null && discountPercentage != null) {
//	        BigDecimal discountAmount = price.multiply(discountPercentage).divide(BigDecimal.valueOf(100));
//	        return price.subtract(discountAmount);
//	    }
//	    return price != null ? price : BigDecimal.ZERO;
//	}
//
//	
//}
package com.rental.serviceimpl;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.rental.dto.ProductDto;
import com.rental.dto.ProductSpecificationDto;
import com.rental.entity.Product;
import com.rental.entity.ProductSpecification;
import com.rental.repository.ProductRepository;
import com.rental.repository.ProductSpecificationRepository;
import com.rental.service.ProductFilterSpecification;
import com.rental.service.ProductService;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode; // Import RoundingMode
import java.util.Optional;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);

    @Autowired
    private ProductRepository productRepo;

    @Autowired
    private ProductSpecificationRepository specRepo;

    @Autowired
    private S3Service s3Service;

    @Override
    public Long addSpecification(ProductSpecificationDto dto) {
        ProductSpecification specification = mapToEntity(dto);
        specRepo.save(specification);
        logger.info("Specification added with ID: {}.", specification.getId());
        return specification.getId();
    }

    @Override
    public void updateSpecification(Long id, ProductSpecificationDto dto) {
        ProductSpecification spec = specRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Specification not found.")); // Replace with custom exception
        updateSpec(spec, dto);
        specRepo.save(spec);
        logger.info("Specification {} updated.", id);
    }

    @Override
    public void deleteSpecification(Long id) {
        if (!specRepo.existsById(id)) {
            logger.warn("Specification {} not found.", id);
            throw new RuntimeException("Specification not found."); // Replace with custom exception
        }
        specRepo.deleteById(id);
        logger.info("Specification {} deleted.", id);
    }

    @Override
    public ProductSpecificationDto getSpecification(Long id) {
        return specRepo.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new RuntimeException("Specification not found.")); // Replace with custom exception
    }

    @Override
    @Transactional
    public void addProduct(ProductDto dto, MultipartFile[] files) {
        ProductSpecification spec = specRepo.findById(dto.getSpecificationId())
                .orElseThrow(() -> new RuntimeException("Specification not found.")); // Replace with custom exception

        Product product = mapToEntity(dto);
        product.setSpecification(spec);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        product.setIsActive(true);

        Set<String> allImages = dto.getImages() != null ? new HashSet<>(dto.getImages()) : new HashSet<>();

        if (files != null && files.length > 0) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String originalFilename = file.getOriginalFilename();
                    String extension = getFileExtension(originalFilename);
                    if (!extension.equalsIgnoreCase("jpg") && !extension.equalsIgnoreCase("jpeg") && !extension.equalsIgnoreCase("png")) {
                        throw new RuntimeException("Invalid file format: " + extension + ". Only JPG, JPEG, PNG are allowed."); // Replace with custom exception
                    }
                    try {
                        String imageUrl = s3Service.uploadFile(file, "product-images");
                        allImages.add(imageUrl);
                    } catch (IOException e) {
                        logger.error("File upload error for product '{}': {}", dto.getName(), e.getMessage());
                        throw new RuntimeException("File upload error: " + e.getMessage()); // Replace with custom exception
                    }
                }
            }
        }

        product.setImages(allImages);
        productRepo.save(product);
        logger.info("Product '{}' added with images.", product.getName());
    }

    private String getFileExtension(String filename) {
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex > 0 && lastDotIndex < filename.length() - 1) {
            return filename.substring(lastDotIndex + 1);
        }
        return "";
    }

    @Override
    @Transactional
    public void updateProduct(Long id, ProductDto dto, MultipartFile[] files) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found.")); // Replace with custom exception

        updateProduct(product, dto);

        Set<String> updatedImages = dto.getImages() != null ? new HashSet<>(dto.getImages()) : new HashSet<>();
        if (files != null && files.length > 0) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String extension = getFileExtension(file.getOriginalFilename());
                    if (!extension.equalsIgnoreCase("jpg") && !extension.equalsIgnoreCase("jpeg") && !extension.equalsIgnoreCase("png")) {
                        throw new RuntimeException("Invalid file format: " + extension + ". Only JPG, JPEG, PNG are allowed."); // Replace with custom exception
                    }
                    try {
                        String imageUrl = s3Service.uploadFile(file, "product-images");
                        updatedImages.add(imageUrl);
                    } catch (IOException e) {
                        logger.error("File upload error for product ID '{}': {}", id, e.getMessage());
                        throw new RuntimeException("File upload failed: " + e.getMessage()); // Replace with custom exception
                    }
                }
            }
        }

        product.setImages(updatedImages);
        product.setUpdatedAt(LocalDateTime.now());
        productRepo.save(product);
        logger.info("Product {} updated.", id);
    }

    @Override
    @Transactional
    public void softDeleteProduct(Long id) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found.")); // Replace with custom exception

        if (!Boolean.TRUE.equals(product.getIsActive())) {
            throw new RuntimeException("Product is already inactive."); // Replace with custom exception
        }
        product.setIsActive(false);
        productRepo.save(product);
        logger.info("Product {} soft-deleted.", id);
    }

    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found.")); // Keep existing exception for now

        productRepo.delete(product);
        logger.info("Product {} deleted permanently.", id);
    }

    @Override
    @Transactional
    public void reactivateProduct(Long id) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found.")); // Replace with custom exception

        if (Boolean.TRUE.equals(product.getIsActive())) {
            throw new RuntimeException("Product is already active."); // Replace with custom exception
        }
        product.setIsActive(true);
        productRepo.save(product);
        logger.info("Product {} reactivated.", id);
    }

    @Override
    public ProductDto getProduct(Long id) {
        return productRepo.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new RuntimeException("Product not found.")); // Replace with custom exception
    }

    @Override
    public Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, Map<String, String> filters) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.fromString(sortDir), sortBy));
        Specification<Product> spec = ProductFilterSpecification.getFilteredProducts(filters);
        Page<Product> products = productRepo.findAll(spec, pageable);
        return products.map(this::mapToDto);
    }

    private ProductSpecification mapToEntity(ProductSpecificationDto dto) {
        ProductSpecification spec = new ProductSpecification();
        updateSpec(spec, dto);
        return spec;
    }

    private ProductSpecificationDto mapToDto(ProductSpecification spec) {
        ProductSpecificationDto dto = new ProductSpecificationDto();
        dto.setSpecificationsId(spec.getId());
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
        updateProduct(product, dto);
        return product;
    }

    private ProductDto mapToDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setProductId(product.getId());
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
        product.setPrice(dto.getPrice());
        product.setDiscountPercentage(dto.getDiscountPercentage());

        BigDecimal finalPrice = calculateFinalPrice(dto.getPrice(), dto.getDiscountPercentage());
        product.setFinalPrice(finalPrice);

        product.setStockQuantity(dto.getStockQuantity());

        Integer availableQuantity = calculateAvailableQuantity(dto.getStockQuantity(), dto.getAvailableQuantity());

        product.setAvailableQuantity(availableQuantity);
    }

    private Integer calculateAvailableQuantity(Integer stockQuantity, Integer availableQuantity) {
        if (availableQuantity == null && stockQuantity != null) {
            return stockQuantity;
        }
        return availableQuantity;
    }

    private BigDecimal calculateFinalPrice(BigDecimal price, BigDecimal discountPercentage) {
        if (price != null && discountPercentage != null) {
            if (discountPercentage.compareTo(BigDecimal.ZERO) == 0) {
                return price;
            }
            // Using the recommended divide method with scale and RoundingMode enum
            BigDecimal discountAmount = price.multiply(discountPercentage)
                                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP); // Assuming 2 decimal places for currency
            return price.subtract(discountAmount);
        }
        return price != null ? price : BigDecimal.ZERO;
    }
}