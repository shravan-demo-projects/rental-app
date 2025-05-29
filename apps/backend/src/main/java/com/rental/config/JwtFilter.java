package com.rental.config;

import java.io.IOException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.rental.entity.User;
import com.rental.repository.UserRepository;
import com.rental.service.JwtService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtFilter extends OncePerRequestFilter {

  @Autowired
  private JwtService jwtService;

  @Autowired
  private UserRepository userRepo;

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
	  
	  String requestPath = req.getRequestURI();

	    // Skip JWT check for public endpoints
	    if (requestPath.startsWith("/auth") ||
	        requestPath.equals("/admin/about-us") ||
	        requestPath.equals("/admin/contact-us") ||
	        requestPath.equals("/user/about-us") ||
	        requestPath.equals("/user/contact-us")) {
	        
	        chain.doFilter(req, res); // Let it pass through
	        return;
	    }


    String auth = req.getHeader("Authorization");

    if (auth != null && auth.startsWith("Bearer ")) {
      String token = auth.substring(7);
      String email = jwtService.extractEmail(token);

      User user = userRepo.findByEmail(email).orElseThrow(()->new UsernameNotFoundException("Email Not Found"));

      if (user != null
          && jwtService.validateToken(token,
              new org.springframework.security.core.userdetails.User(
                  user.getEmail(),
                  user.getPassword(),
                  user.getRoles().stream().map(r -> new SimpleGrantedAuthority(r.name())).toList()))) {

        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
            email,
            null,
            user.getRoles().stream().map(r -> new SimpleGrantedAuthority(r.name())).toList());
        SecurityContextHolder.getContext().setAuthentication(authToken);
      }
    }

    chain.doFilter(req, res);
  }
}
