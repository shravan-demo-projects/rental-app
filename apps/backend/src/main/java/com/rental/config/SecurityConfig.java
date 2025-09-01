package com.rental.config;

import jakarta.servlet.http.HttpServletResponse;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.cors.CorsConfigurationSource;

import com.rental.dto.SuccessResponse;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;
    
    
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
            	.requestMatchers(
            			    "/v3/api-docs/**",
            			    "/swagger-ui/**",
            			    "/swagger-ui.html"
            			).permitAll()	
            	
            	.requestMatchers("/about-us-images/**").permitAll()
            	.requestMatchers("/product-images/**").permitAll()
                   
                .requestMatchers(HttpMethod.POST, "/contact-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/contact-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/contact-us/{contactUsId}/field/{fieldId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.POST, "/about-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/about-us").hasAuthority("ADMIN")

              
                .requestMatchers(HttpMethod.POST, "/auth/signup").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/signin").permitAll()
                .requestMatchers(HttpMethod.GET, "/auth/verify-token").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/forgot-password").permitAll()
                .requestMatchers(HttpMethod.POST, "/auth/reset-password").permitAll()
                
                
                .requestMatchers(HttpMethod.PUT, "/profile/update").hasAuthority("USER")
                .requestMatchers(HttpMethod.PUT, "/profile/change-password").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET, "/verify-updated-email").permitAll()
                
                .requestMatchers(HttpMethod.POST, "/product/specifications").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/product/specifications/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/product/specifications/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/product/specifications/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.POST, "/product/").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/product/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/product/softdelete/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/product/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/product/reactivate/{id}").hasAuthority("ADMIN")
               
                .requestMatchers(HttpMethod.GET, "/product/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/product/getallproducts").permitAll()
                
                .requestMatchers(HttpMethod.GET, "/contact-us").permitAll()
                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()
                .requestMatchers(HttpMethod.GET, "/about-us").permitAll()
                .requestMatchers(HttpMethod.GET, "/hello").permitAll()
                .requestMatchers(HttpMethod.GET, "/getuserbyid/{id}").permitAll()
                .requestMatchers(HttpMethod.GET, "/getuserbyemail").permitAll()
               
                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET, "/cart/user/items").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST, "/cart/merge").hasAuthority("USER")
                
                .requestMatchers(HttpMethod.PUT, "/cart/update/{cartItemId}").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/cart/delete/{cartItemId}").permitAll()

                .requestMatchers(HttpMethod.POST, "/cart/guest/add").permitAll()
                .requestMatchers(HttpMethod.GET, "/cart/guest/items").permitAll()
                
                .requestMatchers(HttpMethod.POST, "/drivers/driver/").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/drivers/driver/{driverId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/drivers/driver/{driverId}").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/all").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/by-name").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/availabledrivers").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/unavailabledrivers").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/alldrivers").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/available-dates").permitAll()

                .requestMatchers(HttpMethod.POST, "/drivers/{driverId}/add-unavailability").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/available-dates").permitAll()
                .requestMatchers(HttpMethod.GET, "/drivers/{driverId}/actualavailable-dates").permitAll()

                
                .requestMatchers(HttpMethod.POST, "/stores/addstore").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/stores/getallstores").permitAll()
                .requestMatchers(HttpMethod.GET, "/stores/{id}").permitAll()
                .requestMatchers(HttpMethod.PUT, "/stores/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/stores/{id}").hasAuthority("ADMIN")
                
              
                .requestMatchers(HttpMethod.POST, "/delivery-addresses/user").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET, "/delivery-addresses/user/{userId}").hasAuthority("USER")

                .requestMatchers(HttpMethod.POST, "/delivery-addresses/guest").permitAll()
                .requestMatchers(HttpMethod.GET, "/delivery-addresses/guest").permitAll()

                	    
                .requestMatchers(HttpMethod.PUT, "/delivery-addresses/{addressId}").hasAuthority("USER")
                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/{addressId}").hasAuthority("USER")
                
                .requestMatchers(HttpMethod.PUT, "/delivery-addresses/guest/{addressId}").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/delivery-addresses/guest/{addressId}").permitAll()
                
                .requestMatchers(HttpMethod.POST, "/delivery-addresses/merge").hasAuthority("USER")
                
                .requestMatchers(HttpMethod.POST, "/rentals/initiate").hasAuthority("USER")
                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/confirm").hasAuthority("USER")

                .requestMatchers(HttpMethod.GET, "/rentals/{orderId}").hasAnyAuthority("USER", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/rentals/user/{userId}").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET, "/rentals").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.POST, "/rentals/{orderId}/assign-driver/{driverId}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/rentals/{orderId}/return").hasAuthority("USER")

                .requestMatchers(HttpMethod.PUT, "/rentals/{orderId}/details").hasAuthority("ADMIN")
                
                .requestMatchers(HttpMethod.GET, "/rentals/drivers/consolidated-available-slots").permitAll()
                
                .requestMatchers(HttpMethod.GET, "/rentals/driver/{driverId}/available-slots-range").permitAll()
                
                .requestMatchers(HttpMethod.GET, "/rentals/drivers/available-time-slots-range").permitAll()
                
                .requestMatchers(HttpMethod.GET, "/rentals/available-timings").permitAll()
                
                .requestMatchers(HttpMethod.GET, "/rentals/barcode.png").permitAll()
                
                
                
                .requestMatchers(HttpMethod.POST, "/product/v1/checkout").hasAuthority("USER")
                .requestMatchers(HttpMethod.GET, "/product/v1/success").permitAll()
                .requestMatchers(HttpMethod.GET, "/product/v1/cancel").permitAll()
                
                .requestMatchers("/costmanagement/**").hasAuthority("ADMIN")
                
                .requestMatchers("/weekly-rates/**").hasAuthority("ADMIN")
                
                .requestMatchers("/delivery-rates/**").hasAuthority("ADMIN")
                
                .requestMatchers(HttpMethod.POST, "/slot-config/create-config").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/slot-config/getallconfigs").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/slot-config/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/slot-config/{id}").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/slot-config/{id}").hasAuthority("ADMIN")
                
                .requestMatchers("/delivery-slots/generate").hasAuthority("ADMIN")
                
                .requestMatchers("/drivers/delivery-slots").permitAll()
                
                .requestMatchers("/drivers/delivery-slots/labels").permitAll()
                
                .requestMatchers("/drivers/delivery-slots/unique-flat-labels").permitAll()
                
                .requestMatchers("/slot-config/current/slots").hasAuthority("ADMIN")
                
                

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
