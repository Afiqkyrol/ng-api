package com.cerouno.mythrift.core.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;

/**
 * Signs and checks the API's login tokens. The signing secret comes from app.jwt.secret (APP_JWT_SECRET on the server), so
 * every environment has its own and none is kept in the code.
 */
@Component
public class JwtSecurity {

    private static final long EXPIRATION_TIME = 1000L * 60 * 60 * 24 * 90;
    private static String secretKey;

    public JwtSecurity(@Value("${app.jwt.secret}") String secret) {
        if (secret == null || secret.length() < 64) {
            throw new IllegalStateException("app.jwt.secret must be set to a random string of at least 64 characters.");
        }
        secretKey = secret;
    }

    public static String generateToken(Long userId, Long roleId) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("roles", roleId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SignatureAlgorithm.HS256, secretKey)
                .compact();
    }

    public static Long extractUserId(String token) {
        return Long.valueOf(Jwts.parser().setSigningKey(secretKey).parseClaimsJws(token).getBody().getSubject());
    }

    public static Long extractUserRole(String token) {
        return Jwts.parser().setSigningKey(secretKey).parseClaimsJws(token).getBody().get("roles", Long.class);
    }

    public static boolean validateToken(String token) {
        try {
            return Jwts.parser().setSigningKey(secretKey).parseClaimsJws(token).getBody().size() > 0;
        } catch (Exception e) {
            return false;
        }
    }
}
