package com.rental.config;

import jakarta.servlet.http.HttpServletResponse;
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

              
                .requestMatchers(HttpMethod.POST, "/products").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/products/**/reactivate").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/products/**").hasAuthority("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/products/**").hasAuthority("ADMIN")

           
                .requestMatchers(HttpMethod.GET, "/products", "/products/**").permitAll()

            
                .requestMatchers(HttpMethod.POST, "/cart/guest/add").permitAll()
                .requestMatchers(HttpMethod.GET, "/cart/guest/items").permitAll()

                .requestMatchers(HttpMethod.POST, "/cart/user/add").hasRole("USER")
                .requestMatchers(HttpMethod.GET, "/cart/user/items").hasRole("USER")
                .requestMatchers(HttpMethod.POST, "/cart/merge").hasRole("USER")
                .requestMatchers(HttpMethod.PUT, "/cart/update/**").hasRole("USER")
                .requestMatchers(HttpMethod.DELETE, "/cart/delete/**").hasRole("USER")

              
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
