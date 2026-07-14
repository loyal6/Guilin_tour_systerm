package com.guilin.tourism.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

    private Key getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username, String role) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parserBuilder().setSigningKey(getKey()).build()
                   .parseClaimsJws(token).getBody();
    }

    public boolean validateToken(String token) {
        try { parseToken(token); return true; } catch (Exception e) { return false; }
    }

    public Long getUserId(String token)   { return Long.valueOf(parseToken(token).getSubject()); }
    public String getUsername(String token){ return (String) parseToken(token).get("username"); }
    public String getRole(String token)    { return (String) parseToken(token).get("role"); }
}
