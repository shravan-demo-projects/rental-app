//package com.rental.serviceimpl;
//
//import com.rental.dto.ProductRequest;
//import com.rental.dto.StripeResponse;
//import com.stripe.Stripe;
//import com.stripe.exception.StripeException;
//import com.stripe.model.checkout.Session;
//import com.stripe.param.checkout.SessionCreateParams;
//
//import org.slf4j.Logger;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//
//@Service
//public class StripeService {
//
//    @Value("${stripe.secretKey}")
//    private String secretKey;
//
//    
//    private static final Logger logger=org.slf4j.LoggerFactory.getLogger(StripeService.class);
//    
//        public StripeResponse checkoutProducts(ProductRequest productRequest) {
//           
//            Stripe.apiKey = secretKey;
//
//            SessionCreateParams.LineItem.PriceData.ProductData productData =
//                    SessionCreateParams.LineItem.PriceData.ProductData.builder()
//                            .setName(productRequest.getName())
//                            .build();
//
//            SessionCreateParams.LineItem.PriceData priceData =
//                    SessionCreateParams.LineItem.PriceData.builder()
//                            .setCurrency(productRequest.getCurrency() != null ? productRequest.getCurrency() : "USD")
//                            .setUnitAmount(productRequest.getAmount())
//                            .setProductData(productData)
//                            .build();
//
//            SessionCreateParams.LineItem lineItem =
//                    SessionCreateParams
//                            .LineItem.builder()
//                            .setQuantity(productRequest.getQuantity())
//                            .setPriceData(priceData)
//                            .build();
//
//            SessionCreateParams params =
//                    SessionCreateParams.builder()
//                            .setMode(SessionCreateParams.Mode.PAYMENT)
//                            .setSuccessUrl("http://localhost:8080/product/v1/success")
//                            .setCancelUrl("http://localhost:8080/product/v1/cancel")
//                            .addLineItem(lineItem)
//                            .build();
//            
//            Session session = null;
//            try {
//                session = Session.create(params);
//            } catch (StripeException e) {
//               logger.error(e.getMessage());
//            }
//
//            return StripeResponse
//                    .builder()
//                    .status("SUCCESS")
//                    .message("Payment session created ")
//                    .sessionId(session.getId())
//                    .sessionUrl(session.getUrl())
//                    .build();
//        }
//
//}