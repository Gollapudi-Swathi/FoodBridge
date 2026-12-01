
package com.foodbridge.donation.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.JwtUtil;

import java.util.HashMap;
import java.util.Map;


public class DonationStatsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> result = new HashMap<>();

        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                result.put("status", "error");
                result.put("message", "Authorization token is required.");
                mapper.writeValue(response.getWriter(), result);
                return;
            }

            String token = authHeader.substring(7);

            String role = JwtUtil.getRole(token);

            if (!"ADMIN".equals(role)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                result.put("status", "error");
                result.put("message", "Admin access required.");
                mapper.writeValue(response.getWriter(), result);
                return;
            }

            String sql =
                "SELECT " +
                "COUNT(*) AS totalDonations, " +
                "SUM(CASE WHEN UPPER(status) = 'PENDING' THEN 1 ELSE 0 END) AS pendingDonations, " +
                "SUM(CASE WHEN UPPER(status) = 'ASSIGNED' THEN 1 ELSE 0 END) AS inProgressDonations, " +
                "SUM(CASE WHEN UPPER(status) NOT IN ('PENDING', 'ASSIGNED') THEN 1 ELSE 0 END) AS completedDonations " +
                "FROM donations";

            try (Connection con = DBConnection.getConnection()) {

                if (con == null) {
                    throw new Exception("Database connection failed.");
                }

                try (PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        Map<String, Object> stats = new HashMap<>();

                        stats.put("totalDonations",
                                rs.getInt("totalDonations"));

                        stats.put("pendingDonations",
                                rs.getInt("pendingDonations"));

                        stats.put("inProgressDonations",
                                rs.getInt("inProgressDonations"));

                        stats.put("completedDonations",
                                rs.getInt("completedDonations"));

                        result.put("status", "success");
                        result.put("stats", stats);
                        result.put("message",
                                "Donation statistics loaded successfully.");
                    }
                }
            }

            mapper.writeValue(response.getWriter(), result);

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            result.clear();
            result.put("status", "error");
            result.put("message", "Unable to load donation statistics.");

            mapper.writeValue(response.getWriter(), result);
        }
    }
}
