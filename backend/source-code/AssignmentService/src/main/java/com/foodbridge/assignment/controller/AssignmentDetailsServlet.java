
package com.foodbridge.assignment.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.assignment.model.Assignment;
import com.foodbridge.assignment.service.AssignmentService;
import com.foodbridge.assignment.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class AssignmentDetailsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private AssignmentService service = new AssignmentService();

    private static final String VOLUNTEER_URL =
            "http://localhost:8080/VolunteerService/volunteerDetails";

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res) throws ServletException, IOException {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest req,
            HttpServletResponse res) throws ServletException, IOException {

        setHeaders(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            String header = req.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                sendError(res, 401, "Token missing");
                return;
            }

            String token = header.substring(7);
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                sendError(res, 403, "NGO access only");
                return;
            }

            Assignment assignment;

            String assignmentValue = req.getParameter("assignmentId");
            String donationValue = req.getParameter("donationId");

            if (assignmentValue != null && !assignmentValue.trim().isEmpty()) {

                int assignmentId = Integer.parseInt(assignmentValue);

                assignment = service.getAssignmentById(assignmentId);

            } else if (donationValue != null && !donationValue.trim().isEmpty()) {

                int donationId = Integer.parseInt(donationValue);

                assignment = service.getAssignmentByDonationId(donationId);

            } else {

                sendError(res, 400, "Assignment ID or Donation ID is required");
                return;
            }

            if (assignment == null) {
                sendError(res, 404, "Assignment not found");
                return;
            }

            // Fetch volunteer details
            String query = VOLUNTEER_URL + "?volunteerId=" +
                    URLEncoder.encode(
                            String.valueOf(assignment.getVolunteerId()),
                            StandardCharsets.UTF_8.name());

            URL url = new URL(query);

            HttpURLConnection connection =
                    (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();

            BufferedReader reader;

            if (responseCode >= 200 && responseCode < 300) {
                reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getInputStream(),
                                StandardCharsets.UTF_8));
            } else {
                reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getErrorStream(),
                                StandardCharsets.UTF_8));
            }

            StringBuilder volunteerResponse = new StringBuilder();

            String line;

            while ((line = reader.readLine()) != null) {
                volunteerResponse.append(line);
            }

            reader.close();
            connection.disconnect();

            if (responseCode < 200 || responseCode >= 300) {
                res.setStatus(responseCode);
                res.getWriter().write(volunteerResponse.toString());
                return;
            }

            String json = "{"
                    + "\"status\":\"success\","
                    + "\"donationId\":" + assignment.getDonationId() + ","
                    + "\"assignmentId\":" + assignment.getAssignmentId() + ","
                    + "\"volunteerId\":" + assignment.getVolunteerId() + ","
                    + "\"pickupStatus\":\"" + escape(assignment.getPickupStatus()) + "\","
                    + "\"distributionStatus\":\"" + escape(assignment.getDistributionStatus()) + "\","
                    + "\"pickupAddress\":\"" + escape(assignment.getPickupAddress()) + "\","
                    + "\"pickupDate\":\"" +
                    (assignment.getPickupDate() == null ? "" : assignment.getPickupDate().toString()) + "\","
                    + "\"pickupTime\":\"" +
                    (assignment.getPickupTime() == null ? "" : assignment.getPickupTime().toString()) + "\","
                    + "\"volunteer\":" + volunteerResponse
                    + "}";

            res.getWriter().write(json);

        } catch (JwtException e) {

            sendError(res, 401, "Invalid or expired token");

        } catch (NumberFormatException e) {

            sendError(res, 400, "Invalid ID");

        } catch (Exception e) {

            e.printStackTrace();
            sendError(res, 500, "Server error");
        }
    }

    private String escape(String value) {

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
            int status, String message) throws IOException {

        res.setStatus(status);

        res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"" + escape(message) + "\"}");
    }

    private void setHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }
}
