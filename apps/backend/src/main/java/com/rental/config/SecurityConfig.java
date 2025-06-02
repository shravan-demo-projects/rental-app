package com.rental.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import jakarta.servlet.http.HttpServletResponse;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private JwtFilter jwtFilter;

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
            		
                .requestMatchers("/auth/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/about-us", "/contact-us").permitAll()
                .requestMatchers(HttpMethod.POST, "/contact-us/submit").permitAll()

                .requestMatchers(HttpMethod.POST, "/about-us", "/contact-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/about-us", "/contact-us").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/contact-us/**").hasAuthority("ADMIN")
                
                .requestMatchers(HttpMethod.POST, "/products/specifications").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/products/specifications/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/products/specifications/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.GET, "/products/specifications/**").hasAuthority("ADMIN")

                .requestMatchers(HttpMethod.POST, "/products/product").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/products/product/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/products/product/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/products/reactivate/**").hasAuthority("ADMIN")

              
                .requestMatchers(HttpMethod.GET, "/products/product/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/products/getallproducts").permitAll()

                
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
