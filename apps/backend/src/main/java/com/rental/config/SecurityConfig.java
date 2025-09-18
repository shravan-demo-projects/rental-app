package com.rental.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth

                // ---------------- Swagger ----------------
                .requestMatchers(
                        "/v3/api-docs/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html"
                ).permitAll()

                // ---------------- Static/Images ----------------
                .requestMatchers("/about-us-images/**").permitAll()
                .requestMatchers("/product-images/**").permitAll()
                .requestMatchers("/barcodes/**").permitAll()
                .requestMatchers("/delivery-proofs/**").permitAll()
//                .requestMatchers(HttpMethod.GET, "/favicon.ico").permitAll()
//                .requestMatchers(HttpMethod.GET, "/static/**").permitAll()

                // Simple health/demo
                .requestMatchers(HttpMethod.GET, "/hello").permitAll()

                // ---------------- Authentication ----------------
                .requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
                .requestMatchers(HttpMethod.GET,  "/auth/verify-token").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/resend-verification").permitAll()

                // ---------------- Contact-Us ----------------
                .requestMatchers(HttpMethod.POST,   "/contact-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/contact-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/contact-us").permitAll()
                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()

                // ---------------- About-Us ----------------
                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,  "/about-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET,  "/about-us").permitAll()

                // ---------------- Profile ----------------
                .requestMatchers(HttpMethod.GET, "/profile/me").permitAll()
                .requestMatchers(HttpMethod.POST, "/profile/resend-email-change").permitAll()
                .requestMatchers(HttpMethod.PUT, "/profile/update").permitAll()
                .requestMatchers(HttpMethod.PUT, "/profile/change-password").permitAll()
                .requestMatchers(HttpMethod.GET, "/auth/verify-updated-email").permitAll()

                // ---------------- Product ----------------
                .requestMatchers(HttpMethod.POST,   "/product/").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/product/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/product/reactivate/{id}").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.POST,   "/product/specifications").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/product/specifications/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET,    "/product/specifications/{id}").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.GET, "/product/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/product/getallproducts").permitAll()

                // ---------------- User ----------------
                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()

                // ---------------- Cart ----------------
                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET,  "/cart/user/items").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")

                .requestMatchers(HttpMethod.PUT,    "/cart/update/{cartItemId}").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()
                .requestMatchers(HttpMethod.POST,   "/cart/guest/add").permitAll()
                .requestMatchers(HttpMethod.GET,    "/cart/guest/items").permitAll()

                // ---------------- Driver ----------------
                .requestMatchers(HttpMethod.POST,   "/drivers/driver/").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/drivers/driver/{driverId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.POST,   "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()

                // ---------------- Store ----------------
                .requestMatchers(HttpMethod.POST,   "/stores/addstore").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,    "/stores/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/stores/getallstores").permitAll()
                .requestMatchers(HttpMethod.GET, "/stores/{id}").permitAll()

                // ---------------- Delivery Addresses ----------------
                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/user").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/user/{userId}").hasAuthority("USER")
                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/{addressId}").hasAuthority("USER")
                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/merge").hasAuthority("USER")

                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/guest/{addressId}").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/guest").permitAll()
                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/guest").permitAll()

                // ---------------- Rentals (common) ----------------
                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET,  "/rentals/{orderId}").hasAnyAuthority("USER","ADMIN")
                .requestMatchers(HttpMethod.GET,  "/rentals/user/{userId}").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET,  "/rentals/getallorders").hasAuthority("ADMIN")

                // Lookup by raw barcode
                .requestMatchers(HttpMethod.GET,  "/rentals/barcodes/**").hasAuthority("ADMIN")

                // Static barcode renderers
                .requestMatchers(HttpMethod.GET,  "/rentals/barcode.png").permitAll()
                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/barcode.png").permitAll()
                .requestMatchers(HttpMethod.GET,  "/rentals/reports").permitAll()

                // PUBLIC barcode-driven scan flow (UI + web handlers)
                .requestMatchers(HttpMethod.GET,  "/scan/**").permitAll()
                .requestMatchers(HttpMethod.GET,  "/r/go/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/r/proof").permitAll()
                .requestMatchers(HttpMethod.GET,  "/rentals/scan/**").permitAll()
                
                .requestMatchers("/scan", "/scan/**").permitAll()


                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/scan/return").permitAll()

                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch-image").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup-image").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof-image").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/scan/return-image").permitAll()

                // Rentals (items actions)
                .requestMatchers(HttpMethod.PUT,  "/rentals/{orderId}/items/{itemId}/cancel").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}/extend").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}/collect-balance").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.POST, "/rentals/items/{itemId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}").hasAuthority("ADMIN")

                // Rentals (barcode renderers for items)
                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/dispatch-barcode.png").permitAll()
                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/pickup-barcode.png").permitAll()
                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/return-barcode.png").permitAll()
                .requestMatchers(HttpMethod.POST, "/rentals/items/{itemId}/proof-barcode.png").permitAll()

                .requestMatchers(HttpMethod.POST, "/rentals/items/*/proof-barcode.png").permitAll()
                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/proof-barcode.png").permitAll()

                // ---------------- Payment ----------------
                .requestMatchers(HttpMethod.POST, "/api/payment/create-checkout-session").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET,  "/api/payment/session-details").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST, "/api/payment/record-payment").hasAuthority("USER")

                // ---------------- Cost Management ----------------
                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
                .requestMatchers("/weekly-rate-config/**").hasAuthority("ADMIN")
                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")

                // ---------------- Delivery Slots ----------------
                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET,  "/slot-config/getallconfigs").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET,  "/slot-config/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT,  "/slot-config/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE,"/slot-config/{id}").hasAuthority("ADMIN")
                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")

                .requestMatchers("/drivers/delivery-slots").permitAll()
                .requestMatchers("/drivers/delivery-slots/labels").permitAll()
                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()
                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // ---------------- Everything else ----------------
                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) ->
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized: " + authException.getMessage()))
                .accessDeniedHandler((request, response, accessDeniedException) ->
                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: " + accessDeniedException.getMessage()))
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}


//=======================================================

//package com.rental.config;
//
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.http.HttpMethod;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
//import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.security.web.SecurityFilterChain;
//import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
//import org.springframework.web.cors.CorsConfigurationSource;
//
//@Configuration
//@EnableWebSecurity
//@EnableMethodSecurity
//public class SecurityConfig {
//
//    @Autowired
//    private JwtFilter jwtFilter;
//
//    @Bean
//    SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
//        http
//            .cors(cors -> cors.configurationSource(corsConfigurationSource))
//            .csrf(csrf -> csrf.disable())
//            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
//            .authorizeHttpRequests(auth -> auth
//
//                // ---------------- Swagger ----------------
//                .requestMatchers(
//                        "/v3/api-docs/**",
//                        "/swagger-ui/**",
//                        "/swagger-ui.html"
//                ).permitAll()
//                
//
//                // ---------------- Swagger ----------------
//                .requestMatchers(
//                        "/v3/api-docs/**",
//                        "/swagger-ui/**",
//                        "/swagger-ui.html"
//                ).permitAll()
//
//                // ---------------- Static/Images ----------------
//                .requestMatchers("/about-us-images/**").permitAll()
//                .requestMatchers("/product-images/**").permitAll()
//                .requestMatchers("/barcodes/**").permitAll()
//                .requestMatchers("/delivery-proofs/**").permitAll()
//                .requestMatchers(HttpMethod.GET, "/favicon.ico").permitAll()
//                .requestMatchers(HttpMethod.GET, "/static/**").permitAll()
//
//                // Simple health/demo
//                .requestMatchers(HttpMethod.GET, "/hello").permitAll()
//
//                // ---------------- Authentication ----------------
//                .requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/auth/verify-token").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
//
//                // ---------------- Contact-Us ----------------
//                .requestMatchers(HttpMethod.POST,   "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/contact-us").permitAll()
//                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()
//
//                // ---------------- About-Us ----------------
//                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,  "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/about-us").permitAll()
//
//                // ---------------- Profile ----------------
//                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
//                
//             // ---------------- Profile ----------------
//                .requestMatchers(HttpMethod.GET, "/profile/me").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/profile/resend-email-change").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
//
//
//                // ---------------- Product ----------------
//                .requestMatchers(HttpMethod.POST,   "/product/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/reactivate/{id}").hasAuthority("ADMIN")
//
//                .requestMatchers(HttpMethod.POST,   "/product/specifications").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,    "/product/specifications/{id}").hasAuthority("ADMIN")
//
//                .requestMatchers(HttpMethod.GET, "/product/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/product/getallproducts").permitAll()
//
//                // ---------------- User ----------------
//                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()
//
//                // ---------------- Cart ----------------
//                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/cart/user/items").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")
//
//                .requestMatchers(HttpMethod.PUT,    "/cart/update/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/cart/guest/add").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/cart/guest/items").permitAll()
//
//                // ---------------- Driver ----------------
//                .requestMatchers(HttpMethod.POST,   "/drivers/driver/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST,   "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")
//
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()
//
//                // ---------------- Store ----------------
//                .requestMatchers(HttpMethod.POST,   "/stores/addstore").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/stores/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/stores/getallstores").permitAll()
//                .requestMatchers(HttpMethod.GET, "/stores/{id}").permitAll()
//
//                // ---------------- Delivery Addresses ----------------
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/user").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/merge").hasAuthority("USER")
//
//                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/guest").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/guest").permitAll()
//
//                // ---------------- Rentals (common) ----------------
//                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/rentals/{orderId}").hasAnyAuthority("USER","ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/rentals/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/rentals/getallorders").hasAuthority("ADMIN")
//
//                // Lookup by raw barcode (restrict by default — change to permitAll if desired)
//                .requestMatchers(HttpMethod.GET,  "/rentals/barcodes/**").hasAuthority("ADMIN")
//
//                // Static barcode renderers
//                .requestMatchers(HttpMethod.GET,  "/rentals/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/rentals/reports").permitAll()
//
//                // Static folders (barcodes/proofs) still public
//                .requestMatchers("/barcodes/**", "/delivery-proofs/**").permitAll()
//
//                // ---------------- PUBLIC barcode-driven scan flow (UI + web handlers) ----------------
//                // Camera/scan UI
//                .requestMatchers(HttpMethod.GET,  "/scan/**").permitAll()    // covers /scan and /scan/{action}/{id}
//                // Web handlers that barcodes hit (path-based)
//                .requestMatchers(HttpMethod.GET,  "/r/go/**").permitAll()
//                .requestMatchers(HttpMethod.POST, "/r/proof").permitAll()
//                // Backward-compat public token pages (if still present)
//                .requestMatchers(HttpMethod.GET,  "/rentals/scan/**").permitAll()
//
//                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
//
//                // Code-first scans (RentalController)
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup").permitAll()
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch").permitAll()
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof").permitAll()
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/return").permitAll()
//
//                // Image-first scans (RentalController)
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch-image").permitAll()
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup-image").permitAll()
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof-image").permitAll()
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/return-image").permitAll()
//
//                // ---------------- Rentals (items actions) ----------------
//                .requestMatchers(HttpMethod.PUT,  "/rentals/{orderId}/items/{itemId}/cancel").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}/extend").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}/collect-balance").hasAuthority("USER")
//
//                // ---------------- Rentals (barcode renderers for items) ----------------
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/dispatch-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/pickup-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/return-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/proof-barcode.png").permitAll()
//                
//                .requestMatchers(HttpMethod.POST, "/scan/proof/**").permitAll()
//                
//                .requestMatchers(HttpMethod.GET, "/rentals/scan/**").permitAll()
//
//                .requestMatchers(HttpMethod.GET, "/scan/**").permitAll()
//
//                
//
//                // ---------------- Payment ----------------
//                .requestMatchers(HttpMethod.POST, "/api/payment/create-checkout-session").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/api/payment/session-details").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/api/payment/record-payment").hasAuthority("USER")
//
//                // ---------------- Cost Management ----------------
//                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
//                .requestMatchers("/weekly-rate-config/**").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")
//
//                // ---------------- Delivery Slots ----------------
//                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/slot-config/getallconfigs").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,  "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE,"/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")
//
//                .requestMatchers("/drivers/delivery-slots").permitAll()
//                .requestMatchers("/drivers/delivery-slots/labels").permitAll()
//                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()
//                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")
//
//
////                // ---------------- Static/Images ----------------
////                .requestMatchers("/about-us-images/**").permitAll()
////                .requestMatchers("/product-images/**").permitAll()
////                .requestMatchers("/barcodes/**").permitAll()
////                .requestMatchers("/delivery-proofs/**").permitAll()
////
////                // Simple health/demo
////                .requestMatchers(HttpMethod.GET, "/hello").permitAll()
////
////                // ---------------- Authentication ----------------
////                .requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
////                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
////                .requestMatchers(HttpMethod.GET,  "/auth/verify-token").permitAll()
////                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
////                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
////
////                // ---------------- Contact-Us ----------------
////                .requestMatchers(HttpMethod.POST,   "/contact-us").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,    "/contact-us").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.GET, "/contact-us").permitAll()
////                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()
////
////                // ---------------- About-Us ----------------
////                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,  "/about-us").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.GET,  "/about-us").permitAll()
////
////                // ---------------- Profile ----------------
////                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
////                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
////                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
////
////                // ---------------- Product ----------------
////                .requestMatchers(HttpMethod.POST,   "/product/").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,    "/product/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,    "/product/reactivate/{id}").hasAuthority("ADMIN")
////
////                .requestMatchers(HttpMethod.POST,   "/product/specifications").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,    "/product/specifications/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.GET,    "/product/specifications/{id}").hasAuthority("ADMIN")
////
////                .requestMatchers(HttpMethod.GET, "/product/{id}").permitAll()
////                .requestMatchers(HttpMethod.GET, "/product/getallproducts").permitAll()
////
////                // ---------------- User ----------------
////                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
////                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()
////
////                // ---------------- Cart ----------------
////                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
////                .requestMatchers(HttpMethod.GET,  "/cart/user/items").hasAuthority("USER")
////                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")
////
////                .requestMatchers(HttpMethod.PUT,    "/cart/update/{cartItemId}").permitAll()
////                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()
////                .requestMatchers(HttpMethod.POST,   "/cart/guest/add").permitAll()
////                .requestMatchers(HttpMethod.GET,    "/cart/guest/items").permitAll()
////
////                // ---------------- Driver ----------------
////                .requestMatchers(HttpMethod.POST,   "/drivers/driver/").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,    "/drivers/driver/{driverId}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.POST,   "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")
////
////                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
////                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()
////
////                // ---------------- Store ----------------
////                .requestMatchers(HttpMethod.POST,   "/stores/addstore").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,    "/stores/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.GET, "/stores/getallstores").permitAll()
////                .requestMatchers(HttpMethod.GET, "/stores/{id}").permitAll()
////
////                // ---------------- Delivery Addresses ----------------
////                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/user").hasAuthority("USER")
////                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/user/{userId}").hasAuthority("USER")
////                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/{addressId}").hasAuthority("USER")
////                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
////                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/merge").hasAuthority("USER")
////
////                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/guest/{addressId}").permitAll()
////                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
////                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/guest").permitAll()
////                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/guest").permitAll()
////
////                // ---------------- Rentals (common) ----------------
////                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
////                .requestMatchers(HttpMethod.GET,  "/rentals/{orderId}").hasAnyAuthority("USER","ADMIN")
////                .requestMatchers(HttpMethod.GET,  "/rentals/user/{userId}").hasAuthority("USER")
////                .requestMatchers(HttpMethod.GET,  "/rentals/getallorders").hasAuthority("ADMIN")
////
////                // Lookup by raw barcode (restrict by default — change to permitAll if desired)
////                .requestMatchers(HttpMethod.GET,  "/rentals/barcodes/**").hasAuthority("ADMIN")
////
////                // Static barcode renderers
////                .requestMatchers(HttpMethod.GET,  "/rentals/barcode.png").permitAll()
////                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/barcode.png").permitAll()
////                .requestMatchers(HttpMethod.GET,  "/rentals/reports").permitAll()
////
////                // Static folders (barcodes/proofs) still public
////                .requestMatchers("/barcodes/**", "/delivery-proofs/**").permitAll()
////
////                // ---------------- PUBLIC barcode-driven scan flow ----------------
////                // (UI + proof/return assets from other controllers)
////                .requestMatchers(HttpMethod.GET,  "/scan").permitAll()                  // camera UI
////                .requestMatchers(HttpMethod.GET,  "/r/go/**").permitAll()               // code-based route (redirector)
////                .requestMatchers(HttpMethod.POST, "/r/proof").permitAll()               // proof upload endpoint
////
////                // Proof/Return assets (served by ProofUiController / others)
////                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/proof-slip").permitAll()
////                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/proof-barcode.png").permitAll()
////                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/return-barcode.png").permitAll()
////
////                // Code-first scans (from RentalController)
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup").permitAll()
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch").permitAll()
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof").permitAll()
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/return").permitAll()
////                
////                .requestMatchers(HttpMethod.GET, "/r/go/**").permitAll()
////                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
////
////
////                // Image-first scans (from RentalController)
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch-image").permitAll()
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup-image").permitAll()
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof-image").permitAll()
////                .requestMatchers(HttpMethod.POST, "/rentals/scan/return-image").permitAll()
////                
////                
////             // ---------------- Rentals (items actions) ----------------
////                .requestMatchers(HttpMethod.PUT,  "/rentals/{orderId}/items/{itemId}/cancel").hasAuthority("USER")
////                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}/extend").hasAuthority("USER")
////                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/items/{itemId}/collect-balance").hasAuthority("USER")
////
////                // ---------------- Rentals (barcode renderers for items) ----------------
////                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/dispatch-barcode.png").permitAll()
////                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/pickup-barcode.png").permitAll()
////                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/return-barcode.png").permitAll()
////                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/proof-barcode.png").permitAll()
////
////
////                // ---------------- Payment ----------------
////                .requestMatchers(HttpMethod.POST, "/api/payment/create-checkout-session").hasAuthority("USER")
////                .requestMatchers(HttpMethod.GET,  "/api/payment/session-details").hasAuthority("USER")
////                .requestMatchers(HttpMethod.POST, "/api/payment/record-payment").hasAuthority("USER")
////
////                // ---------------- Cost Management ----------------
////                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
////                .requestMatchers("/weekly-rate-config/**").hasAuthority("ADMIN")
////                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")
////
////                // ---------------- Delivery Slots ----------------
////                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.GET,  "/slot-config/getallconfigs").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.GET,  "/slot-config/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.PUT,  "/slot-config/{id}").hasAuthority("ADMIN")
////                .requestMatchers(HttpMethod.DELETE,"/slot-config/{id}").hasAuthority("ADMIN")
////                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")
////
////                .requestMatchers("/drivers/delivery-slots").permitAll()
////                .requestMatchers("/drivers/delivery-slots/labels").permitAll()
////                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()
////                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")
//
//                // ---------------- Everything else ----------------
//                .anyRequest().authenticated()
//            )
//            .exceptionHandling(ex -> ex
//                .authenticationEntryPoint((request, response, authException) ->
//                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized: " + authException.getMessage()))
//                .accessDeniedHandler((request, response, accessDeniedException) ->
//                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: " + accessDeniedException.getMessage()))
//            )
//            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
//
//        return http.build();
//    }
//
//    @Bean
//    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
//        return config.getAuthenticationManager();
//    }
//
//    @Bean
//    PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }
//}


//============================================

//package com.rental.config;
//
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.http.HttpMethod;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
//import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.security.web.SecurityFilterChain;
//import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
//import org.springframework.web.cors.CorsConfigurationSource;
//
//@Configuration
//@EnableWebSecurity
//@EnableMethodSecurity
//public class SecurityConfig {
//
//    @Autowired
//    private JwtFilter jwtFilter;
//
//    @Bean
//    SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
//        http
//            .cors(cors -> cors.configurationSource(corsConfigurationSource))
//            .csrf(csrf -> csrf.disable())
//            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
//            .authorizeHttpRequests(auth -> auth
//
//                // ---------------- Swagger ----------------
//                .requestMatchers(
//                        "/v3/api-docs/**",
//                        "/swagger-ui/**",
//                        "/swagger-ui.html"
//                ).permitAll()
//
//                // ---------------- Static/Images ----------------
//                .requestMatchers("/about-us-images/**").permitAll()
//                .requestMatchers("/product-images/**").permitAll()
//                .requestMatchers("/barcodes/**").permitAll()
//                .requestMatchers("/delivery-proofs/**").permitAll()
//
//                // Simple health/demo
//                .requestMatchers(HttpMethod.GET, "/hello").permitAll()
//
//                // ---------------- Authentication ----------------
//                .requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/auth/verify-token").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
//
//                // ---------------- Contact-Us ----------------
//                .requestMatchers(HttpMethod.POST,   "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/contact-us").permitAll()
//                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()
//
//                // ---------------- About-Us ----------------
//                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,  "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/about-us").permitAll()
//
//                // ---------------- Profile ----------------
//                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
//
//                // ---------------- Product ----------------
//                .requestMatchers(HttpMethod.POST,   "/product/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/reactivate/{id}").hasAuthority("ADMIN")
//
//                .requestMatchers(HttpMethod.POST,   "/product/specifications").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,    "/product/specifications/{id}").hasAuthority("ADMIN")
//
//                .requestMatchers(HttpMethod.GET, "/product/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/product/getallproducts").permitAll()
//
//                // ---------------- User ----------------
//                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()
//
//                // ---------------- Cart ----------------
//                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/cart/user/items").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")
//
//                .requestMatchers(HttpMethod.PUT,    "/cart/update/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/cart/guest/add").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/cart/guest/items").permitAll()
//
//                // ---------------- Driver ----------------
//                .requestMatchers(HttpMethod.POST,   "/drivers/driver/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST,   "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")
//
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()
//
//                // ---------------- Store ----------------
//                .requestMatchers(HttpMethod.POST,   "/stores/addstore").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/stores/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/stores/getallstores").permitAll()
//                .requestMatchers(HttpMethod.GET, "/stores/{id}").permitAll()
//
//                // ---------------- Delivery Addresses ----------------
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/user").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/merge").hasAuthority("USER")
//
//                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/guest").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/guest").permitAll()
//
//                // ---------------- Rentals (common) ----------------
//                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/rentals/{orderId}").hasAnyAuthority("USER","ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/rentals/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/rentals/getallorders").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/rentals/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/rentals/reports").permitAll()
//
//                // Static folders (barcodes/proofs) still public
//                .requestMatchers("/barcodes/**", "/delivery-proofs/**").permitAll()
//
//                // ---------------- PUBLIC barcode-driven scan flow ----------------
//                .requestMatchers(HttpMethod.GET,  "/scan").permitAll()            // camera UI
//                .requestMatchers(HttpMethod.GET,  "/r/go/**").permitAll()         // code-based route
//                .requestMatchers(HttpMethod.POST, "/r/proof").permitAll()         // proof upload (driver)
//                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/proof-slip").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/proof-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/rentals/items/*/return-barcode.png").permitAll()
//
//                // ---------------- Payment ----------------
//                .requestMatchers(HttpMethod.POST, "/api/payment/create-checkout-session").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/api/payment/session-details").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/api/payment/record-payment").hasAuthority("USER")
//
//                // ---------------- Cost Management ----------------
//                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
//                .requestMatchers("/weekly-rate-config/**").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")
//
//                // ---------------- Delivery Slots ----------------
//                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/slot-config/getallconfigs").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,  "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE,"/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")
//
//                .requestMatchers("/drivers/delivery-slots").permitAll()
//                .requestMatchers("/drivers/delivery-slots/labels").permitAll()
//                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()
//                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")
//
//                // ---------------- Everything else ----------------
//                .anyRequest().authenticated()
//            )
//            .exceptionHandling(ex -> ex
//                .authenticationEntryPoint((request, response, authException) ->
//                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized: " + authException.getMessage()))
//                .accessDeniedHandler((request, response, accessDeniedException) ->
//                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: " + accessDeniedException.getMessage()))
//            )
//            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
//
//        return http.build();
//    }
//
//    @Bean
//    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
//        return config.getAuthenticationManager();
//    }
//
//    @Bean
//    PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }
//}


//==============================================

//package com.rental.config;
//
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.http.HttpMethod;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
//import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.security.web.SecurityFilterChain;
//import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
//import org.springframework.web.cors.CorsConfigurationSource;
//
//@Configuration
//@EnableWebSecurity
//@EnableMethodSecurity
//public class SecurityConfig {
//
//    @Autowired
//    private JwtFilter jwtFilter;
//
//    @Bean
//    SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
//        http
//            .cors(cors -> cors.configurationSource(corsConfigurationSource))
//            .csrf(csrf -> csrf.disable())
//            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
//            .authorizeHttpRequests(auth -> auth
//
//                // -------- Swagger ----------
//                .requestMatchers(
//                        "/v3/api-docs/**",
//                        "/swagger-ui/**",
//                        "/swagger-ui.html"
//                ).permitAll()
//
//                // -------- Static & test ----------
//                .requestMatchers("/about-us-images/**", "/product-images/**", "/barcodes/**", "/delivery-proofs/**").permitAll()
//                .requestMatchers(HttpMethod.GET, "/hello").permitAll()
//                // Preflight
//                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
//
//                // -------- Auth ----------
//                .requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/auth/verify-token").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
//
//                // -------- Contact Us ----------
//                .requestMatchers(HttpMethod.POST,   "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,    "/contact-us").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/contact-us/submit").permitAll()
//
//                // -------- About Us ----------
//                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,  "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/about-us").permitAll()
//
//                // -------- Profile ----------
//                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
//
//                // -------- Product ----------
//                .requestMatchers(HttpMethod.POST,   "/product/specifications").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,    "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST,   "/product/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/product/reactivate/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,    "/product/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/product/getallproducts").permitAll()
//
//                // -------- User (public lookups as per original) ----------
//                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()
//
//                // -------- Cart ----------
//                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/cart/user/items").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")
//                // Guest / public per original config
//                .requestMatchers(HttpMethod.PUT,    "/cart/update/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/cart/guest/add").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/cart/guest/items").permitAll()
//
//                // -------- Drivers ----------
//                .requestMatchers(HttpMethod.POST,   "/drivers/driver/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,    "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST,   "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()
//
//                // -------- Stores ----------
//                .requestMatchers(HttpMethod.POST,   "/stores/addstore").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,    "/stores/getallstores").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/stores/{id}").permitAll()
//                .requestMatchers(HttpMethod.PUT,    "/stores/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
//
//                // -------- Delivery Addresses ----------
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/user").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/merge").hasAuthority("USER")
//                // Guest as per original
//                .requestMatchers(HttpMethod.PUT,    "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.POST,   "/delivery-addresses/guest").permitAll()
//                .requestMatchers(HttpMethod.GET,    "/delivery-addresses/guest").permitAll()
//
//                // -------- Rentals ----------
//                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/rentals/{orderId}").hasAnyAuthority("USER","ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/rentals/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/rentals/getallorders").hasAuthority("ADMIN")
//
//                // Public barcode renderers / reports
//                .requestMatchers(HttpMethod.GET, "/rentals/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/reports").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/return-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/proof-qr.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/proof-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/proof-slip").permitAll()
//
//                // Staff-only scan APIs (code/image variants)
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/return").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch-image").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup-image").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof-image").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/return-image").hasAuthority("ADMIN")
//
//                // --- Public tokenized scan flow (customer links) ---
//                .requestMatchers("/s/**").permitAll()                         // short-link redirector
//                .requestMatchers(HttpMethod.GET,  "/scan").permitAll()        // (optional) landing page
//                .requestMatchers(HttpMethod.GET,  "/scan/return/**").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/scan/pickup/**").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/scan/proof/**").permitAll()
//                .requestMatchers(HttpMethod.POST, "/scan/proof/**").permitAll()
//
//                // -------- Payments ----------
//                .requestMatchers(HttpMethod.POST, "/api/payment/create-checkout-session").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET,  "/api/payment/session-details").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/api/payment/record-payment").hasAuthority("USER")
//
//                // -------- Admin configs ----------
//                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
//                .requestMatchers("/weekly-rate-config/**").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")
//
//                // -------- Delivery Slots ----------
//                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/slot-config/getallconfigs").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET,  "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT,  "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")
//
//                .requestMatchers("/drivers/delivery-slots").permitAll()
//                .requestMatchers("/drivers/delivery-slots/labels").permitAll()
//                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()
//                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")
//
//                // -------- Everything else ----------
//                .anyRequest().authenticated()
//            )
//            .exceptionHandling(ex -> ex
//                .authenticationEntryPoint((request, response, authException) ->
//                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized: " + authException.getMessage()))
//                .accessDeniedHandler((request, response, accessDeniedException) ->
//                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: " + accessDeniedException.getMessage()))
//            )
//            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
//
//        return http.build();
//    }
//
//    @Bean
//    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
//        return config.getAuthenticationManager();
//    }
//
//    @Bean
//    PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }
//}


//========================================================

//package com.rental.config;
//
//import jakarta.servlet.http.HttpServletResponse;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.http.HttpMethod;
//import org.springframework.security.authentication.AuthenticationManager;
//import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
//import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
//import org.springframework.security.config.annotation.web.builders.HttpSecurity;
//import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
//import org.springframework.security.config.http.SessionCreationPolicy;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.security.crypto.password.PasswordEncoder;
//import org.springframework.security.web.SecurityFilterChain;
//import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
//import org.springframework.web.cors.CorsConfigurationSource;
//
//@Configuration
//@EnableWebSecurity
//@EnableMethodSecurity
//public class SecurityConfig {
//
//    @Autowired
//    private JwtFilter jwtFilter;
//    
//    
//    @Bean
//    SecurityFilterChain filterChain(HttpSecurity http,CorsConfigurationSource corsConfigurationSource) throws Exception {
//        http
//            .cors(cors -> cors.configurationSource(corsConfigurationSource))
//            .csrf(csrf -> csrf.disable())
//            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))            
//            .authorizeHttpRequests(auth -> auth
//            		
//                //<------------------SwaggerConfigurations-------------------------->   
//            		
//            	.requestMatchers(
//            			    "/v3/api-docs/**",
//            			    "/swagger-ui/**",
//            			    "/swagger-ui.html"
//            			).permitAll()	
//            	
//            	//<------------------Images-------------------------->  
//            	
//            	.requestMatchers("/about-us-images/**").permitAll()
//            	.requestMatchers("/product-images/**").permitAll()
//            	.requestMatchers("/barcodes/**").permitAll()
//            	.requestMatchers("/delivery-proofs/**").permitAll()
//                .requestMatchers(HttpMethod.GET, "/hello").permitAll()
//                
//            	 //<------------------Authentication-------------------------->          
//            	
//            	.requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
//                .requestMatchers(HttpMethod.GET, "/auth/verify-token").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
//                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
//               
//                   
//                //<------------------Contact-Us-------------------------->                
//                
//                .requestMatchers(HttpMethod.POST, "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/contact-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
//                
//                .requestMatchers(HttpMethod.GET, "/contact-us").permitAll()
//                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()
//                
//                //<------------------About-Us-------------------------->          
//                
//                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/about-us").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/about-us").permitAll()
//                
//                //<------------------Profile-------------------------->        
//                
//                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
//                
//                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
//               
//                //<------------------Product-------------------------->  
//                
//                .requestMatchers(HttpMethod.POST, "/product/specifications").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/product/specifications/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/product/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/product/reactivate/{id}").hasAuthority("ADMIN")
//                
//                .requestMatchers(HttpMethod.GET, "/product/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/product/getallproducts").permitAll()
//                
//                //<------------------User-------------------------->       
//                               
//                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()
//                
//                //<------------------Cart-------------------------->       
//               
//                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/cart/user/items").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")
//                
//                .requestMatchers(HttpMethod.PUT, "/cart/update/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()
//                .requestMatchers(HttpMethod.POST, "/cart/guest/add").permitAll()
//                .requestMatchers(HttpMethod.GET, "/cart/guest/items").permitAll()
//                
//                //<------------------Driver-------------------------->       
//                
//                .requestMatchers(HttpMethod.POST, "/drivers/driver/").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")                
//                .requestMatchers(HttpMethod.POST, "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")
//                
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
//                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()
//                
//                //<------------------Store-------------------------->       
//
//                .requestMatchers(HttpMethod.POST, "/stores/addstore").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/stores/getallstores").permitAll()
//                .requestMatchers(HttpMethod.GET, "/stores/{id}").permitAll()
//                .requestMatchers(HttpMethod.PUT, "/stores/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
//                
//              //<------------------Delivery-------------------------->     
//              
//                .requestMatchers(HttpMethod.POST, "/delivery-addresses/user").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/delivery-addresses/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.PUT, "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/delivery-addresses/merge").hasAuthority("USER")                
//                .requestMatchers(HttpMethod.PUT, "/delivery-addresses/guest/{addressId}").permitAll()
//                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
//                
//                .requestMatchers(HttpMethod.POST, "/delivery-addresses/guest").permitAll()
//                .requestMatchers(HttpMethod.GET, "/delivery-addresses/guest").permitAll()
//
//                //<------------------Rentals-------------------------->   
//                
//                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/rentals/{orderId}").hasAnyAuthority("USER", "ADMIN")
//                .requestMatchers(HttpMethod.GET, "/rentals/user/{userId}").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/rentals/getallorders").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/rentals/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/reports").permitAll()
//                
//                .requestMatchers(HttpMethod.GET, "/rentals/barcodes/**").hasAnyAuthority("USER","ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/return").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof").hasAuthority("ADMIN")
//                
////                ===
//
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/barcodes").hasAnyAuthority("USER","ADMIN")
//
//                // NEW: image-first scan endpoints
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/dispatch-image").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/store-pickup-image").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/proof-image").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.POST, "/rentals/scan/return-image").hasAuthority("ADMIN")
//
//                // NEW: HMAC token scan (no login required; token verifies)
//                .requestMatchers(HttpMethod.GET, "/r/scan/**").permitAll()
//                
////                ===
//                
//                .requestMatchers("/s/**").permitAll()
//                .requestMatchers("/r/scan/**").permitAll()
//                
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/proof-qr.png").permitAll()
//                
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/proof-barcode.png").permitAll()
//                
//                .requestMatchers(HttpMethod.GET, "/rentals/items/{itemId}/proof-slip").permitAll()
//                
//             // --- PUBLIC proof + alias routes ---
//                .requestMatchers("/p/**").permitAll()                                 // <— NEW
//
//                .requestMatchers(HttpMethod.GET,  "/scan/proof/**").permitAll()
//                .requestMatchers(HttpMethod.POST, "/scan/proof/**").permitAll()
//
//                // Replace {itemId} with * (ant pattern)
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/proof-slip").permitAll()
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/proof-barcode.png").permitAll()
//
//                // If you still expose your token scan / redirect helpers:
//                .requestMatchers(HttpMethod.GET, "/r/go/**").permitAll()
//                .requestMatchers(HttpMethod.GET, "/r/scan/**").permitAll()
//
//                // (Keep your static folders permitted)
//                .requestMatchers("/barcodes/**", "/delivery-proofs/**").permitAll()
//                
//             // --- Public RETURN flow (no auth) ---
//                .requestMatchers(HttpMethod.GET, "/rentals/items/*/return-barcode.png").permitAll()
//                .requestMatchers(HttpMethod.GET, "/scan/return/**").permitAll()
//
//                // (already present for proof) 
//                .requestMatchers(HttpMethod.GET, "/scan/proof/**").permitAll()
//                .requestMatchers(HttpMethod.POST, "/scan/proof/**").permitAll()
//                
//             // in SecurityConfig.authorizeHttpRequests(...)
//                .requestMatchers(HttpMethod.GET, "/scan/pickup/**").permitAll()
//
//
//                // If you use the short link redirector
//                .requestMatchers("/s/**").permitAll()
//
//
//                
//                // ---------------- PUBLIC scan flow (barcode-driven) ----------------
//                .requestMatchers(HttpMethod.GET,  "/r/go/**").permitAll()
//                .requestMatchers(HttpMethod.GET,  "/r/scan/**").permitAll()   // token variant (already in your codebase)
//                .requestMatchers(HttpMethod.POST, "/r/proof").permitAll()
//                
//                //--------------------------------------------------------
//                
//             // ... inside authorizeHttpRequests(auth -> auth
//                .requestMatchers(HttpMethod.GET, "/scan").permitAll()
//                .requestMatchers(HttpMethod.GET, "/scan/proof/**").permitAll()
//                .requestMatchers(HttpMethod.POST, "/scan/proof/**").permitAll()
//                // Tokenized scan endpoint
//                .requestMatchers(HttpMethod.GET, "/r/scan/**").permitAll()
//
//                
//                //<------------------Payement-------------------------->   
//                
//                .requestMatchers(HttpMethod.POST, "/api/payment/create-checkout-session").hasAuthority("USER")
//                .requestMatchers(HttpMethod.GET, "/api/payment/session-details").hasAuthority("USER")
//                .requestMatchers(HttpMethod.POST, "/api/payment/record-payment").hasAuthority("USER")
//                
//                //<------------------CostManangement-------------------------->   
//                
//                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
//                .requestMatchers("/weekly-rate-config/**").hasAuthority("ADMIN")    
//                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")
//                
//                //<------------------Delivery Slots-------------------------->   
//                
//                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/slot-config/getallconfigs").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.GET, "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.PUT, "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers(HttpMethod.DELETE, "/slot-config/{id}").hasAuthority("ADMIN")
//                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")
//                
//                .requestMatchers("/drivers/delivery-slots").permitAll()                
//                .requestMatchers("/drivers/delivery-slots/labels").permitAll()                
//                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()                
//                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")                
//                
//                .anyRequest().authenticated()
//            )
//            .exceptionHandling(ex -> ex
//                .authenticationEntryPoint((request, response, authException) ->
//                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized: " + authException.getMessage()))
//                .accessDeniedHandler((request, response, accessDeniedException) ->
//                        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden: " + accessDeniedException.getMessage()))
//            )
//            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);
//
//        return http.build();
//    }
//
//    @Bean
//    AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
//        return config.getAuthenticationManager();
//    }
//
//    @Bean
//    PasswordEncoder passwordEncoder() {
//        return new BCryptPasswordEncoder();
//    }
//}
