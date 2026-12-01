
package com.foodbridge.user.service;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;

import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import com.foodbridge.user.model.User;
import com.foodbridge.user.model.Donor;
import com.foodbridge.user.model.UserAddress;
import com.foodbridge.user.util.DBConnection;

public class UserService {

    // Register a new user
    public boolean registerUser(User user, UserAddress address, Donor donor) {

        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {

            con = DBConnection.getConnection();
            con.setAutoCommit(false);

            String sql = "INSERT INTO users "
                    + "(full_name,email,password_hash,phone,role) "
                    + "VALUES(?,?,?,?,?)";

            String hashedPassword = hashPassword(user.getPassword());

            ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            ps.setString(1, user.getFullName());
            ps.setString(2, user.getEmail());
            ps.setString(3, hashedPassword);
            ps.setString(4, user.getPhone());
            ps.setString(5, user.getRole());

            ps.executeUpdate();

            rs = ps.getGeneratedKeys();

            int userId = 0;

            if (rs.next()) {
                userId = rs.getInt(1);
            } else {
                throw new SQLException("User ID not generated");
            }

            rs.close();
            ps.close();

            // Insert user address
            String sql1 = "INSERT INTO user_addresses "
                    + "(user_id,address,city,state,pincode) "
                    + "VALUES(?,?,?,?,?)";

            ps = con.prepareStatement(sql1);

            ps.setInt(1, userId);
            ps.setString(2, address.getAddress());
            ps.setString(3, address.getCity());
            ps.setString(4, address.getState());
            ps.setString(5, address.getPincode());

            ps.executeUpdate();
            ps.close();

            // Insert donor details
            if (user.getRole().equalsIgnoreCase("DONOR")) {

                String sql2 = "INSERT INTO donors "
                        + "(user_id,donor_type,organization_name) "
                        + "VALUES(?,?,?)";

                ps = con.prepareStatement(sql2);

                ps.setInt(1, userId);
                ps.setString(2, donor.getDonorType());
                ps.setString(3, donor.getOrganizationName());

                ps.executeUpdate();
                ps.close();
            }

            con.commit();

            return true;

        } catch (Exception e) {

            try {
                if (con != null) {
                    con.rollback();
                }
            } catch (SQLException ex) {
                ex.printStackTrace();
            }

            e.printStackTrace();
            return false;

        } finally {

            try {
                if (rs != null && !rs.isClosed()) {
                    rs.close();
                }

                if (ps != null) {
                    ps.close();
                }

                if (con != null) {
                    con.setAutoCommit(true);
                    con.close();
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    // Login user
    public User loginUser(String email, String password) {

        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {

            con = DBConnection.getConnection();

            String sql = "SELECT * FROM users WHERE email=?";

            ps = con.prepareStatement(sql);
            ps.setString(1, email);

            rs = ps.executeQuery();

            if (rs.next()) {

                String storedPassword = rs.getString("password_hash");

                if (verifyPassword(password, storedPassword)) {

                    if (rs.getString("account_status").equalsIgnoreCase("ACTIVE")) {

                        User user = new User();

                        user.setUserId(rs.getInt("user_id"));
                        user.setFullName(rs.getString("full_name"));
                        user.setEmail(rs.getString("email"));
                        user.setPhone(rs.getString("phone"));
                        user.setRole(rs.getString("role"));
                        user.setAccountStatus(rs.getString("account_status"));

                        return user;
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();

        } finally {

            try {
                if (rs != null) {
                    rs.close();
                }

                if (ps != null) {
                    ps.close();
                }

                if (con != null) {
                    con.close();
                }

            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        return null;
    }

    // Generate password hash
    private String hashPassword(String password) throws Exception {

        int iterations = 65536;

        byte[] salt = new byte[16];

        SecureRandom random = new SecureRandom();
        random.nextBytes(salt);

        KeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, iterations, 256);

        SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

        byte[] hash = factory.generateSecret(spec).getEncoded();

        return iterations + ":"
                + Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(hash);
    }

    // Verify password
    private boolean verifyPassword(String password, String storedHash)
            throws Exception {

        String parts[] = storedHash.split(":");

        int iterations = Integer.parseInt(parts[0]);

        byte salt[] = Base64.getDecoder().decode(parts[1]);

        byte originalHash[] = Base64.getDecoder().decode(parts[2]);

        KeySpec spec = new PBEKeySpec(
                password.toCharArray(), salt, iterations, 256);

        SecretKeyFactory factory =
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");

        byte newHash[] = factory.generateSecret(spec).getEncoded();

        return java.security.MessageDigest.isEqual(originalHash, newHash);
    }
 // Get all donors
    public List<Map<String, Object>> getAllDonors() {

        List<Map<String, Object>> donors = new ArrayList<>();

        String sql = "SELECT user_id, full_name, email, phone, "
                   + "account_status, created_at "
                   + "FROM users WHERE role = 'DONOR' "
                   + "ORDER BY user_id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> donor = new HashMap<>();

                donor.put("userId", rs.getInt("user_id"));
                donor.put("fullName", rs.getString("full_name"));
                donor.put("email", rs.getString("email"));
                donor.put("phone", rs.getString("phone"));
                donor.put("accountStatus", rs.getString("account_status"));
                donor.put("createdAt", rs.getTimestamp("created_at"));

                donors.add(donor);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return donors;
    }


    // Activate or deactivate donor account
    public boolean updateDonorStatus(int userId, String status) {

        if (!"ACTIVE".equalsIgnoreCase(status)
                && !"INACTIVE".equalsIgnoreCase(status)) {
            return false;
        }

        String sql = "UPDATE users SET account_status = ? "
                   + "WHERE user_id = ? AND role = 'DONOR'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status.toUpperCase());
            ps.setInt(2, userId);

            return ps.executeUpdate() > 0;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    public List<Map<String, Object>> getAllNGOs() {

        List<Map<String, Object>> ngos = new ArrayList<>();

        String sql = "SELECT user_id, full_name, email, phone, " +
                     "account_status, created_at " +
                     "FROM users WHERE role = 'NGO'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Map<String, Object> ngo = new HashMap<>();

                ngo.put("userId", rs.getInt("user_id"));
                ngo.put("fullName", rs.getString("full_name"));
                ngo.put("email", rs.getString("email"));
                ngo.put("phone", rs.getString("phone"));
                ngo.put("accountStatus", rs.getString("account_status"));
                ngo.put("createdAt", rs.getTimestamp("created_at"));

                ngos.add(ngo);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return ngos;
    }
    public boolean updateNGOStatus(int userId, String status) {

        String sql = "UPDATE users SET account_status = ? " +
                     "WHERE user_id = ? AND role = 'NGO'";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, status);
            ps.setInt(2, userId);

            int rows = ps.executeUpdate();

            return rows > 0;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

public List<Map<String, Object>> getAllVolunteers() {

    List<Map<String, Object>> volunteers = new ArrayList<>();

    String sql = "SELECT user_id, full_name, email, phone, account_status, created_at "
               + "FROM users WHERE role = 'VOLUNTEER'";

    try (Connection con = DBConnection.getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {

        while (rs.next()) {

            Map<String, Object> volunteer = new HashMap<>();

            volunteer.put("userId", rs.getInt("user_id"));
            volunteer.put("fullName", rs.getString("full_name"));
            volunteer.put("email", rs.getString("email"));
            volunteer.put("phone", rs.getString("phone"));
            volunteer.put("accountStatus", rs.getString("account_status"));
            volunteer.put("createdAt", rs.getTimestamp("created_at"));

            volunteers.add(volunteer);
        }

    } catch (Exception e) {
        e.printStackTrace();
    }

    return volunteers;
}

}

