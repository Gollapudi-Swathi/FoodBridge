
package com.foodbridge.donation.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.JwtUtil;

public class UpdateDonationStatusServlet extends HttpServlet {

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res) throws IOException {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setHeaders(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        PrintWriter out = res.getWriter();

        try {

            // Validate JWT token
            String header = req.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                out.print("{\"status\":\"error\","
                        + "\"message\":\"Token missing\"}");
                return;
            }

            String token = header.substring(7);

            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                out.print("{\"status\":\"error\","
                        + "\"message\":\"NGO access only\"}");
                return;
            }

            // Get donation ID
            String id = req.getParameter("donationId");

            if (id == null || !id.matches("[1-9][0-9]*")) {
                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print("{\"status\":\"error\","
                        + "\"message\":\"Invalid donation ID\"}");
                return;
            }

            int donationId = Integer.parseInt(id);

            // Only allow acceptance through this endpoint
         // Allow only ACCEPTED or ASSIGNED
            String decision = req.getParameter("decision");

            if (!"ACCEPTED".equals(decision) &&
                !"ASSIGNED".equals(decision)) {

                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"Invalid donation status\"}");

                return;
            }

            String sql;

            if ("ACCEPTED".equals(decision)) {

                sql = "UPDATE donations d "
                    + "JOIN food_details f "
                    + "ON d.donation_id = f.donation_id "
                    + "SET d.status = 'ACCEPTED' "
                    + "WHERE d.donation_id = ? "
                    + "AND d.status = 'PENDING' "
                    + "AND f.safe_until > NOW()";

            } else {

                sql = "UPDATE donations d "
                    + "JOIN food_details f "
                    + "ON d.donation_id = f.donation_id "
                    + "SET d.status = 'ASSIGNED' "
                    + "WHERE d.donation_id = ? "
                    + "AND d.status = 'ACCEPTED' "
                    + "AND f.safe_until > NOW()";
            }
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, donationId);

                int result = ps.executeUpdate();

                if (result > 0) {

                    out.print("{\"status\":\"success\","
                            + "\"message\":\"Donation accepted successfully\"}");

                } else {

                    res.setStatus(HttpServletResponse.SC_CONFLICT);

                    out.print("{\"status\":\"error\","
                            + "\"message\":\"Donation is no longer available\"}");
                }
            }

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            out.print("{\"status\":\"error\","
                    + "\"message\":\"Invalid or expired token\"}");
        }
    }

    private void setHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");

        res.setHeader("Access-Control-Allow-Methods",
                "POST, OPTIONS");

        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");
    }
}
