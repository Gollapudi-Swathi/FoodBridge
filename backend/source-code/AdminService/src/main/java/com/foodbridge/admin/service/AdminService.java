
package com.foodbridge.admin.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import com.foodbridge.admin.model.Admin;
import com.foodbridge.admin.util.DBConnection;

public class AdminService {

    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;

    // Generate secure password hash
    public  static String hashPassword(String password) {

        try {

            byte[] salt = new byte[16];

            SecureRandom random = new SecureRandom();
            random.nextBytes(salt);

            KeySpec spec = new PBEKeySpec(
                    password.toCharArray(),
                    salt,
                    ITERATIONS,
                    KEY_LENGTH
            );

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return ITERATIONS + ":" +
                    Base64.getEncoder().encodeToString(salt) + ":" +
                    Base64.getEncoder().encodeToString(hash);

        } catch (Exception e) {

            e.printStackTrace();
            return null;
        }
    }


    // Verify entered password
    private boolean verifyPassword(String password, String storedHash) {

        try {

            String[] parts = storedHash.split(":");

            if (parts.length != 3) {
                return false;
            }

            int iterations = Integer.parseInt(parts[0]);

            byte[] salt = Base64.getDecoder().decode(parts[1]);

            byte[] originalHash = Base64.getDecoder().decode(parts[2]);

            KeySpec spec = new PBEKeySpec(
                    password.toCharArray(),
                    salt,
                    iterations,
                    originalHash.length * 8
            );

            SecretKeyFactory factory =
                    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

            byte[] enteredHash = factory.generateSecret(spec).getEncoded();

            return java.security.MessageDigest.isEqual(
                    originalHash,
                    enteredHash
            );

        } catch (Exception e) {

            e.printStackTrace();
            return false;
        }
    }


    // Admin Login Authentication
    public Admin authenticateAdmin(String email, String password) {

        String sql = "SELECT * FROM admins WHERE email = ?";

        try (
            Connection con = DBConnection.getConnection();

            PreparedStatement ps = con.prepareStatement(sql)
        ) {

            if (con == null) {
                return null;
            }

            ps.setString(1, email);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    String storedPassword = rs.getString("password_hash");

                    String status = rs.getString("status");

                    if (!"ACTIVE".equalsIgnoreCase(status)) {
                        return null;
                    }

                    if (verifyPassword(password, storedPassword)) {

                        Admin admin = new Admin();

                        admin.setAdminId(rs.getInt("admin_id"));
                        admin.setFullName(rs.getString("full_name"));
                        admin.setEmail(rs.getString("email"));
                        admin.setPhone(rs.getString("phone"));
                        admin.setStatus(status);
                        admin.setCreatedAt(rs.getTimestamp("created_at"));

                        return admin;
                    }
                }
            }

        } catch (Exception e) {

            e.printStackTrace();
        }

        return null;
    }

}
