
package com.foodbridge.distribution.controller;

import java.io.IOException;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.foodbridge.distribution.model.Distribution;
import com.foodbridge.distribution.service.DistributionService;
import com.foodbridge.distribution.util.JwtUtil;

@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 5 * 1024 * 1024,
    maxRequestSize = 7 * 1024 * 1024
)

public class SubmitDistributionReportServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String ASSIGNMENTS_URL =
        "http://localhost:8080/AssignmentService/volunteerAssignments";

    private static final String DONATION_URL =
        "http://localhost:8080/DonationService/getDonationDetails";

    private static final String VOLUNTEER_PROFILE_URL =
        "http://localhost:8080/VolunteerService/volunteerProfile";

    private final DistributionService service =
        new DistributionService();

    private final ObjectMapper mapper =
        new ObjectMapper();


    // CORS configuration
    private void setCorsHeaders(HttpServletResponse response) {

        response.setHeader(
            "Access-Control-Allow-Origin",
            "http://localhost:5502"
        );

        response.setHeader(
            "Access-Control-Allow-Methods",
            "POST, OPTIONS"
        );

        response.setHeader(
            "Access-Control-Allow-Headers",
            "Content-Type, Authorization"
        );

        response.setHeader(
            "Access-Control-Max-Age",
            "3600"
        );

        response.setHeader(
            "Vary",
            "Origin"
        );
    }


    // Handle browser preflight request
    @Override
    protected void doOptions(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        System.out.println(">>> SubmitDistributionReportServlet doOptions() CALLED <<<");
        setCorsHeaders(response);

        response.setStatus(HttpServletResponse.SC_OK);
    }


    // Submit distribution report
    @Override
    protected void doPost(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        // Set CORS headers before processing anything
        setCorsHeaders(response);

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {

            // 1. Validate login token

            String auth = request.getHeader("Authorization");

            if (auth == null || !auth.startsWith("Bearer ")) {

                sendError(response, 401, "Please login first");
                return;
            }

            String token = auth.substring(7);

            if (!"VOLUNTEER".equals(JwtUtil.getRole(token))) {

                sendError(response, 403, "Volunteer access only");
                return;
            }


            // 2. Read assignment ID

            int assignmentId = Integer.parseInt(
                request.getParameter("assignmentId")
            );

            if (assignmentId <= 0) {

                sendError(response, 400, "Invalid assignment ID");
                return;
            }


            // 3. Validate assignment ownership

            JsonNode assignmentsJson =
                callGet(ASSIGNMENTS_URL, token, null);

            if (!"success".equals(
                    assignmentsJson.path("status").asText())) {

                sendError(
                    response,
                    400,
                    "Unable to retrieve volunteer assignments"
                );

                return;
            }

            JsonNode selectedAssignment = null;

            for (JsonNode item :
                    assignmentsJson.path("assignments")) {

                if (item.path("assignmentId").asInt() == assignmentId) {

                    selectedAssignment = item;
                    break;
                }
            }

            if (selectedAssignment == null) {

                sendError(
                    response,
                    403,
                    "This assignment does not belong to you"
                );

                return;
            }


            // 4. Check distribution status

            String distributionStatus =
                selectedAssignment.path("distributionStatus").asText();

            if (!"DISTRIBUTED".equalsIgnoreCase(distributionStatus)
                    && !"COMPLETED".equalsIgnoreCase(distributionStatus)) {

                sendError(
                    response,
                    400,
                    "Please confirm distribution before submitting the report"
                );

                return;
            }


            // 5. Retrieve donation and NGO IDs

            int donationId =
                selectedAssignment.path("donationId").asInt();

            int ngoId =
                selectedAssignment.path("ngoId").asInt();

            if (donationId <= 0 || ngoId <= 0) {

                sendError(
                    response,
                    400,
                    "Assignment donation or NGO information is missing"
                );

                return;
            }


            // 6. Retrieve actual donation details

            JsonNode donationResponse = callGet(
                DONATION_URL,
                token,
                "donationId=" + donationId
            );

            if (!"success".equals(
                    donationResponse.path("status").asText())) {

                sendError(
                    response,
                    400,
                    "Unable to retrieve donation details"
                );

                return;
            }

            JsonNode donation =
                donationResponse.path("donation");

            String foodName =
                donation.path("foodName").asText();

            double assignedQuantity =
                donation.path("quantity").asDouble();

            String unit =
                donation.path("unit").asText();

            if (foodName.isEmpty() || assignedQuantity <= 0) {

                sendError(
                    response,
                    400,
                    "Invalid donation information"
                );

                return;
            }


            // 7. Read submitted form information

            double collectedQuantity = Double.parseDouble(
                request.getParameter("collectedQuantity")
            );

            double distributedQuantity = Double.parseDouble(
                request.getParameter("distributedQuantity")
            );

            double remainingQuantity =
                collectedQuantity - distributedQuantity;

            String collectionDateValue =
                request.getParameter("collectionDate");

            String distributionDateValue =
                request.getParameter("distributionDate");

            String location =
                request.getParameter("distributionLocation");

            String remarks =
                request.getParameter("distributionRemarks");


            // 8. Validate quantities

            if (collectedQuantity <= 0
                    || distributedQuantity < 0
                    || distributedQuantity > collectedQuantity) {

                sendError(
                    response,
                    400,
                    "Please enter valid collected and distributed quantities"
                );

                return;
            }

            if (collectedQuantity > assignedQuantity) {

                sendError(
                    response,
                    400,
                    "Collected quantity cannot exceed assigned quantity"
                );

                return;
            }


            // 9. Validate required fields

            if (collectionDateValue == null
                    || distributionDateValue == null
                    || location == null
                    || location.trim().isEmpty()) {

                sendError(
                    response,
                    400,
                    "Please complete all required fields"
                );

                return;
            }


            // 10. Convert dates

            Timestamp collectionDate = Timestamp.valueOf(
                LocalDateTime.parse(collectionDateValue)
            );

            Timestamp distributionDate = Timestamp.valueOf(
                LocalDateTime.parse(distributionDateValue)
            );

            if (distributionDate.before(collectionDate)) {

                sendError(
                    response,
                    400,
                    "Distribution date cannot be before collection date"
                );

                return;
            }


            // 11. Read optional proof file

            Part proofPart = request.getPart("proofFile");

            String proofFileName = null;

            if (proofPart != null && proofPart.getSize() > 0) {

                String submittedName =
                    proofPart.getSubmittedFileName();

                if (submittedName != null) {

                    proofFileName = submittedName;
                }
            }


            // 12. Get logged-in volunteer profile

            JsonNode profile = callGet(
                VOLUNTEER_PROFILE_URL,
                token,
                null
            );

            int volunteerId =
                profile.path("volunteerId").asInt();

            if (!"success".equals(profile.path("status").asText())
                    || volunteerId <= 0) {

                sendError(
                    response,
                    400,
                    "Volunteer profile not found"
                );

                return;
            }


            // 13. Prepare distribution report

            Distribution report = new Distribution();

            report.setAssignmentId(assignmentId);
            report.setVolunteerId(volunteerId);
            report.setNgoId(ngoId);

            report.setFoodName(foodName + " (" + unit + ")");

            report.setAssignedQuantity(assignedQuantity);
            report.setCollectedQuantity(collectedQuantity);
            report.setDistributedQuantity(distributedQuantity);
            report.setRemainingQuantity(remainingQuantity);

            report.setCollectionDate(collectionDate);
            report.setDistributionDate(distributionDate);

            report.setDistributionLocation(location.trim());
            report.setRemarks(remarks);
            report.setProofFileName(proofFileName);

            report.setVerificationStatus("PENDING");


            // 14. Save report in database

            int reportId = service.submitReport(report);

            if (reportId > 0) {

                response.setStatus(HttpServletResponse.SC_OK);

                response.getWriter().write(
                    "{\"status\":\"success\","
                    + "\"message\":\"Distribution report submitted successfully. NGO verification is pending.\","
                    + "\"reportId\":" + reportId + "}"
                );

            } else {

                sendError(
                    response,
                    500,
                    "Unable to save distribution report"
                );
            }


        } catch (NumberFormatException e) {

            sendError(
                response,
                400,
                "Invalid quantity or assignment ID"
            );

        } catch (IllegalStateException e) {

            sendError(
                response,
                400,
                "Uploaded file exceeds the allowed size"
            );

        } catch (Exception e) {

            e.printStackTrace();

            sendError(
                response,
                500,
                "Unable to submit distribution report"
            );
        }
    }


    // Call another microservice
    private JsonNode callGet(
            String baseUrl,
            String token,
            String query) throws Exception {

        String fullUrl = baseUrl;

        if (query != null && !query.isEmpty()) {

            fullUrl += "?" + query;
        }

        HttpURLConnection con =
            (HttpURLConnection) new URL(fullUrl).openConnection();

        con.setRequestMethod("GET");

        con.setRequestProperty(
            "Authorization",
            "Bearer " + token
        );

        con.setConnectTimeout(10000);
        con.setReadTimeout(10000);

        int status = con.getResponseCode();

        InputStream stream =
            status >= 200 && status < 300
                ? con.getInputStream()
                : con.getErrorStream();

        if (stream == null) {

            con.disconnect();

            throw new Exception(
                "Service returned an empty response"
            );
        }

        StringBuilder result = new StringBuilder();

        try (
            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    stream,
                    StandardCharsets.UTF_8
                )
            )
        ) {

            String line;

            while ((line = reader.readLine()) != null) {

                result.append(line);
            }
        }

        con.disconnect();

        if (status < 200 || status >= 300) {

            throw new Exception(
                "Internal service request failed: " + status
            );
        }

        return mapper.readTree(result.toString());
    }


    // Send JSON error response
    private void sendError(
            HttpServletResponse response,
            int status,
            String message) throws IOException {

        response.setStatus(status);

        String safeMessage = message
            .replace("\\", "\\\\")
            .replace("\"", "\\\"");

        response.getWriter().write(
            "{\"status\":\"failed\",\"message\":\""
            + safeMessage + "\"}"
        );
    }

}
