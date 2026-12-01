
package com.foodbridge.donation.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.JwtUtil;

public class CompleteDonationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doOptions(HttpServletRequest request,
            HttpServletResponse response) throws IOException {
        setHeaders(response);
        response.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        setHeaders(response);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {
            String header = request.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Token missing\"}");
                return;
            }

            String token = header.substring(7);
            String role = JwtUtil.getRole(token);

            if (!"NGO".equalsIgnoreCase(role)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"NGO access only\"}");
                return;
            }

            StringBuilder body = new StringBuilder();
            try (BufferedReader reader = request.getReader()) {
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            JsonNode data = mapper.readTree(body.toString());
            int donationId = data.path("donationId").asInt(0);

            if (donationId <= 0) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Invalid donation ID\"}");
                return;
            }

            String sql =
                "UPDATE donations d " +
                "SET d.status = 'COMPLETED' " +
                "WHERE d.donation_id = ? " +
                "AND d.status = 'ASSIGNED' " +
                "AND EXISTS (" +
                "  SELECT 1 FROM food_details f " +
                "  WHERE f.donation_id = d.donation_id " +
                "  AND f.safe_until > NOW()" +
                ")";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, donationId);
                int updated = ps.executeUpdate();

                if (updated == 0) {
                    response.setStatus(HttpServletResponse.SC_CONFLICT);
                    response.getWriter().write(
                        "{\"status\":\"error\",\"message\":" +
                        "\"Donation could not be completed. Check its current status and food safety date.\"}");
                    return;
                }
            }

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(
                "{\"status\":\"success\",\"message\":\"Donation completed successfully\"}");

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Unable to complete donation\"}");
        }
    }

    private void setHeaders(HttpServletResponse response) {
        response.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Methods",
                "POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");
    }
}
