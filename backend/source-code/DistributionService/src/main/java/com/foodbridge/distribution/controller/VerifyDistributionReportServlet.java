
package com.foodbridge.distribution.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.foodbridge.distribution.model.Distribution;
import com.foodbridge.distribution.service.DistributionService;
import com.foodbridge.distribution.util.JwtUtil;

public class VerifyDistributionReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ObjectMapper mapper = new ObjectMapper();

    private final DistributionService distributionService =
            new DistributionService();

    private static final String ASSIGNMENT_URL =
            "http://localhost:8080/AssignmentService/assignmentDetails";

    private static final String COMPLETE_DONATION_URL =
            "http://localhost:8080/DonationService/completeDonation";

    @Override
    protected void doOptions(HttpServletRequest request,
            HttpServletResponse response) throws ServletException, IOException {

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

        ObjectNode result = mapper.createObjectNode();

        try {

            // 1. Authenticate NGO

            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {

                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

                result.put("status", "error");
                result.put("message", "Authorization token is missing.");

                response.getWriter().write(result.toString());
                return;
            }

            String token = authHeader.substring(7);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (userId <= 0 || !"NGO".equalsIgnoreCase(role)) {

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);

                result.put("status", "error");
                result.put("message",
                        "Only NGOs can verify distribution reports.");

                response.getWriter().write(result.toString());
                return;
            }

            // 2. Read request JSON

            StringBuilder body = new StringBuilder();

            try (BufferedReader reader = request.getReader()) {

                String line;

                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
            }

            JsonNode data = mapper.readTree(body.toString());

            int reportId = data.path("reportId").asInt(0);

            String status = data.path("status")
                    .asText("").trim().toUpperCase();

            String ngoRemarks = data.path("ngoRemarks")
                    .asText("").trim();

            if (reportId <= 0) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                result.put("status", "error");
                result.put("message", "Invalid report ID.");

                response.getWriter().write(result.toString());
                return;
            }

            if (!"VERIFIED".equals(status)
                    && !"REJECTED".equals(status)) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                result.put("status", "error");
                result.put("message",
                        "Status must be VERIFIED or REJECTED.");

                response.getWriter().write(result.toString());
                return;
            }

            if ("REJECTED".equals(status) && ngoRemarks.isEmpty()) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                result.put("status", "error");
                result.put("message",
                        "Please provide a reason for rejecting the report.");

                response.getWriter().write(result.toString());
                return;
            }

            // 3. Get NGO ID from NGOService

            URL profileUrl = new URL(
                    "http://localhost:8080/NGOService/ngoProfile");

            HttpURLConnection profileConnection =
                    (HttpURLConnection) profileUrl.openConnection();

            profileConnection.setRequestMethod("GET");
            profileConnection.setRequestProperty(
                    "Authorization", "Bearer " + token);

            profileConnection.setConnectTimeout(10000);
            profileConnection.setReadTimeout(10000);

            int profileStatus = profileConnection.getResponseCode();

            InputStream profileStream =
                    profileStatus >= 200 && profileStatus < 300
                    ? profileConnection.getInputStream()
                    : profileConnection.getErrorStream();

            if (profileStream == null) {
                throw new IOException("Could not retrieve NGO profile.");
            }

            JsonNode profile;

            try (InputStream stream = profileStream) {
                profile = mapper.readTree(stream);
            }

            profileConnection.disconnect();

            if (profileStatus < 200 || profileStatus >= 300
                    || !"success".equalsIgnoreCase(
                            profile.path("status").asText())) {

                throw new IOException(
                        "Unable to identify the logged-in NGO.");
            }

            int ngoId = profile.path("ngo")
                    .path("ngoId").asInt(0);

            if (ngoId <= 0) {
                ngoId = profile.path("ngoId").asInt(0);
            }

            if (ngoId <= 0) {
                throw new IOException(
                        "NGO ID was not found in the NGO profile.");
            }

            // 4. Retrieve report before updating it

            Distribution report =
                    distributionService.getReportById(reportId, ngoId);

            if (report == null) {

                response.setStatus(HttpServletResponse.SC_NOT_FOUND);

                result.put("status", "error");
                result.put("message",
                        "Report not found or it does not belong to your NGO.");

                response.getWriter().write(result.toString());
                return;
            }

            // 5. Update verification status

            boolean updated =
                    distributionService.updateVerificationStatus(
                            reportId, ngoId, status, ngoRemarks);

            if (!updated) {

                response.setStatus(HttpServletResponse.SC_CONFLICT);

                result.put("status", "error");
                result.put("message",
                        "Report may already have been reviewed.");

                response.getWriter().write(result.toString());
                return;
            }

            result.put("status", "success");
            result.put("reportId", reportId);
            result.put("verificationStatus", status);

            // 6. Complete donation only for VERIFIED reports

            if ("VERIFIED".equals(status)) {

                int assignmentId = report.getAssignmentId();

                String assignmentQuery =
                        ASSIGNMENT_URL + "?assignmentId=" + assignmentId;

                URL assignmentUrl = new URL(assignmentQuery);

                HttpURLConnection assignmentConnection =
                        (HttpURLConnection) assignmentUrl.openConnection();

                assignmentConnection.setRequestMethod("GET");

                assignmentConnection.setRequestProperty(
                        "Authorization", "Bearer " + token);

                assignmentConnection.setConnectTimeout(10000);
                assignmentConnection.setReadTimeout(10000);

                int assignmentResponseCode =
                        assignmentConnection.getResponseCode();

                InputStream assignmentStream =
                        assignmentResponseCode >= 200
                        && assignmentResponseCode < 300
                        ? assignmentConnection.getInputStream()
                        : assignmentConnection.getErrorStream();

                if (assignmentStream == null) {
                    throw new IOException(
                            "Could not retrieve assignment details.");
                }

                JsonNode assignmentData;

                try (InputStream stream = assignmentStream) {
                    assignmentData = mapper.readTree(stream);
                }

                assignmentConnection.disconnect();

                if (assignmentResponseCode < 200
                        || assignmentResponseCode >= 300
                        || !"success".equalsIgnoreCase(
                                assignmentData.path("status").asText())) {

                    result.put("message",
                            "Report verified, but assignment details could not be retrieved.");

                    result.put("donationCompleted", false);

                    response.setStatus(HttpServletResponse.SC_OK);
                    response.getWriter().write(result.toString());
                    return;
                }

                int donationId =
                        assignmentData.path("donationId").asInt(0);

                String distributionStatus =
                        assignmentData.path("distributionStatus")
                                .asText("");

                if (donationId > 0
                        && "DISTRIBUTED".equalsIgnoreCase(
                                distributionStatus)) {

                    // Call DonationService

                    URL completeUrl =
                            new URL(COMPLETE_DONATION_URL);

                    HttpURLConnection completeConnection =
                            (HttpURLConnection) completeUrl.openConnection();

                    completeConnection.setRequestMethod("POST");
                    completeConnection.setDoOutput(true);

                    completeConnection.setRequestProperty(
                            "Content-Type", "application/json");

                    completeConnection.setRequestProperty(
                            "Authorization", "Bearer " + token);

                    completeConnection.setConnectTimeout(10000);
                    completeConnection.setReadTimeout(10000);

                    ObjectNode completeRequest =
                            mapper.createObjectNode();

                    completeRequest.put("donationId", donationId);

                    try (OutputStream output =
                            completeConnection.getOutputStream()) {

                        output.write(
                                mapper.writeValueAsBytes(completeRequest));
                    }

                    int completeStatus =
                            completeConnection.getResponseCode();

                    InputStream completeStream =
                            completeStatus >= 200 && completeStatus < 300
                            ? completeConnection.getInputStream()
                            : completeConnection.getErrorStream();

                    JsonNode completionResult = completeStream == null
                            ? mapper.createObjectNode()
                            : mapper.readTree(completeStream);

                    completeConnection.disconnect();

                    boolean completed =
                            completeStatus >= 200
                            && completeStatus < 300
                            && "success".equalsIgnoreCase(
                                    completionResult.path("status").asText());

                    result.put("donationCompleted", completed);

                    if (completed) {

                        result.put("message",
                                "Distribution report verified and donation completed successfully.");

                        result.put("donationId", donationId);

                    } else {

                        result.put("message",
                                "Report verified, but donation completion failed: "
                                + completionResult.path("message").asText(
                                        "Unknown error"));
                    }

                } else {

                    result.put("donationCompleted", false);

                    result.put("message",
                            "Report verified successfully. Donation is not completed because the assignment has not been distributed.");
                }

            } else {

                // Rejected reports never complete donations

                result.put("donationCompleted", false);

                result.put("message",
                        "Distribution report rejected successfully.");
            }

            response.setStatus(HttpServletResponse.SC_OK);

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            result.put("status", "error");

            result.put("message",
                    "Unable to update distribution verification: "
                    + e.getMessage());
        }

        response.getWriter().write(result.toString());
    }

    private void setHeaders(HttpServletResponse response) {

        response.setHeader(
                "Access-Control-Allow-Origin", "http://localhost:5502");

        response.setHeader(
                "Access-Control-Allow-Methods", "POST, OPTIONS");

        response.setHeader(
                "Access-Control-Allow-Headers",
                "Content-Type, Authorization");
    }
}
