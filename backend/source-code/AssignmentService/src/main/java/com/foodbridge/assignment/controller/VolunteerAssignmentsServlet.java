
package com.foodbridge.assignment.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.assignment.model.Assignment;
import com.foodbridge.assignment.service.AssignmentService;
import com.foodbridge.assignment.util.JwtUtil;

public class VolunteerAssignmentsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VOLUNTEER_PROFILE_URL =
        "http://localhost:8080/VolunteerService/volunteerProfile";

    private AssignmentService service = new AssignmentService();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
                         throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String token = request.getHeader("Authorization");

        if (token == null || !token.startsWith("Bearer ")) {
            sendError(response, 401, "Token missing");
            return;
        }

        token = token.substring(7);

        try {

            if (!"VOLUNTEER".equals(JwtUtil.getRole(token))) {
                sendError(response, 403, "Volunteer access only");
                return;
            }

            // Get volunteer ID from VolunteerService
            URL url = new URL(VOLUNTEER_PROFILE_URL);

            HttpURLConnection con =
                (HttpURLConnection) url.openConnection();

            con.setRequestMethod("GET");
            con.setRequestProperty("Authorization", "Bearer " + token);
            con.setConnectTimeout(10000);
            con.setReadTimeout(10000);

            int status = con.getResponseCode();

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    status >= 200 && status < 300
                        ? con.getInputStream()
                        : con.getErrorStream()
                )
            );

            StringBuilder profileResponse = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                profileResponse.append(line);
            }

            reader.close();
            con.disconnect();

            if (status < 200 || status >= 300) {
                sendError(response, 502,
                    "Unable to retrieve volunteer profile");
                return;
            }

            // Read volunteer ID from profile JSON
            String profileJson = profileResponse.toString();

            if (!profileJson.contains("\"status\":\"success\"")) {
                sendError(response, 404, "Volunteer profile not found");
                return;
            }

            int volunteerId = getJsonInt(profileJson, "volunteerId");

            if (volunteerId <= 0) {
                sendError(response, 404, "Volunteer ID not found");
                return;
            }

            // Retrieve only this volunteer's assignments
            List<Assignment> assignments =
                service.getAssignmentsByVolunteerId(volunteerId);

            StringBuilder json = new StringBuilder();

            json.append("{\"status\":\"success\",\"assignments\":[");

            for (int i = 0; i < assignments.size(); i++) {

                Assignment a = assignments.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{");

                json.append("\"assignmentId\":")
                    .append(a.getAssignmentId()).append(",");

                json.append("\"donationId\":")
                    .append(a.getDonationId()).append(",");

                // Added NGO ID
                json.append("\"ngoId\":")
                    .append(a.getNgoId()).append(",");

                json.append("\"pickupStatus\":\"")
                    .append(escape(a.getPickupStatus())).append("\",");

                json.append("\"distributionStatus\":\"")
                    .append(escape(a.getDistributionStatus())).append("\",");

                json.append("\"pickupAddress\":\"")
                    .append(escape(a.getPickupAddress())).append("\",");

                json.append("\"pickupDate\":\"")
                    .append(a.getPickupDate()).append("\",");

                json.append("\"pickupTime\":\"")
                    .append(a.getPickupTime()).append("\",");

                json.append("\"instructions\":\"")
                    .append(escape(a.getInstructions())).append("\"");

                json.append("}");
            }

            json.append("]}");

            response.getWriter().write(json.toString());

        } catch (Exception e) {

            e.printStackTrace();

            sendError(response, 500,
                "Unable to load volunteer assignments");
        }
    }

    private int getJsonInt(String json, String key) {

        String search = "\"" + key + "\":";

        int start = json.indexOf(search);

        if (start == -1) {
            return 0;
        }

        start += search.length();

        int end = start;

        while (end < json.length() &&
               Character.isDigit(json.charAt(end))) {
            end++;
        }

        if (end == start) {
            return 0;
        }

        return Integer.parseInt(json.substring(start, end));
    }

    private String escape(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r");
    }

    private void sendError(HttpServletResponse response,
                           int status,
                           String message) throws IOException {

        response.setStatus(status);

        response.getWriter().write(
            "{\"status\":\"error\",\"message\":\"" +
            escape(message) + "\"}"
        );
    }
}
