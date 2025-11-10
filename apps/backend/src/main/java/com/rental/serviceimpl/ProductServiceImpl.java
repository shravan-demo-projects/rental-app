package com.rental.serviceimpl;

import java.io.IOException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import com.rental.entity.StoreLocation;
import com.rental.globalexception.FileUploadException;
import com.rental.globalexception.InvalidFileFormatException;
import com.rental.globalexception.ResourceNotFoundException;
import com.rental.globalexception.SkuAlreadyExistException;
import com.rental.globalexception.SpecificationNotFoundException;
import com.rental.globalexception.StoreNotFoundException;
import com.rental.repository.ProductRepository;
import com.rental.repository.ProductSpecificationRepository;
import com.rental.repository.StoreLocationRepository;
import com.rental.service.ProductFilterSpecification;
import com.rental.service.ProductService;
import jakarta.transaction.Transactional;
// import com.rental.dto.ProductDto;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);
    private ModelMapper modelMapper;

    @Autowired
    private ProductRepository productRepo;

    @Autowired
    private ProductSpecificationRepository specRepo;
    
    @Autowired
    private StoreLocationRepository storeRepo;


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
    public void setProductActive(Long productId, boolean active) {
        Product product = productRepo.findById(productId)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
        product.setActive(active);
        productRepo.save(product);
    }

    @Override
    public ProductDto getProductDto(Long id) {
        Product p = productRepo.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
        ProductDto dto = modelMapper.map(p, ProductDto.class);
        // Add derived field for UI convenience:
        dto.setAvailabilityStatus(p.isActive() ? "AVAILABLE" : "IN_REPAIR");
        return dto;
    }

    @Override
    public List<ProductDto> getAllProductsForUsers() {
        List<Product> all = productRepo.findAll(); // return all but with active flag
        return all.stream().map(p -> {
            ProductDto dto = modelMapper.map(p, ProductDto.class);
            dto.setAvailabilityStatus(p.isActive() ? "AVAILABLE" : "IN_REPAIR");
            return dto;
        }).collect(Collectors.toList());
    }



    @Override
    public void updateSpecification(Long id, ProductSpecificationDto dto) {
        ProductSpecification spec = specRepo.findById(id)
                .orElseThrow(() -> new SpecificationNotFoundException("Specification not found."));
        updateSpec(spec, dto);
        specRepo.save(spec);
        logger.info("Specification {} updated.", id);
    }

    @Override
    public void deleteSpecification(Long id) {
        if (!specRepo.existsById(id)) {
            logger.warn("Specification {} not found.", id);
            throw new SpecificationNotFoundException("Specification not found.");
        }
        specRepo.deleteById(id);
        logger.info("Specification {} deleted.", id);
    }

    @Override
    public ProductSpecificationDto getSpecification(Long id) {
        return specRepo.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new SpecificationNotFoundException("Specification not found."));
    }

    @Override
    @Transactional
    public void addProduct(ProductDto dto, MultipartFile[] files) {
    	
    	// ✅ Check if SKU already exists
        if (productRepo.existsBySku(dto.getSku())) {
            throw new SkuAlreadyExistException("SKU '" + dto.getSku() + "' already exists.");
        }
    	
    	
        ProductSpecification spec = specRepo.findById(dto.getSpecificationId())
                .orElseThrow(() -> new SpecificationNotFoundException("Specification not found."));

        Product product = mapToEntity(dto);
        product.setSpecification(spec);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());
        product.setActive(true);

        Set<String> allImages = dto.getImages() != null ? new HashSet<>(dto.getImages()) : new HashSet<>();

        
     // ✅ VALIDATION FIX: Require at least one file or existing image URL
        if ((files == null || files.length == 0) && allImages.isEmpty()) {
            throw new IllegalArgumentException("At least one image file or image URL is required.");
        }
        
        
        if (files != null && files.length > 0) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String originalFilename = file.getOriginalFilename();
                    String extension = getFileExtension(originalFilename);
                    if (!extension.equalsIgnoreCase("jpg") && !extension.equalsIgnoreCase("jpeg") && !extension.equalsIgnoreCase("png")) {
                        throw new InvalidFileFormatException("Invalid file format: " + extension + ". Only JPG, JPEG, PNG are allowed.");
                    }
                    try {
                        String imageUrl = s3Service.uploadFile(file, "product-images");
                        allImages.add(imageUrl);
                    } catch (IOException e) {
                        logger.error("File upload error for product '{}': {}", dto.getName(), e.getMessage());
                        throw new FileUploadException("File upload error: " + e.getMessage());
                    }
                }
            }
        }

        product.setImages(allImages);
        attachStores(product, dto.getStoreIds());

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
    	
    	
    	// ✅ Check if SKU already exists
        if (productRepo.existsBySku(dto.getSku())) {
            throw new SkuAlreadyExistException("SKU '" + dto.getSku() + "' already exists.");
        }
    	
    	
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found."));

        updateProduct(product, dto);

        Set<String> updatedImages = dto.getImages() != null ? new HashSet<>(dto.getImages()) : new HashSet<>();
        if (files != null && files.length > 0) {
            for (MultipartFile file : files) {
                if (!file.isEmpty()) {
                    String extension = getFileExtension(file.getOriginalFilename());
                    if (!extension.equalsIgnoreCase("jpg") && !extension.equalsIgnoreCase("jpeg") && !extension.equalsIgnoreCase("png")) {
                        throw new RuntimeException("Invalid file format: " + extension + ". Only JPG, JPEG, PNG are allowed.");
                    }
                    try {
                        String imageUrl = s3Service.uploadFile(file, "product-images");
                        updatedImages.add(imageUrl);
                    } catch (IOException e) {
                        logger.error("File upload error for product ID '{}': {}", id, e.getMessage());
                        throw new RuntimeException("File upload failed: " + e.getMessage());
                    }
                }
            }
        }
        
        if (dto.getImages() != null || (files != null && files.length > 0)) {
            product.setImages(updatedImages);
        }
        attachStores(product, dto.getStoreIds());
        product.setUpdatedAt(LocalDateTime.now());
        
        productRepo.save(product);
        logger.info("Product {} updated.", id);
    }
    
    
    private void attachStores(Product product, Set<Long> storeIds) {
        if (storeIds == null) {
            return; 
        }
        if (storeIds.isEmpty()) {
            product.getStores().clear();
            return;
        }
        List<StoreLocation> stores = storeRepo.findAllById(storeIds);
        if (stores.size() != storeIds.size()) {
            throw new StoreNotFoundException("One or more storeIds are invalid.");
        }
        product.getStores().clear();
        product.getStores().addAll(stores);
    }
    
    @Override
    @Transactional
    public void softDeleteProduct(Long id) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found."));

        if (!Boolean.TRUE.equals(product.isActive())) {
            throw new RuntimeException("Product is already inactive.");
        }
        product.setActive(false);
        productRepo.save(product);
        logger.info("Product {} soft-deleted.", id);
    }
    
    @Override
    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found."));

        productRepo.delete(product);
        logger.info("Product {} deleted permanently.", id);
    }

    @Override
    @Transactional
    public void reactivateProduct(Long id) {
        Product product = productRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found."));

        if (Boolean.TRUE.equals(product.isActive())) {
            throw new RuntimeException("Product is already active."); 
        }
        product.setActive(true);
        productRepo.save(product);
        logger.info("Product {} reactivated.", id);
    }

    @Override
    public ProductDto getProduct(Long id) {
        return productRepo.findById(id)
                .map(this::mapToDto)
                .orElseThrow(() -> new RuntimeException("Product not found.")); 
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
        dto.setStockQuantity(product.getStockQuantity());
        dto.setAvailableQuantity(product.getAvailableQuantity());
        dto.setIsActive(product.isActive());
        if (product.getSpecification() != null) {
            dto.setSpecificationId(product.getSpecification().getId());
            dto.setProductSpecificationDto(mapToDto(product.getSpecification()));
        }
        dto.setStoreIds(
        	    product.getStores() == null ? Collections.emptySet() :
        	    product.getStores().stream().map(StoreLocation::getId).collect(java.util.stream.Collectors.toSet())
        	);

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
    	
        if (dto.getName() != null) product.setName(dto.getName());
        if (dto.getDescription() != null) product.setDescription(dto.getDescription());
        if (dto.getBrand() != null) product.setBrand(dto.getBrand());
        if (dto.getCategory() != null) product.setCategory(dto.getCategory());
        if (dto.getSku() != null) product.setSku(dto.getSku());
        if (dto.getTags() != null) product.setTags(dto.getTags());
        if (dto.getPrice() != null) product.setPrice(dto.getPrice());
        if (dto.getStockQuantity() != null) product.setStockQuantity(dto.getStockQuantity());
        
        Integer availableQuantity = calculateAvailableQuantity(dto.getStockQuantity(), dto.getAvailableQuantity());
        if (availableQuantity != null) product.setAvailableQuantity(availableQuantity);
    }
    

    private Integer calculateAvailableQuantity(Integer stockQuantity, Integer availableQuantity) {
        if (availableQuantity == null && stockQuantity != null) {
            return stockQuantity;
        }
        return availableQuantity;
    }

 
}