package org.example.security;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;

import javax.crypto.SecretKey;

import org.example.entities.User;
import org.example.exceptions.InvalidTokenException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;

@Service
public class JwtService {

    @Value("${security.jwt.secret-key}")
    private String secret;

    @Value("${security.jwt.expiration-time:86400000}")
    private long expirationTime;

    @Value("${security.jwt.signature-algorithm:HS256}")
    private String signatureAlgorithm;

    public User getJwtUser(String token) {
        try {
            Claims claims = extractAllClaims(token);
            User user = new User();
            user.setId(claims.get("id", String.class));
            user.setFullName(claims.getSubject());
            user.setEmail(claims.get("email", String.class));
            return user;
        } catch (ExpiredJwtException e) {
            throw e;
        } catch (MalformedJwtException | SignatureException | UnsupportedJwtException e) {
            throw new InvalidTokenException("Invalid JWT token", e);
        }
    }

    public Claims extractAllClaims(String token) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String generateToken(User user) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder()
                .setSubject(user.getFullName())
                .claim("id", user.getId())
                .claim("email", user.getEmail())
                .claim("name", user.getFullName())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + this.expirationTime))
                .signWith(key, SignatureAlgorithm.valueOf(this.signatureAlgorithm))
                .compact();
    }

    public String extractTimestamp(String token) {
        SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return formatter.format(this.extractAllClaims(token).getExpiration());
    }

    public boolean isTokenValid(String token, String email) {
        try {
            String extracted = getJwtUser(token).getEmail();
            Date expiration = extractAllClaims(token).getExpiration();
            return extracted.equals(email) && expiration.after(new Date());
        } catch (Exception e) {
            return false;
        }
    }
}
