package com.foodbridge.user.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;

public class AdminTokenUtil {

    private static final String SECRET =
            "FoodBridgeSecretKeyForJWT2026Secure";

    private static final SecretKey KEY =
            Keys.hmacShaKeyFor(SECRET.getBytes());

    public static boolean isAdmin(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(KEY)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            String role = claims.get("role", String.class);

            return "ADMIN".equals(role);

        } catch (Exception e) {
            return false;
        }
    }
}
