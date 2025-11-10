package com.rental.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ForwardedHeaderFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
	
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/product-images/**")
                .addResourceLocations("file:C:/uploads/product-images/");

        registry.addResourceHandler("/about-us-images/**")
        .addResourceLocations("file:C:/uploads/about-us-images/");
        
        registry.addResourceHandler("/barcodes/**")
                .addResourceLocations("file:C:/uploads/barcodes/");

        registry.addResourceHandler("/delivery-proofs/**")
                .addResourceLocations("file:C:/uploads/delivery-proofs/");
        
        
       
    }
    
    @Bean
    public ForwardedHeaderFilter forwardedHeaderFilter() {
        return new ForwardedHeaderFilter();
    }
}

