package com.example.rural_education_platform.util;

import com.example.rural_education_platform.exception.AppException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {

    private static final String LEGACY_PLACEHOLDER = "change-this-secret-in-env-make-it-at-least-32-chars-long";

    private final SecretKey secretKey;
    private final long accessExpiresInMillis;
    private final String issuer;
    private final String audience;

    public JwtUtil(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-expires-in}") String accessExpiresIn,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.audience}") String audience) {
        validateSecret(secret);
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiresInMillis = parseDuration(accessExpiresIn);
        this.issuer = issuer;
        this.audience = audience;
    }

    public String generateAccessToken(Integer userId, String username, String role) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + accessExpiresInMillis);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .issuer(issuer)
                .audience().add(audience).and()
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(secretKey)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Integer getUserId(String token) {
        return Integer.parseInt(parse(token).getSubject());
    }

    public String getUsername(String token) {
        return parse(token).get("username", String.class);
    }

    public String getUserRole(String token) {
        return parse(token).get("role", String.class);
    }

    public boolean validateToken(String token) {
        try {
            parse(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean isTokenExpired(String token) {
        try {
            return parse(token).getExpiration().before(new Date());
        } catch (ExpiredJwtException ex) {
            return true;
        } catch (JwtException ex) {
            return false;
        }
    }

    public boolean isExpired(String token) {
        return isTokenExpired(token);
    }

    private long parseDuration(String duration) {
        if (duration.endsWith("m")) {
            return Long.parseLong(duration.replace("m", "")) * 60 * 1000;
        }
        if (duration.endsWith("h")) {
            return Long.parseLong(duration.replace("h", "")) * 60 * 60 * 1000;
        }
        if (duration.endsWith("d")) {
            return Long.parseLong(duration.replace("d", "")) * 24 * 60 * 60 * 1000;
        }
        return Long.parseLong(duration) * 1000;
    }

    private void validateSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            throw AppException.internal("JWT_SECRET must be configured before the application starts");
        }
        if (LEGACY_PLACEHOLDER.equals(secret)) {
            throw AppException.internal("JWT_SECRET must not use the legacy placeholder value");
        }
        if (secret.length() < 32) {
            throw AppException.internal("JWT_SECRET must be at least 32 characters long");
        }
    }
}
