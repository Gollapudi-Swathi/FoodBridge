package com.foodbridge.donation.util;
import java.util.Date;
import javax.crypto.SecretKey;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

public class JwtUtil {

    // Temporary secret for local development.
    // Use the SAME secret in DonationService.
    private static final String SECRET =
            "FoodBridgeSecretKeyForJWT2026Secure";

    private static final SecretKey KEY =
            Keys.hmacShaKeyFor(SECRET.getBytes());

    public static String generateToken(int userId, String role) {

        long currentTime = System.currentTimeMillis();

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(new Date(currentTime))
                .expiration(new Date(currentTime + 86400000))
                .signWith(KEY)
                .compact();
    }

    public static int getUserId(String token) {

        String userId = Jwts.parser()
                .verifyWith(KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();

        return Integer.parseInt(userId);
    }

    public static String getRole(String token) {

        return Jwts.parser()
                .verifyWith(KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("role", String.class);
    }
}
