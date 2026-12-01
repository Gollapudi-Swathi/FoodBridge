
package com.foodbridge.user.controller;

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
import com.foodbridge.user.util.DBConnection;
import com.foodbridge.user.util.JwtUtil;

public class UserStatsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> result = new HashMap<>();

        String authorization = request.getHeader("Authorization");

        if (authorization == null ||
                !authorization.startsWith("Bearer ")) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            result.put("status", "error");
            result.put("message", "Authorization token required.");

            mapper.writeValue(response.getWriter(), result);
            return;
        }

        try {

            String token = authorization.substring(7);

            String role = JwtUtil.getRole(token);

            if (!"ADMIN".equals(role)) {

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);

                result.put("status", "error");
                result.put("message", "Admin access only.");

                mapper.writeValue(response.getWriter(), result);
                return;
            }

            String sql =
                    "SELECT " +
                    "COUNT(*) AS totalUsers, " +
                    "SUM(CASE WHEN role = 'DONOR' THEN 1 ELSE 0 END) AS totalDonors, " +
                    "SUM(CASE WHEN role = 'NGO' THEN 1 ELSE 0 END) AS totalNGOs, " +
                    "SUM(CASE WHEN role = 'VOLUNTEER' THEN 1 ELSE 0 END) AS totalVolunteers " +
                    "FROM users WHERE account_status = 'ACTIVE'";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {

                    Map<String, Integer> stats = new HashMap<>();

                    stats.put("totalUsers", rs.getInt("totalUsers"));
                    stats.put("totalDonors", rs.getInt("totalDonors"));
                    stats.put("totalNGOs", rs.getInt("totalNGOs"));
                    stats.put("totalVolunteers", rs.getInt("totalVolunteers"));

                    result.put("status", "success");
                    result.put("stats", stats);

                    response.setStatus(HttpServletResponse.SC_OK);

                    mapper.writeValue(response.getWriter(), result);
                }
            }

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_UNAUTHORIZED);

            result.clear();
            result.put("status", "error");
            result.put("message", "Invalid token or unable to retrieve user statistics.");

            mapper.writeValue(response.getWriter(), result);
        }
    }
}
