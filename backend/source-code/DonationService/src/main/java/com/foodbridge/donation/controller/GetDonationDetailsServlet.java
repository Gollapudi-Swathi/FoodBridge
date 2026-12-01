
package com.foodbridge.donation.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.regex.Pattern;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.donation.util.DBConnection;
import com.foodbridge.donation.util.UserDBConnection;
import com.foodbridge.donation.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class GetDonationDetailsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VOLUNTEER_ASSIGNMENTS_URL =
        "http://localhost:8080/AssignmentService/volunteerAssignments";

    private void setCors(HttpServletResponse res) {
        res.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        res.setHeader("Access-Control-Allow-Credentials", "true");
    }

    @Override
    protected void doOptions(HttpServletRequest req,
                             HttpServletResponse res)
            throws ServletException, IOException {
        setCors(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse res)
            throws ServletException, IOException {

        setCors(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            // 1. Validate token
            String authHeader = req.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                sendError(res, 401, "Please login first");
                return;
            }

            String token = authHeader.substring(7);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            // 2. Validate role
            if (!"DONOR".equals(role) && !"VOLUNTEER".equals(role)) {
                sendError(res, 403, "You are not authorized to view donation details");
                return;
            }

            // 3. Validate donation ID
            String idValue = req.getParameter("donationId");

            if (idValue == null || !idValue.matches("[1-9][0-9]*")) {
                sendError(res, 400, "Invalid donation ID");
                return;
            }

            int donationId = Integer.parseInt(idValue);

            // 4. Verify volunteer assignment
            if ("VOLUNTEER".equals(role)) {

                if (!isDonationAssignedToVolunteer(donationId, token)) {
                    sendError(res, 403,
                        "This donation is not assigned to your volunteer account");
                    return;
                }
            }

            // 5. Verify donor ownership when logged in as donor
            int donorId = 0;

            if ("DONOR".equals(role)) {

                String donorSQL =
                    "SELECT donor_id FROM donors WHERE user_id = ?";

                try (
                    Connection userCon = UserDBConnection.getConnection();
                    PreparedStatement ps = userCon.prepareStatement(donorSQL)
                ) {
                    ps.setInt(1, userId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            sendError(res, 403, "Donor profile not found");
                            return;
                        }

                        donorId = rs.getInt("donor_id");
                    }
                }
            }

            // 6. Retrieve donation and food information
            String sql =
                "SELECT d.donation_id, d.donor_id, d.food_name, d.food_type, " +
                "d.description, d.quantity, d.unit, d.status, d.created_at, " +
                "f.prepared_at, f.safe_until, f.storage_type, f.packaging_status, " +
                "p.address, p.city, p.pincode, p.available_from, " +
                "p.available_until, p.instructions " +
                "FROM donations d " +
                "JOIN food_details f ON d.donation_id = f.donation_id " +
                "JOIN pickup_details p ON d.donation_id = p.donation_id " +
                "WHERE d.donation_id = ?";

            if ("DONOR".equals(role)) {
                sql += " AND d.donor_id = ?";
            }

            try (
                Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)
            ) {

                ps.setInt(1, donationId);

                if ("DONOR".equals(role)) {
                    ps.setInt(2, donorId);
                }

                try (ResultSet rs = ps.executeQuery()) {

                    if (!rs.next()) {
                        sendError(res, 404, "Donation not found");
                        return;
                    }

                    int actualDonorId = rs.getInt("donor_id");

                    // 7. Retrieve donor information from user_db
                    String donorName = "";
                    String donorPhone = "";
                    String donorEmail = "";

                    String donorDetailsSQL =
                        "SELECT COALESCE(NULLIF(d.organization_name, ''), " +
                        "u.full_name) AS donor_name, u.phone, u.email " +
                        "FROM donors d JOIN users u ON d.user_id = u.user_id " +
                        "WHERE d.donor_id = ?";

                    try (
                        Connection userCon = UserDBConnection.getConnection();
                        PreparedStatement donorPS =
                            userCon.prepareStatement(donorDetailsSQL)
                    ) {

                        donorPS.setInt(1, actualDonorId);

                        try (ResultSet donorRS = donorPS.executeQuery()) {

                            if (donorRS.next()) {
                                donorName = donorRS.getString("donor_name");
                                donorPhone = donorRS.getString("phone");
                                donorEmail = donorRS.getString("email");
                            }
                        }
                    }

                    // 8. Build JSON response
                    StringBuilder json = new StringBuilder();

                    json.append("{");
                    json.append("\"status\":\"success\",");
                    json.append("\"donation\":{");

                    json.append("\"donationId\":")
                        .append(rs.getInt("donation_id")).append(",");

                    json.append("\"foodName\":\"")
                        .append(escapeJSON(rs.getString("food_name"))).append("\",");

                    json.append("\"foodType\":\"")
                        .append(escapeJSON(rs.getString("food_type"))).append("\",");

                    json.append("\"description\":\"")
                        .append(escapeJSON(rs.getString("description"))).append("\",");

                    json.append("\"quantity\":")
                        .append(rs.getBigDecimal("quantity")).append(",");

                    json.append("\"unit\":\"")
                        .append(escapeJSON(rs.getString("unit"))).append("\",");

                    json.append("\"status\":\"")
                        .append(escapeJSON(rs.getString("status"))).append("\",");

                    json.append("\"submittedDate\":\"")
                        .append(timestampValue(rs.getTimestamp("created_at"))).append("\",");

                    json.append("\"preparedAt\":\"")
                        .append(timestampValue(rs.getTimestamp("prepared_at"))).append("\",");

                    json.append("\"safeUntil\":\"")
                        .append(timestampValue(rs.getTimestamp("safe_until"))).append("\",");

                    json.append("\"storageType\":\"")
                        .append(escapeJSON(rs.getString("storage_type"))).append("\",");

                    json.append("\"packagingStatus\":\"")
                        .append(escapeJSON(rs.getString("packaging_status"))).append("\",");

                    json.append("\"address\":\"")
                        .append(escapeJSON(rs.getString("address"))).append("\",");

                    json.append("\"city\":\"")
                        .append(escapeJSON(rs.getString("city"))).append("\",");

                    json.append("\"pincode\":\"")
                        .append(escapeJSON(rs.getString("pincode"))).append("\",");

                    json.append("\"availableFrom\":\"")
                        .append(timestampValue(rs.getTimestamp("available_from"))).append("\",");

                    json.append("\"availableUntil\":\"")
                        .append(timestampValue(rs.getTimestamp("available_until"))).append("\",");

                    json.append("\"instructions\":\"")
                        .append(escapeJSON(rs.getString("instructions"))).append("\",");

                    json.append("\"donorName\":\"")
                        .append(escapeJSON(donorName)).append("\",");

                    json.append("\"donorPhone\":\"")
                        .append(escapeJSON(donorPhone)).append("\",");

                    json.append("\"donorEmail\":\"")
                        .append(escapeJSON(donorEmail)).append("\"");

                    json.append("}");
                    json.append("}");

                    res.setStatus(HttpServletResponse.SC_OK);
                    res.getWriter().print(json.toString());
                }
            }

        } catch (JwtException e) {

            sendError(res, 401, "Invalid or expired login session");

        } catch (NumberFormatException e) {

            sendError(res, 400, "Invalid donation ID");

        } catch (Exception e) {

            e.printStackTrace();
            sendError(res, 500, "Unable to load donation details");
        }
    }

    // Verify donation assignment using AssignmentService
    private boolean isDonationAssignedToVolunteer(int donationId,
                                                   String token)
            throws Exception {

        String query = VOLUNTEER_ASSIGNMENTS_URL;

        URL url = new URL(query);

        HttpURLConnection con =
            (HttpURLConnection) url.openConnection();

        con.setRequestMethod("GET");
        con.setRequestProperty("Authorization", "Bearer " + token);
        con.setConnectTimeout(10000);
        con.setReadTimeout(10000);

        int responseCode = con.getResponseCode();

        BufferedReader reader;

        if (responseCode >= 200 && responseCode < 300) {
            reader = new BufferedReader(
                new InputStreamReader(
                    con.getInputStream(), StandardCharsets.UTF_8));
        } else {
            reader = new BufferedReader(
                new InputStreamReader(
                    con.getErrorStream(), StandardCharsets.UTF_8));
        }

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = reader.readLine()) != null) {
            response.append(line);
        }

        reader.close();
        con.disconnect();

        if (responseCode < 200 || responseCode >= 300) {
            throw new Exception("Unable to verify volunteer assignment");
        }

        String json = response.toString();

        if (!json.contains("\"status\":\"success\"")) {
            return false;
        }

        String pattern =
            "\"donationId\"\\s*:\\s*" + donationId + "\\s*(,|})";

        return Pattern.compile(pattern).matcher(json).find();
    }

    private String timestampValue(Timestamp value) {
        return value == null ? "" : value.toString();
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

    private void sendError(HttpServletResponse res,
                           int status,
                           String message) throws IOException {

        res.setStatus(status);

        res.getWriter().print(
            "{\"status\":\"failed\",\"message\":\"" +
            escapeJSON(message) + "\"}"
        );
    }
}
