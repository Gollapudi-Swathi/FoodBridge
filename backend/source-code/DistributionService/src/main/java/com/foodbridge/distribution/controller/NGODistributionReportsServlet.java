
package com.foodbridge.distribution.controller;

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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.foodbridge.distribution.model.Distribution;
import com.foodbridge.distribution.service.DistributionService;
import com.foodbridge.distribution.util.JwtUtil;

public class NGODistributionReportsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ObjectMapper mapper = new ObjectMapper();

    private final DistributionService service =
            new DistributionService();

    private static final String NGO_PROFILE_URL =
            "http://localhost:8080/NGOService/ngoProfile";


    @Override
    protected void doGet(
            HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        try {

            // 1. Validate token
            String authHeader =
                    request.getHeader("Authorization");

            if (authHeader == null ||
                    !authHeader.startsWith("Bearer ")) {

                response.setStatus(
                        HttpServletResponse.SC_UNAUTHORIZED);

                sendError(response, "Please login first.");
                return;
            }

            String token =
                    authHeader.substring(7);

            // 2. Validate NGO role
            String role = JwtUtil.getRole(token);

            if (!"NGO".equalsIgnoreCase(role)) {

                response.setStatus(
                        HttpServletResponse.SC_FORBIDDEN);

                sendError(response,
                        "Only NGOs can view distribution reports.");

                return;
            }

            // 3. Get logged-in NGO profile
            URL url = new URL(NGO_PROFILE_URL);

            HttpURLConnection connection =
                    (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");

            connection.setRequestProperty(
                    "Authorization", "Bearer " + token);

            int status = connection.getResponseCode();

            BufferedReader reader;

            if (status >= 200 && status < 300) {
                reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getInputStream()));
            } else {
                reader = new BufferedReader(
                        new InputStreamReader(
                                connection.getErrorStream()));
            }

            StringBuilder profileResponse =
                    new StringBuilder();

            String line;

            while ((line = reader.readLine()) != null) {
                profileResponse.append(line);
            }

            reader.close();
            connection.disconnect();

            if (status < 200 || status >= 300) {

                response.setStatus(
                        HttpServletResponse.SC_BAD_GATEWAY);

                sendError(response,
                        "Unable to retrieve NGO profile.");

                return;
            }

            JsonNode profile =
                    mapper.readTree(profileResponse.toString());

            if (!"success".equalsIgnoreCase(
                    profile.path("status").asText())) {

                response.setStatus(
                        HttpServletResponse.SC_BAD_GATEWAY);

                sendError(response,
                        "NGO profile could not be loaded.");

                return;
            }

            int ngoId = profile.path("ngoId").asInt();

            if (ngoId <= 0) {

                response.setStatus(
                        HttpServletResponse.SC_BAD_GATEWAY);

                sendError(response,
                        "Invalid NGO profile.");

                return;
            }

            // 4. Fetch reports belonging to this NGO
            List<Distribution> reports =
                    service.getReportsByNGO(ngoId);

            // 5. Prepare JSON response
            ObjectNode result = mapper.createObjectNode();

            result.put("status", "success");
            result.put("message",
                    "Distribution reports loaded successfully.");

            ArrayNode reportsArray =
                    mapper.createArrayNode();

            for (Distribution report : reports) {

                ObjectNode item =
                        mapper.createObjectNode();

                item.put("reportId", report.getReportId());
                item.put("assignmentId", report.getAssignmentId());
                item.put("volunteerId", report.getVolunteerId());
                item.put("ngoId", report.getNgoId());

                item.put("foodName", report.getFoodName());

                item.put("assignedQuantity",
                        report.getAssignedQuantity());

                item.put("collectedQuantity",
                        report.getCollectedQuantity());

                item.put("distributedQuantity",
                        report.getDistributedQuantity());

                item.put("remainingQuantity",
                        report.getRemainingQuantity());

                item.put("collectionDate",
                        report.getCollectionDate() == null
                                ? null
                                : report.getCollectionDate().toString());

                item.put("distributionDate",
                        report.getDistributionDate() == null
                                ? null
                                : report.getDistributionDate().toString());
                item.put("distributionLocation",
                        report.getDistributionLocation());

                item.put("remarks", report.getRemarks());

                item.put("proofFileName",
                        report.getProofFileName());

                item.put("verificationStatus",
                        report.getVerificationStatus());

                item.put("ngoRemarks",
                        report.getNgoRemarks());

                item.put("submittedAt",
                        report.getSubmittedAt() == null
                                ? null
                                : report.getSubmittedAt().toString());

                reportsArray.add(item);
            }

            result.set("reports", reportsArray);

            response.setStatus(
                    HttpServletResponse.SC_OK);

            mapper.writeValue(
                    response.getWriter(), result);

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            sendError(response,
                    "Unable to load distribution reports.");
        }
    }


    private void sendError(
            HttpServletResponse response,
            String message) throws IOException {

        ObjectNode error = mapper.createObjectNode();

        error.put("status", "failed");
        error.put("message", message);

        mapper.writeValue(
                response.getWriter(), error);
    }
}
