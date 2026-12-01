
package com.foodbridge.admin.util;

import java.sql.Connection;
import java.sql.PreparedStatement;

import com.foodbridge.admin.service.AdminService;

public class CreateAdmin {

    public static void main(String[] args) {

        String email = "admin@foodbridge.com";

        // Set the new admin password here
        String password = "Admin@123";

        String hashedPassword =
                AdminService.hashPassword(password);

        String sql =
                "UPDATE admins SET password_hash = ?, status = 'ACTIVE' "
                + "WHERE email = ?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            if (con == null) {
                System.out.println("Database connection failed!");
                return;
            }

            ps.setString(1, hashedPassword);
            ps.setString(2, email);

            int rows = ps.executeUpdate();

            if (rows > 0) {
                System.out.println(
                        "Admin password updated successfully!");
            } else {
                System.out.println("Admin account not found!");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
