
package com.foodbridge.assignment.controller;

import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.sql.Time;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.assignment.model.Assignment;
import com.foodbridge.assignment.service.AssignmentService;
import com.foodbridge.assignment.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class AssignVolunteerServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private AssignmentService service = new AssignmentService();

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            // 1. Verify JWT token
            String authHeader = req.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Token missing\"}"
                );
                return;
            }

            String token = authHeader.substring(7);

            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Only NGOs can assign volunteers\"}"
                );
                return;
            }

            // 2. Read form details
            String donationIdValue = req.getParameter("donationId");
            String volunteerIdValue = req.getParameter("volunteerId");
            String ngoIdValue = req.getParameter("ngoId");

            String pickupAddress = req.getParameter("pickupAddress");
            String pickupDate = req.getParameter("pickupDate");
            String pickupTime = req.getParameter("pickupTime");
            String instructions = req.getParameter("instructions");

            // 3. Validate IDs
            if (donationIdValue == null || volunteerIdValue == null ||
                ngoIdValue == null ||
                donationIdValue.trim().isEmpty() ||
                volunteerIdValue.trim().isEmpty() ||
                ngoIdValue.trim().isEmpty()) {

                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Donation ID, NGO ID or Volunteer ID is missing\"}"
                );
                return;
            }

            int donationId = Integer.parseInt(donationIdValue.trim());
            int volunteerId = Integer.parseInt(volunteerIdValue.trim());
            int ngoId = Integer.parseInt(ngoIdValue.trim());

            // 4. Validate required fields
            if (donationId <= 0 || volunteerId <= 0 || ngoId <= 0 ||
                pickupAddress == null || pickupAddress.trim().isEmpty() ||
                pickupDate == null || pickupDate.trim().isEmpty() ||
                pickupTime == null || pickupTime.trim().isEmpty()) {

                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Please complete all required assignment fields\"}"
                );
                return;
            }

            // 5. Convert date and time
            Date sqlPickupDate = Date.valueOf(pickupDate.trim());

            String formattedTime = pickupTime.trim();

            // HTML time input normally sends HH:mm.
            // Java Time.valueOf requires HH:mm:ss.
            if (formattedTime.matches("\\d{2}:\\d{2}")) {
                formattedTime = formattedTime + ":00";
            }

            Time sqlPickupTime = Time.valueOf(formattedTime);

            // 6. Create Assignment object
            Assignment assignment = new Assignment();

            assignment.setDonationId(donationId);
            assignment.setNgoId(ngoId);
            assignment.setVolunteerId(volunteerId);
            assignment.setPickupAddress(pickupAddress.trim());
            assignment.setPickupDate(sqlPickupDate);
            assignment.setPickupTime(sqlPickupTime);

            assignment.setInstructions(
                instructions == null ? "" : instructions.trim()
            );

            // 7. Save assignment in assignment_db
            boolean result = service.assignVolunteer(assignment);

            if (!result) {
                res.setStatus(HttpServletResponse.SC_CONFLICT);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Donation is already assigned or assignment failed\"}"
                );
                return;
            }

            // 8. Update volunteer availability
            boolean volunteerUpdated =
                updateVolunteerAvailability(volunteerId, token);

            if (!volunteerUpdated) {
                res.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
                res.getWriter().write(
                    "{\"status\":\"partial\",\"message\":\"Assignment saved, but volunteer availability update failed. Do not submit again.\"}"
                );
                return;
            }

            // 9. Update donation status
            boolean donationUpdated =
                updateDonationStatus(donationId, token);

            if (donationUpdated) {

                res.setStatus(HttpServletResponse.SC_OK);

                res.getWriter().write(
                    "{\"status\":\"success\",\"message\":\"Volunteer assigned successfully. Volunteer availability and donation status updated.\"}"
                );

            } else {

                res.setStatus(HttpServletResponse.SC_BAD_GATEWAY);

                res.getWriter().write(
                    "{\"status\":\"partial\",\"message\":\"Assignment saved and volunteer marked unavailable, but donation status update failed. Do not submit again.\"}"
                );
            }

        } catch (JwtException e) {

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid or expired token\"}"
            );

        } catch (IllegalArgumentException e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);

            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid date, time, or ID format\"}"
            );

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Server error\"}"
            );
        }
    }

    // Update volunteer availability through VolunteerService
    private boolean updateVolunteerAvailability(
            int volunteerId, String token) {

        HttpURLConnection con = null;

        try {

            URL url = new URL(
                "http://localhost:8080/VolunteerService/updateAvailability"
            );

            con = (HttpURLConnection) url.openConnection();

            con.setRequestMethod("POST");
            con.setDoOutput(true);

            con.setRequestProperty(
                "Authorization", "Bearer " + token
            );

            con.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded"
            );

            String data = "volunteerId=" +
                URLEncoder.encode(
                    String.valueOf(volunteerId),
                    StandardCharsets.UTF_8.name()
                );

            try (OutputStream os = con.getOutputStream()) {
                os.write(data.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int responseCode = con.getResponseCode();

            return responseCode >= 200 && responseCode < 300;

        } catch (Exception e) {

            e.printStackTrace();
            return false;

        } finally {

            if (con != null) {
                con.disconnect();
            }
        }
    }

    // Update donation status through DonationService
    private boolean updateDonationStatus(int donationId, String token) {

        HttpURLConnection con = null;

        try {

            URL url = new URL(
                "http://localhost:8080/DonationService/updateDonationStatus"
            );

            con = (HttpURLConnection) url.openConnection();

            con.setRequestMethod("POST");
            con.setDoOutput(true);

            con.setRequestProperty(
                "Authorization", "Bearer " + token
            );

            con.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded"
            );

            String data =
                "donationId=" + URLEncoder.encode(
                    String.valueOf(donationId), "UTF-8"
                ) + "&decision=ASSIGNED";

            try (OutputStream os = con.getOutputStream()) {
                os.write(data.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            int responseCode = con.getResponseCode();

            return responseCode >= 200 && responseCode < 300;

        } catch (Exception e) {

            e.printStackTrace();
            return false;

        } finally {

            if (con != null) {
                con.disconnect();
            }
        }
    }
}
