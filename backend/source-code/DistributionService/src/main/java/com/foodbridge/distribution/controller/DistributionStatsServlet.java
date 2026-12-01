
package com.foodbridge.distribution.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.distribution.util.DBConnection;
import com.foodbridge.distribution.util.JwtUtil;

public class DistributionStatsServlet extends HttpServlet {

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
                "COUNT(*) AS totalDistributions, " +
                "SUM(CASE WHEN verification_status = 'PENDING' THEN 1 ELSE 0 END) AS pendingDistributions, " +
                "SUM(CASE WHEN verification_status = 'VERIFIED' THEN 1 ELSE 0 END) AS verifiedDistributions, " +
                "SUM(CASE WHEN verification_status = 'REJECTED' THEN 1 ELSE 0 END) AS rejectedDistributions " +
                "FROM distribution_reports";

            try (Connection con = DBConnection.getConnection()) {

                if (con == null) {
                    throw new Exception("Database connection failed.");
                }

                try (PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        Map<String, Object> stats = new HashMap<>();

                        stats.put("totalDistributions",
                                rs.getInt("totalDistributions"));

                        stats.put("pendingDistributions",
                                rs.getInt("pendingDistributions"));

                        stats.put("verifiedDistributions",
                                rs.getInt("verifiedDistributions"));

                        stats.put("rejectedDistributions",
                                rs.getInt("rejectedDistributions"));

                        result.put("status", "success");
                        result.put("stats", stats);
                        result.put("message",
                                "Distribution statistics loaded successfully.");
                    }
                }
            }

            mapper.writeValue(response.getWriter(), result);

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            result.clear();
            result.put("status", "error");
            result.put("message", "Unable to load distribution statistics.");

            mapper.writeValue(response.getWriter(), result);
        }
    }
}
