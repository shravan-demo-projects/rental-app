package com.rental.controller;

import com.rental.dto.ResponseBuilder;
import com.rental.dto.SuccessResponse;
import com.rental.dto.WishlistActionDto;
import com.rental.dto.WishlistDto;
import com.rental.entity.User;
import com.rental.repository.UserRepository;
import com.rental.service.WishlistService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/wishlist")
@PreAuthorize("hasAuthority('USER')")
public class WishlistController {

    @Autowired
    private WishlistService wishlistService;

    @Autowired
    private UserRepository userRepository;

    private User getAuthenticatedUser(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    @GetMapping
    public ResponseEntity<SuccessResponse> getMyWishlist(@AuthenticationPrincipal UserDetails userDetails) {
        User user = getAuthenticatedUser(userDetails);
        WishlistDto wishlist = wishlistService.getWishlistByUserId(user.getId());
        return ResponseBuilder.build(HttpStatus.OK, "Wishlist fetched successfully.", wishlist);
    }

    @PostMapping("/add")
    public ResponseEntity<SuccessResponse> addProductToMyWishlist(@AuthenticationPrincipal UserDetails userDetails,
                                                                @Valid @RequestBody WishlistActionDto dto) {
        User user = getAuthenticatedUser(userDetails);
        WishlistDto updatedWishlist = wishlistService.addProductToWishlist(user.getId(), dto);
        return ResponseBuilder.build(HttpStatus.CREATED, "Product added to wishlist.", updatedWishlist);
    }

    @DeleteMapping("/remove/{productId}")
    public ResponseEntity<SuccessResponse> removeProductFromMyWishlist(@AuthenticationPrincipal UserDetails userDetails,
                                                                       @PathVariable Long productId) {
        User user = getAuthenticatedUser(userDetails);
        wishlistService.removeProductFromWishlist(user.getId(), productId);
        return ResponseBuilder.build(HttpStatus.OK, "Product removed from wishlist.", null);
    }
}