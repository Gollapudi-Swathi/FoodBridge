
package com.foodbridge.admin.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodbridge.admin.util.AdminJwtUtil;
import com.foodbridge.admin.util.ServiceClient;

public class AdminDashboardServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final ObjectMapper mapper = new ObjectMapper();

    private static final String USER_STATS_URL =
            "http://localhost:8080/UserService/userStats";

    private static final String DONATION_STATS_URL =
            "http://localhost:8080/DonationService/donationStats";

    private static final String ASSIGNMENT_STATS_URL =
            "http://localhost:8080/AssignmentService/assignmentStats";

    private static final String DISTRIBUTION_STATS_URL =
            "http://localhost:8080/DistributionService/distributionStats";

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> result = new HashMap<>();

        try {

            // 1. Validate admin token
            String authHeader =
                    request.getHeader("Authorization");

            if (authHeader == null ||
                    !authHeader.startsWith("Bearer ")) {

                response.setStatus(
                        HttpServletResponse.SC_UNAUTHORIZED);

                result.put("status", "error");
                result.put("message",
                        "Admin token is required.");

                mapper.writeValue(response.getWriter(), result);
                return;
            }

            String token = authHeader.substring(7);

            String role = AdminJwtUtil.getRole(token);

            if (!"ADMIN".equals(role)) {

                response.setStatus(
                        HttpServletResponse.SC_FORBIDDEN);

                result.put("status", "error");
                result.put("message",
                        "Admin access required.");

                mapper.writeValue(response.getWriter(), result);
                return;
            }

            // 2. Call all four microservices
            Map<String, Object> userResponse =
                    ServiceClient.getServiceData(
                            USER_STATS_URL, token);

            Map<String, Object> donationResponse =
                    ServiceClient.getServiceData(
                            DONATION_STATS_URL, token);

            Map<String, Object> assignmentResponse =
                    ServiceClient.getServiceData(
                            ASSIGNMENT_STATS_URL, token);

            Map<String, Object> distributionResponse =
                    ServiceClient.getServiceData(
                            DISTRIBUTION_STATS_URL, token);

            // 3. Extract statistics
            Map<String, Object> userStats =
                    (Map<String, Object>) userResponse.get("stats");

            Map<String, Object> donationStats =
                    (Map<String, Object>) donationResponse.get("stats");

            Map<String, Object> assignmentStats =
                    (Map<String, Object>) assignmentResponse.get("stats");

            Map<String, Object> distributionStats =
                    (Map<String, Object>) distributionResponse.get("stats");

            if (!"success".equals(userResponse.get("status")) ||
                !"success".equals(donationResponse.get("status")) ||
                !"success".equals(assignmentResponse.get("status")) ||
                !"success".equals(distributionResponse.get("status")) ||
                userStats == null ||
                donationStats == null ||
                assignmentStats == null ||
                distributionStats == null) {

                throw new Exception(
                        "One or more services returned invalid statistics.");
            }

            // 4. Combine dashboard statistics
            Map<String, Object> stats = new HashMap<>();

            stats.put("totalUsers",
                    userStats.get("totalUsers"));

            stats.put("totalDonors",
                    userStats.get("totalDonors"));

            stats.put("totalNGOs",
                    userStats.get("totalNGOs"));

            stats.put("totalVolunteers",
                    userStats.get("totalVolunteers"));

            stats.put("totalDonations",
                    donationStats.get("totalDonations"));

            stats.put("pendingDonations",
                    donationStats.get("pendingDonations"));

            stats.put("inProgressDonations",
                    donationStats.get("inProgressDonations"));

            stats.put("completedDonations",
                    donationStats.get("completedDonations"));

            stats.put("totalAssignments",
                    assignmentStats.get("totalAssignments"));

            stats.put("totalDistributions",
                    distributionStats.get("totalDistributions"));

            stats.put("pendingDistributions",
                    distributionStats.get("pendingDistributions"));

            stats.put("verifiedDistributions",
                    distributionStats.get("verifiedDistributions"));

            stats.put("rejectedDistributions",
                    distributionStats.get("rejectedDistributions"));

            // 5. Prepare final response
            result.put("status", "success");
            result.put("message",
                    "Admin dashboard statistics loaded successfully.");
            result.put("stats", stats);

            // Activity logs will be connected separately.
            result.put("activities", new Object[0]);

            mapper.writeValue(response.getWriter(), result);

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            result.clear();
            result.put("status", "error");
            result.put("message",
                    "Unable to load admin dashboard statistics.");

            mapper.writeValue(response.getWriter(), result);
        }
    }
}
