package com.rental.serviceimpl;

import com.rental.dto.ProductDto;


import com.rental.dto.ProductSpecificationDto;
import com.rental.entity.Product;
import com.rental.entity.ProductSpecification;
import com.rental.repository.ProductRepository;
import com.rental.repository.ProductSpecificationRepository;
import com.rental.service.ProductService;

import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);

    @Autowired
    private ProductSpecificationRepository productSpecificationRepo;

    @Autowired
    private ProductRepository productRepo;
    
    @Override
    public ResponseEntity<String> addProductSpecifications(ProductSpecificationDto dto) {
        ProductSpecification specification = mapDtoToEntity(dto);
        productSpecificationRepo.save(specification);
        logger.info("Product Specifications added successfully.");
        return new ResponseEntity<>("Product Specifications added successfully", HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<String> updateProductSpecifications(Long id, ProductSpecificationDto dto) {
        Optional<ProductSpecification> optionalSpec = productSpecificationRepo.findById(id);
        if (optionalSpec.isEmpty()) {
            logger.warn("Product Specifications with ID {} not found for update.", id);
            return new ResponseEntity<>("Product Specifications not found", HttpStatus.NOT_FOUND);
        }

        ProductSpecification spec = optionalSpec.get();
        updateEntityWithDto(spec, dto);
        productSpecificationRepo.save(spec);
        logger.info("Product Specifications with ID {} updated.", id);
        return new ResponseEntity<>("Product Specifications updated successfully", HttpStatus.OK);
    }

    @Override
    public ResponseEntity<String> deleteProductSpecifications(Long id) {
        if (!productSpecificationRepo.existsById(id)) {
            logger.warn("Product Specifications with ID {} not found for deletion.", id);
            return new ResponseEntity<>("Product Specifications not found", HttpStatus.NOT_FOUND);
        }

        productSpecificationRepo.deleteById(id);
        logger.info("Product Specifications with ID {} deleted.", id);
        return new ResponseEntity<>("Product Specifications deleted successfully", HttpStatus.OK);
    }

    @Override
    public ResponseEntity<ProductSpecificationDto> getProductSpecifications(Long id) {
        Optional<ProductSpecification> optionalSpec = productSpecificationRepo.findById(id);
        if (optionalSpec.isEmpty()) {
            logger.warn("Product Specifications with ID {} not found.", id);
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        ProductSpecificationDto dto = mapEntityToDto(optionalSpec.get());
        logger.info("Product Specifications with ID {} retrieved.", id);
        return new ResponseEntity<>(dto, HttpStatus.OK);
    }


    @Override
    public ResponseEntity<String> addProduct(ProductDto dto) {
        if (dto.getSpecificationId() == null) {
            logger.warn("Specification ID is required for product.");
            return new ResponseEntity<>("Specification ID is required", HttpStatus.BAD_REQUEST);
        }

        Optional<ProductSpecification> specOpt = productSpecificationRepo.findById(dto.getSpecificationId());
        if (specOpt.isEmpty()) {
            logger.warn("Specification ID {} not found.", dto.getSpecificationId());
            return new ResponseEntity<>("Specification not found", HttpStatus.BAD_REQUEST);
        }

        Product product = mapDtoToEntity(dto);
        
        ProductSpecification specification = specOpt.get();
        product.setSpecification(specification);
        
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());

        productRepo.save(product);
        logger.info("Product added with ID {}", product.getId());
        return new ResponseEntity<>("Product added successfully", HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<String> updateProduct(Long id, ProductDto dto) {
        Optional<Product> productOpt = productRepo.findById(id);
        if (productOpt.isEmpty()) {
            logger.warn("Product with ID {} not found.", id);
            return new ResponseEntity<>("Product not found", HttpStatus.NOT_FOUND);
        }

        Product product = productOpt.get();
        updateEntityWithDto(product, dto);

        if (dto.getSpecificationId() != null) {
            Optional<ProductSpecification> specOpt = productSpecificationRepo.findById(dto.getSpecificationId());
            if (specOpt.isEmpty()) {
                logger.warn("Specification ID {} not found.", dto.getSpecificationId());
                return new ResponseEntity<>("Specification not found", HttpStatus.BAD_REQUEST);
            }
            product.setSpecification(specOpt.get());
        }

        product.setUpdatedAt(LocalDateTime.now());
        productRepo.save(product);
        logger.info("Product with ID {} updated.", id);
        return new ResponseEntity<>("Product updated successfully", HttpStatus.OK);
    }
    
    @Override
    public ResponseEntity<ProductDto> getProduct(Long id) {
        Optional<Product> productOpt = productRepo.findById(id);
        if (productOpt.isEmpty()) {
            logger.warn("Product with ID {} not found.", id);
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        ProductDto dto = mapEntityToDto(productOpt.get());
        logger.info("Product with ID {} retrieved.", id);
        return new ResponseEntity<>(dto, HttpStatus.OK);
    }

    
    @Transactional
    @Override
    public ResponseEntity<String> deleteProduct(Long id) {
        Optional<Product> optionalProduct = productRepo.findById(id);

        if (optionalProduct.isEmpty()) {
            logger.warn("Product with ID {} not found.", id);
            return new ResponseEntity<>("Product not found", HttpStatus.NOT_FOUND);
        }

        Product product = optionalProduct.get();

        if (Boolean.FALSE.equals(product.getIsActive())) {
            logger.info("Product with ID {} is already inactive.", id);
            return new ResponseEntity<>("Product is already inactive", HttpStatus.BAD_REQUEST);
        }

        product.setIsActive(false);
        productRepo.save(product); 

        logger.info("Product with ID {} marked as inactive (soft deleted).", id);
        return new ResponseEntity<>("Product deleted (marked as inactive) successfully", HttpStatus.OK);
    }

    
    @Transactional
    public ResponseEntity<String> reactivateProduct(Long id) {
        Optional<Product> productOptional = productRepo.findById(id);
        if (productOptional.isEmpty()) {
            return new ResponseEntity<>("Product not found", HttpStatus.NOT_FOUND);
        }

        Product product = productOptional.get();

        if (Boolean.TRUE.equals(product.getIsActive())) {
            return new ResponseEntity<>("Product is already active", HttpStatus.BAD_REQUEST);
        }

        product.setIsActive(true);
        productRepo.save(product);
        
        return new ResponseEntity<>("Product reactivated successfully", HttpStatus.OK);
    }
    
    public Page<ProductDto> getAllProducts(int page, int size, String sortBy, String sortDir, String keyword) {
        Sort sort = sortDir.equalsIgnoreCase("desc") ?
                Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Product> productPage;
        if (keyword != null && !keyword.trim().isEmpty()) {
            productPage = productRepo.search(keyword.trim(), pageable);
        } else {
            productPage = productRepo.findAll(pageable);
        }

        return productPage.map(this::mapEntityToDto1);
    }
    
    private ProductDto mapEntityToDto1(Product product) {
        ProductDto dto = new ProductDto();

      
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setBrand(product.getBrand());
        dto.setCategory(product.getCategory());
        dto.setSku(product.getSku());

        
        dto.setTags(product.getTags());  
        dto.setImages(product.getImages());  

       
        dto.setPriceOriginal(product.getPriceOriginal());
        dto.setPriceDiscounted(product.getPriceDiscounted());

       
        dto.setStockQuantity(product.getStockQuantity());
        dto.setAvailableQuantity(product.getAvailableQuantity());

       
        dto.setSpecificationId(product.getSpecification().getId());

       
        if (product.getSpecification() != null) {
            ProductSpecification spec = product.getSpecification();
            ProductSpecificationDto specDto = new ProductSpecificationDto();

            specDto.setWeightCapacity(spec.getWeightCapacity());
            specDto.setColor(spec.getColor());
            specDto.setFrameMaterial(spec.getFrameMaterial());
            specDto.setUpholsteryMaterial(spec.getUpholsteryMaterial());
            specDto.setArmType(spec.getArmType());
            specDto.setSeatDimensions(spec.getSeatDimensions());
            specDto.setSeatHeight(spec.getSeatHeight());
            specDto.setBackDimensions(spec.getBackDimensions());
            specDto.setFoldedDimensions(spec.getFoldedDimensions());
            specDto.setRearWheelSize(spec.getRearWheelSize());
            specDto.setFrontWheelSize(spec.getFrontWheelSize());
            specDto.setLockType(spec.getLockType());
            specDto.setFootrestAdjustable(spec.getFootrestAdjustable());
            specDto.setSeatBeltIncluded(spec.getSeatBeltIncluded());
            specDto.setStoragePouchSize(spec.getStoragePouchSize());
            specDto.setWarranty(spec.getWarranty());
            specDto.setCountryOfOrigin(spec.getCountryOfOrigin());

            dto.setProductSpecificationDto(specDto);
        }

     
        dto.setIsActive(product.getIsActive());
        dto.setCreatedAt(product.getCreatedAt());
        dto.setUpdatedAt(product.getUpdatedAt());

        return dto;
    }


    
    

    private ProductSpecification mapDtoToEntity(ProductSpecificationDto dto) {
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

    private ProductSpecificationDto mapEntityToDto(ProductSpecification spec) {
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

    private Product mapDtoToEntity(ProductDto dto) {
        Product product = new Product();
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setBrand(dto.getBrand());
        product.setCategory(dto.getCategory());
        product.setSku(dto.getSku());
        product.setTags(dto.getTags());
        product.setImages(dto.getImages());
        product.setPriceOriginal(dto.getPriceOriginal());
        product.setPriceDiscounted(dto.getPriceDiscounted());
        product.setStockQuantity(dto.getStockQuantity());
        product.setAvailableQuantity(dto.getAvailableQuantity());
        product.setIsActive(dto.getIsActive());
        return product;
    }

    private ProductDto mapEntityToDto(Product product) {
        ProductDto dto = new ProductDto();
        
   
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setBrand(product.getBrand());
        dto.setCategory(product.getCategory());
        dto.setSku(product.getSku());
        dto.setTags(product.getTags());
        dto.setImages(product.getImages());
        dto.setPriceOriginal(product.getPriceOriginal());
        dto.setPriceDiscounted(product.getPriceDiscounted());
        dto.setStockQuantity(product.getStockQuantity());
        dto.setAvailableQuantity(product.getAvailableQuantity());
        dto.setIsActive(product.getIsActive());
        dto.setSpecificationId(product.getSpecification() != null ? product.getSpecification().getId() : null);
        if (product.getSpecification() != null) {
            dto.setProductSpecificationDto(mapEntityToDto(product.getSpecification()));
        }
       
        return dto;
    }

    private void updateEntityWithDto(ProductSpecification spec, ProductSpecificationDto dto) {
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

    private void updateEntityWithDto(Product product, ProductDto dto) {
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setBrand(dto.getBrand());
        product.setCategory(dto.getCategory());
        product.setSku(dto.getSku());
        product.setTags(dto.getTags());
        product.setImages(dto.getImages());
        product.setPriceOriginal(dto.getPriceOriginal());
        product.setPriceDiscounted(dto.getPriceDiscounted());
        product.setStockQuantity(dto.getStockQuantity());
        product.setAvailableQuantity(dto.getAvailableQuantity());
        product.setIsActive(dto.getIsActive());
        
        
       
    }
}

