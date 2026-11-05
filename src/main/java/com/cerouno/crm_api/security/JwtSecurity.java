package com.cerouno.crm_api.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class JwtSecurity {

    private static String SECRET_KEY = "6522c04281800f2445881e915989b0b0062902a7328d4b77d9eeb9250dd402987ff11273a64ef1969252189ce1116628374faff949798bae93ad5c2bb88bf9fc";
    private static long EXPIRATION_TIME = 1000L * 60 * 60 * 24 * 90;

    public static String generateToken(Long userId, Long roleId) {
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("roles", roleId)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }

    public static Long extractUserId(String token) {
        return Long.valueOf(Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token).getBody().getSubject());
    }

    public static Long extractUserRole(String token) {
        return Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token).getBody().get("roles", Long.class);
    }

    public static boolean validateToken(String token) {
        try{
            return Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token).getBody().size() > 0;
        }catch (Exception e){
            return false;
        }
    }
}