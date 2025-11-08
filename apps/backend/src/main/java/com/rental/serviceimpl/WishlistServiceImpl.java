package com.rental.serviceimpl;

import com.rental.dto.ProductDto;
import com.rental.dto.WishlistActionDto;
import com.rental.dto.WishlistDto;
import com.rental.entity.Product;
import com.rental.entity.User;
import com.rental.entity.Wishlist;
import com.rental.globalexception.ProductNotFoundException;
import com.rental.globalexception.UserNotFoundException;
import com.rental.globalexception.WishlistNotFoundException;
import com.rental.repository.ProductRepository;
import com.rental.repository.UserRepository;
import com.rental.repository.WishlistRepository;
import com.rental.service.WishlistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@Transactional
public class WishlistServiceImpl implements WishlistService {

    @Autowired
    private WishlistRepository wishlistRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public WishlistDto getWishlistByUserId(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
        Wishlist wishlist = wishlistRepository.findByUserId(user.getId())
                .orElseGet(() -> createWishlist(user));
        return toDto(wishlist);
    }

    @Override
    public WishlistDto addProductToWishlist(Long userId, WishlistActionDto actionDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
        Product product = productRepository.findById(actionDto.getProductId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found with ID: " + actionDto.getProductId()));

        Wishlist wishlist = wishlistRepository.findByUserId(user.getId())
                .orElseGet(() -> createWishlist(user));

        wishlist.getProducts().add(product);
        Wishlist updatedWishlist = wishlistRepository.save(wishlist);
        return toDto(updatedWishlist);
    }

    @Override
    public void removeProductFromWishlist(Long userId, Long productId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found with ID: " + userId));
        Wishlist wishlist = wishlistRepository.findByUserId(user.getId())
                .orElseThrow(() -> new WishlistNotFoundException("Wishlist not found for user with ID: " + userId));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with ID: " + productId));

        if (wishlist.getProducts().contains(product)) {
            wishlist.getProducts().remove(product);
            wishlistRepository.save(wishlist);
        }
    }

    private Wishlist createWishlist(User user) {
        Wishlist newWishlist = new Wishlist();
        newWishlist.setUser(user);
        return wishlistRepository.save(newWishlist);
    }

    private WishlistDto toDto(Wishlist wishlist) {
        WishlistDto dto = new WishlistDto();
        dto.setId(wishlist.getId());
        dto.setUserId(wishlist.getUser().getId());
        dto.setCreatedAt(wishlist.getCreatedAt());
        dto.setUpdatedAt(wishlist.getUpdatedAt());
        dto.setProducts(wishlist.getProducts().stream()
                .map(this::toProductDto)
                .collect(Collectors.toSet()));
        return dto;
    }

    private ProductDto toProductDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setProductId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setBrand(product.getBrand());
        dto.setCategory(product.getCategory());
        dto.setPrice(product.getPrice());
        dto.setImages(product.getImages());
        // Map other fields as needed
        return dto;
    }
}
