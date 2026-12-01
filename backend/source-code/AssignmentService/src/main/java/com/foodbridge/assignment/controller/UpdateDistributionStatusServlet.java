
package com.foodbridge.assignment.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.assignment.service.AssignmentService;
import com.foodbridge.assignment.util.JwtUtil;

public class UpdateDistributionStatusServlet extends HttpServlet {

    private AssignmentService service = new AssignmentService();

    @Override
    protected void doOptions(HttpServletRequest request,
                             HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        response.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        PrintWriter out = response.getWriter();

        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                out.print("{\"status\":\"failed\",\"message\":\"Please login first\"}");
                return;
            }

            String token = authHeader.substring(7);
            String role = JwtUtil.getRole(token);

            if (!"VOLUNTEER".equals(role)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                out.print("{\"status\":\"failed\",\"message\":\"Only volunteers can confirm distribution\"}");
                return;
            }

            // Read request body
            StringBuilder body = new StringBuilder();
            BufferedReader reader = request.getReader();
            String line;

            while ((line = reader.readLine()) != null) {
                body.append(line);
            }

            String json = body.toString();
            String value = json.replaceAll("[{}\"]", "");
            String[] parts = value.split(",");

            int assignmentId = 0;

            for (String part : parts) {
                String[] pair = part.split(":");

                if (pair.length == 2 &&
                    pair[0].trim().equals("assignmentId")) {

                    assignmentId = Integer.parseInt(pair[1].trim());
                }
            }

            if (assignmentId <= 0) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print("{\"status\":\"failed\",\"message\":\"Invalid assignment ID\"}");
                return;
            }

            // Get volunteer ID from VolunteerService
            java.net.URL url = new java.net.URL(
                "http://localhost:8080/VolunteerService/volunteerProfile"
            );

            java.net.HttpURLConnection con =
                (java.net.HttpURLConnection) url.openConnection();

            con.setRequestMethod("GET");
            con.setRequestProperty("Authorization", "Bearer " + token);

            int statusCode = con.getResponseCode();

            if (statusCode != 200) {
                con.disconnect();
                response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
                out.print("{\"status\":\"failed\",\"message\":\"Could not retrieve volunteer profile\"}");
                return;
            }

            BufferedReader br = new BufferedReader(
                new java.io.InputStreamReader(con.getInputStream())
            );

            StringBuilder profileResponse = new StringBuilder();

            while ((line = br.readLine()) != null) {
                profileResponse.append(line);
            }

            br.close();
            con.disconnect();

            String profileJson = profileResponse.toString();

            java.util.regex.Matcher matcher =
                java.util.regex.Pattern.compile("\"volunteerId\"\\s*:\\s*(\\d+)")
                    .matcher(profileJson);

            if (!matcher.find()) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print("{\"status\":\"failed\",\"message\":\"Volunteer profile not found\"}");
                return;
            }

            int volunteerId = Integer.parseInt(matcher.group(1));

            // Update distribution status
            boolean updated =
                service.updateDistributionStatus(assignmentId, volunteerId);

            if (updated) {
                out.print("{\"status\":\"success\",\"message\":\"Food distribution confirmed successfully\",\"distributionStatus\":\"DISTRIBUTED\"}");
            } else {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print("{\"status\":\"failed\",\"message\":\"Distribution could not be updated. Confirm pickup first and check the assignment status.\"}");
            }

        } catch (Exception e) {
            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"failed\",\"message\":\"Server error while updating distribution status\"}");
        }
    }
}
