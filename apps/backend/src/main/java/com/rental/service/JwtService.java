package com.rental.service;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.rental.entity.AppRole;
import com.rental.entity.User;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expirationTime}")
    private long expirationTime;

    public String generateToken(User user) {
        Map<String, Object> claims = new HashMap<>();

        // enum roles (USER / ADMIN / etc)
        var enumRoles = user.getRoles().stream()
                .map(Enum::name)
                .toList();

        // RBAC roles from sec_user_roles
        var rbacRoles = user.getDynRoles().stream()
                .map(AppRole::getName)
                .toList();

        Set<String> merged = new HashSet<>();
        merged.addAll(enumRoles);
        merged.addAll(rbacRoles);

        claims.put("roles", merged);
        claims.put("email", user.getEmail());

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getEmail())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                // OLD jjwt style: algorithm first, then secret/key
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }

    public String extractEmail(String token) {
        // OLD jjwt style: use parser(), not parserBuilder()
        return Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String email = extractEmail(token);
        return email.equals(userDetails.getUsername());
    }
}
