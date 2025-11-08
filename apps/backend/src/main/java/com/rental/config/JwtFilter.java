package com.rental.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.rental.entity.User;
import com.rental.repository.UserRepository;
import com.rental.service.JwtService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * JWT authentication filter.
 *
 * Builds authorities from the UNION of:
 *  - "roles" claim in the JWT (ADMIN, SUPER_ADMIN, etc)
 *  - legacy enum roles on User (Role enum)
 *  - dynamic RBAC roles (sec_user_roles join)
 *
 * Then validates the token and sets the Authentication in the context.
 */
@Component
public class JwtFilter extends OncePerRequestFilter {

    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepo;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
    	
        final String authHeader = req.getHeader(HttpHeaders.AUTHORIZATION);
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            chain.doFilter(req, res);
            return;
        }

        final String token = authHeader.substring(7);
        
        final String email;
        try {
            email = jwtService.extractEmail(token);
        } catch (Exception e) {
            chain.doFilter(req, res);
            return;
        }

        final User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Email not found: " + email));

        final Set<String> tokenRoles = extractRolesFromToken(token);

        final Set<String> dbEnumRoles = user.getRoles()
                .stream()
                .filter(Objects::nonNull)
                .map(Enum::name)
                .collect(Collectors.toSet());

        final Set<String> dbDynRoles = user.getDynRoles()
                .stream()
                .filter(Objects::nonNull)
                .map(r -> r.getName())
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        final Set<SimpleGrantedAuthority> mergedAuthorities =
                Stream.concat(tokenRoles.stream(),
                        Stream.concat(dbEnumRoles.stream(), dbDynRoles.stream()))
                      .filter(Objects::nonNull)
                      .map(String::trim)
                      .filter(s -> !s.isEmpty())
                      .map(SimpleGrantedAuthority::new)
                      .collect(Collectors.toCollection(LinkedHashSet::new));

        final org.springframework.security.core.userdetails.User principal =
                new org.springframework.security.core.userdetails.User(
                        user.getEmail(),
                        user.getPassword(),
                        mergedAuthorities
                );

        if (jwtService.validateToken(token, principal)) {
            final UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }

        chain.doFilter(req, res);
    }

    /**
     * Safely extracts "roles" claim as a set of strings from a JWT without verifying the signature.
     * Signature is verified later by jwtService.validateToken before we set Authentication.
     */
    private Set<String> extractRolesFromToken(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) return Set.of();

            String payloadJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

            int idx = payloadJson.indexOf("\"roles\"");
            if (idx < 0) return Set.of();

            int colon = payloadJson.indexOf(':', idx);
            if (colon < 0) return Set.of();

            int start = payloadJson.indexOf('[', colon);
            int end   = payloadJson.indexOf(']', colon);
            if (start < 0 || end < 0 || end <= start) return Set.of();

            String array = payloadJson.substring(start + 1, end); // e.g. "ADMIN","SUPER_ADMIN"
            String[] items = array.split(",");

            Set<String> out = new LinkedHashSet<>();
            for (String raw : items) {
                String v = raw.trim();
                if (v.startsWith("\"")) v = v.substring(1);
                if (v.endsWith("\"")) v = v.substring(0, v.length() - 1);
                if (!v.isBlank()) out.add(v);
            }
            return out;
        } catch (Exception ignore) {
            return Set.of();
        }
    }
}
