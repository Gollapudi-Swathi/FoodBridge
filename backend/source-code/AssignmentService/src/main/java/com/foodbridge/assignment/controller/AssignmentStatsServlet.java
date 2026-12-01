
package com.foodbridge.assignment.controller;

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
import com.foodbridge.assignment.util.DBConnection;
import com.foodbridge.assignment.util.JwtUtil;

public class AssignmentStatsServlet extends HttpServlet {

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
                "COUNT(*) AS totalAssignments, " +
                "SUM(CASE WHEN pickup_status = 'ASSIGNED' THEN 1 ELSE 0 END) AS assignedAssignments, " +
                "SUM(CASE WHEN pickup_status = 'PICKED_UP' THEN 1 ELSE 0 END) AS pickedUpAssignments, " +
                "SUM(CASE WHEN distribution_status = 'DISTRIBUTED' THEN 1 ELSE 0 END) AS completedAssignments " +
                "FROM assignments";

            try (Connection con = DBConnection.getConnection()) {

                if (con == null) {
                    throw new Exception("Database connection failed.");
                }

                try (PreparedStatement ps = con.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        Map<String, Object> stats = new HashMap<>();

                        stats.put("totalAssignments",
                                rs.getInt("totalAssignments"));

                        stats.put("assignedAssignments",
                                rs.getInt("assignedAssignments"));

                        stats.put("pickedUpAssignments",
                                rs.getInt("pickedUpAssignments"));

                        stats.put("completedAssignments",
                                rs.getInt("completedAssignments"));

                        result.put("status", "success");
                        result.put("stats", stats);
                        result.put("message",
                                "Assignment statistics loaded successfully.");
                    }
                }
            }

            mapper.writeValue(response.getWriter(), result);

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            result.clear();
            result.put("status", "error");
            result.put("message", "Unable to load assignment statistics.");

            mapper.writeValue(response.getWriter(), result);
        }
    }
}
