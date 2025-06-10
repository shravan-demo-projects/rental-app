package com.rental.config;

import java.util.Arrays;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;


import org.springframework.context.annotation.Configuration;

import org.springframework.web.cors.CorsConfiguration;

import org.springframework.web.cors.CorsConfigurationSource;

import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
 
@Configuration
public class CorsConfig {
	
	 @Value("${frontend.url}")
	 private String frontendUrl;
 
    @Bean
    CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration config = new CorsConfiguration();
 
//        config.setAllowCredentials(true);
//        config.addAllowedOrigin("http://localhost:8081"); 
//        config.addAllowedHeader("*");
//        config.addAllowedMethod("*");
        

        config.setAllowCredentials(true);
        
        config.setAllowedOrigins(Arrays.asList(frontendUrl.split(",")));
        
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
 
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", config);
 
        return source;

    }

}
