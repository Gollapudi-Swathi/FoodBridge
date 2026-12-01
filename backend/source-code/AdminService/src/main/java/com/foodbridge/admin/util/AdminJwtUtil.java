
package com.foodbridge.admin.util;

import java.util.Date;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

public class AdminJwtUtil {

    private static final String SECRET =
            "FoodBridgeSecretKeyForJWT2026Secure";

    private static final SecretKey KEY =
            Keys.hmacShaKeyFor(SECRET.getBytes());

    private static final long EXPIRATION_TIME =
            24 * 60 * 60 * 1000;


    // Generate Admin JWT Token
    public static String generateToken(int adminId, String email) {

        long currentTime = System.currentTimeMillis();

        return Jwts.builder()
                .subject(String.valueOf(adminId))
                .claim("email", email)
                .claim("role", "ADMIN")
                .issuedAt(new Date(currentTime))
                .expiration(new Date(currentTime + EXPIRATION_TIME))
                .signWith(KEY)
                .compact();
    }


    // Validate and read JWT token
    public static Claims validateToken(String token) {

        return Jwts.parser()
                .verifyWith(KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }


    // Get Admin ID
    public static int getAdminId(String token) {

        Claims claims = validateToken(token);

        return Integer.parseInt(claims.getSubject());
    }


    // Get Admin Role
    public static String getRole(String token) {

        Claims claims = validateToken(token);

        return claims.get("role", String.class);
    }

}
