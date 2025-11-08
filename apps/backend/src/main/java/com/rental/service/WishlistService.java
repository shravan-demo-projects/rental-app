package com.rental.service;

import com.rental.dto.WishlistActionDto;
import com.rental.dto.WishlistDto;

public interface WishlistService {
    WishlistDto getWishlistByUserId(Long userId);
    WishlistDto addProductToWishlist(Long userId, WishlistActionDto dto);
    void removeProductFromWishlist(Long userId, Long productId);
}
