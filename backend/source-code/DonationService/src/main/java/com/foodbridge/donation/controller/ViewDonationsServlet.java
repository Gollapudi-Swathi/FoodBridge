
package com.foodbridge.donation.controller;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.donation.model.Donation;
import com.foodbridge.donation.service.DonationService;
import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.UserDBConnection;
import com.foodbridge.donation.util.JwtUtil;

public class ViewDonationsServlet extends HttpServlet {

    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res) throws IOException {

        setCorsHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    protected void doGet(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setCorsHeaders(res);

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        PrintWriter out = res.getWriter();

        try {

            // 1. Get JWT token from Authorization header
            String authHeader = req.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {

                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                out.print("{\"error\":\"Authorization token missing\"}");
                return;
            }

            String token = authHeader.substring(7);

            // 2. Verify token and get user ID
            int userId = JwtUtil.getUserId(token);

            // 3. Check user role
            String role = JwtUtil.getRole(token);

            if (!"DONOR".equals(role)) {

                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                out.print("{\"error\":\"Access denied\"}");
                return;
            }

            // 4. Find donor ID using user ID
            int donorId = -1;

            String sql = "SELECT donor_id FROM donors WHERE user_id = ?";

            try (Connection con = UserDBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, userId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        donorId = rs.getInt("donor_id");
                    }
                }
            }

            if (donorId == -1) {

                res.setStatus(HttpServletResponse.SC_NOT_FOUND);
                out.print("{\"error\":\"Donor profile not found\"}");
                return;
            }

            // 5. Retrieve donations from donation_db
            DonationService service = new DonationService();

            List<Donation> donations = service.getDonations(donorId);

            // 6. Convert donation records into JSON
            out.print("[");

            for (int i = 0; i < donations.size(); i++) {

                Donation d = donations.get(i);

                if (i > 0) {
                    out.print(",");
                }

                out.print("{");

                out.print("\"donationId\":" + d.getDonationId() + ",");
                out.print("\"donorId\":" + d.getDonorId() + ",");
                out.print("\"foodName\":\"" + escapeJSON(d.getFoodName()) + "\",");
                out.print("\"foodType\":\"" + escapeJSON(d.getFoodType()) + "\",");
                out.print("\"description\":\"" + escapeJSON(d.getDescription()) + "\",");
                out.print("\"quantity\":" + d.getQuantity() + ",");
                out.print("\"unit\":\"" + escapeJSON(d.getUnit()) + "\",");
                out.print("\"status\":\"" + escapeJSON(d.getStatus()) + "\",");
                out.print("\"submittedDate\":\"" +
                        escapeJSON(d.getSubmittedDate() == null
                                ? ""
                                : d.getSubmittedDate()) + "\",");
                out.print("\"ngoName\":\"Not Assigned\"");

                out.print("}");
            }

            out.print("]");

        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException e) {

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            out.print("{\"error\":\"Invalid or expired token\"}");

        } catch (Exception e) {

            e.printStackTrace();

            if (!res.isCommitted()) {
                res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                out.print("{\"error\":\"Unable to retrieve donations\"}");
            }
        }
    }

    private void setCorsHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");

        res.setHeader("Access-Control-Allow-Methods",
                "GET, OPTIONS");

        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");
    }

    private String escapeJSON(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }
}
