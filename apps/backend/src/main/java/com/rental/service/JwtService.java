package com.rental.service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import com.rental.entity.AppRole;
import com.rental.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;
    
    
    @Value("${jwt.expirationTime}")
    private long expirationTime;
    
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

//    public String generateToken(User user) {
//        Map<String, Object> claims = new HashMap<>();
//        claims.put("roles", user.getRoles());
//
//        return Jwts.builder()
//                .setClaims(claims)
//                .setSubject(user.getEmail())
//                .setIssuedAt(new Date())
//
//                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
//
//                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
//                .compact();
//    }
    
 // com.rental.service.JwtService
    public String generateToken(User user) {
        Map<String, Object> claims = new HashMap<>();

        // enum roles (USER/ADMIN ...)
        var enumRoles = user.getRoles().stream().map(Enum::name).toList();
        // RBAC roles from sec_user_roles (ADMIN, SUPER_ADMIN, ...)
        var rbacRoles = user.getDynRoles().stream().map(AppRole::getName).toList();

        // token should contain the union that the frontend can trust
        var merged = new java.util.HashSet<String>();
        merged.addAll(enumRoles);
        merged.addAll(rbacRoles);

        claims.put("roles", merged);
        claims.put("email", user.getEmail()); // handy for X-Admin-Email header

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(user.getEmail())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expirationTime))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }


    public String extractEmail(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        final String email = extractEmail(token);
        return email.equals(userDetails.getUsername());
    }
}
