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

    private static final String AUTH_HEADER = "Authorization";
    private static final String TOKEN_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {

        String authHeader = req.getHeader(AUTH_HEADER);
        
        String path = req.getRequestURI();
      
        if (path.startsWith("/images/") || path.startsWith("/about-us-images/")) {
            chain.doFilter(req, res);
            return;
        }
        
        if (authHeader != null && authHeader.startsWith(TOKEN_PREFIX)) {
            String token = authHeader.substring(TOKEN_PREFIX.length());
            String email = jwtService.extractEmail(token);

            User user = userRepo.findByEmail(email)
                    .orElseThrow(() -> new UsernameNotFoundException("Email not found"));

            org.springframework.security.core.userdetails.User userDetails =
                new org.springframework.security.core.userdetails.User(
                    user.getEmail(),
                    user.getPassword(),
                    user.getRoles().stream().map(role -> new SimpleGrantedAuthority(role.name())).toList());

            if (jwtService.validateToken(token, userDetails)) {
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());

                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        
//        if (authHeader != null && authHeader.startsWith(TOKEN_PREFIX)) {
//            String token = authHeader.substring(TOKEN_PREFIX.length());
//            String email = jwtService.extractEmail(token);
//
//            User user = userRepo.findByEmail(email)
//                    .orElseThrow(() -> new UsernameNotFoundException("Email not found"));
//
//            if (jwtService.validateToken(token,
//                    new org.springframework.security.core.userdetails.User(
//                            user.getEmail(),
//                            user.getPassword(),
//                            user.getRoles().stream().map(role -> new SimpleGrantedAuthority(role.name())).toList()))) {
//
//                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
//                        email,
//                        null,
//                        user.getRoles().stream().map(role -> new SimpleGrantedAuthority(role.name())).toList());
//
//                SecurityContextHolder.getContext().setAuthentication(authToken);
//            }
//        }

        chain.doFilter(req, res);
    }
}
