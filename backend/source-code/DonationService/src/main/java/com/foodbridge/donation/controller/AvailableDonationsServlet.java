
package com.foodbridge.donation.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.JwtUtil;

public class AvailableDonationsServlet extends HttpServlet {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res) throws IOException {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setHeaders(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        PrintWriter out = res.getWriter();

        // 1. Validate JWT token
        String header = req.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            out.print("{\"status\":\"error\","
                    + "\"message\":\"Token missing\"}");
            return;
        }

        String token = header.substring(7);

        try {
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"NGO access only\"}");
                return;
            }

        } catch (Exception e) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            out.print("{\"status\":\"error\","
                    + "\"message\":\"Invalid or expired token\"}");
            return;
        }

        // 2. Retrieve available donations
        String sql = "SELECT d.donation_id, d.food_name, "
                + "d.food_type, d.description, d.quantity, "
                + "d.unit, d.created_at, f.safe_until, "
                + "p.city, p.available_from, p.available_until "
                + "FROM donations d "
                + "JOIN food_details f "
                + "ON d.donation_id = f.donation_id "
                + "JOIN pickup_details p "
                + "ON d.donation_id = p.donation_id "
                + "WHERE d.status = 'PENDING' "
                + "AND f.safe_until > NOW() "
                + "ORDER BY d.created_at DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            ArrayNode donations = mapper.createArrayNode();

            while (rs.next()) {

                ObjectNode donation = mapper.createObjectNode();

                donation.put("donationId",
                        rs.getInt("donation_id"));

                donation.put("foodName",
                        rs.getString("food_name"));

                donation.put("foodType",
                        rs.getString("food_type"));

                donation.put("description",
                        rs.getString("description"));

                donation.put("quantity",
                        rs.getBigDecimal("quantity"));

                donation.put("unit",
                        rs.getString("unit"));

                donation.put("submittedDate",
                        rs.getString("created_at"));

                donation.put("safeUntil",
                        rs.getString("safe_until"));

                donation.put("city",
                        rs.getString("city"));

                donation.put("availableFrom",
                        rs.getString("available_from"));

                donation.put("availableUntil",
                        rs.getString("available_until"));

                donations.add(donation);
            }

            out.print(mapper.writeValueAsString(donations));

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            out.print("{\"status\":\"error\","
                    + "\"message\":\"Unable to retrieve donations\"}");
        }
    }

    private void setHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");

        res.setHeader("Access-Control-Allow-Methods",
                "GET, OPTIONS");

        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");
    }
}
