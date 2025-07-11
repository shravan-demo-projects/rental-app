//package com.rental.controller;
//
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestBody;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//import com.rental.dto.ProductRequest;
//import com.rental.dto.StripeResponse;
//import com.rental.serviceimpl.StripeService;
//
//@RestController
//@RequestMapping("/product/v1")
//public class ProductCheckoutController {
//
//
//    private StripeService stripeService;
//
//    public ProductCheckoutController(StripeService stripeService) {
//        this.stripeService = stripeService;
//    }
//
//    @PostMapping("/checkout")
//    public ResponseEntity<StripeResponse> checkoutProducts(@RequestBody ProductRequest productRequest) {
//        StripeResponse stripeResponse = stripeService.checkoutProducts(productRequest);
//        return ResponseEntity
//                .status(HttpStatus.OK)
//                .body(stripeResponse);
//    }
//    
//    @GetMapping("/success")
//    public String getSuccess(){
//        return "payment successful";
//    }
//
//    @GetMapping("/cancel")
//    public String cancel(){
//        return "payment canceled";
//    }
//}