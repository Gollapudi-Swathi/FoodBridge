
package com.foodbridge.volunteer.controller;

import java.io.IOException;
import java.sql.Date;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.volunteer.model.Volunteer;
import com.foodbridge.volunteer.service.VolunteerService;
import com.foodbridge.volunteer.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class VolunteerProfileServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private VolunteerService service = new VolunteerService();

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            String token = getToken(req);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (!"VOLUNTEER".equals(role)) {
                sendError(res, HttpServletResponse.SC_FORBIDDEN,
                        "Volunteer access only");
                return;
            }

            Volunteer volunteer =
                    service.getVolunteerByUserId(userId);

            // First-time volunteer profile
            if (volunteer == null) {
                res.getWriter().write(
                        "{\"status\":\"success\","
                        + "\"profileExists\":false}");
                return;
            }

            String json = "{"
                    + "\"status\":\"success\","
                    + "\"profileExists\":true,"
                    + "\"volunteerId\":" + volunteer.getVolunteerId() + ","
                    + "\"fullName\":\"" + escape(volunteer.getFullName()) + "\","
                    + "\"phone\":\"" + escape(volunteer.getPhone()) + "\","
                    + "\"email\":\"" + escape(volunteer.getEmail()) + "\","
                    + "\"address\":\"" + escape(volunteer.getAddress()) + "\","
                    + "\"city\":\"" + escape(volunteer.getCity()) + "\","
                    + "\"state\":\"" + escape(volunteer.getState()) + "\","
                    + "\"pincode\":\"" + escape(volunteer.getPincode()) + "\","
                    + "\"serviceArea\":\"" + escape(volunteer.getServiceArea()) + "\","
                    + "\"dateOfBirth\":\""
                    + (volunteer.getDateOfBirth() == null
                            ? "" : volunteer.getDateOfBirth().toString()) + "\","
                    + "\"skills\":\"" + escape(volunteer.getSkills()) + "\","
                    + "\"preferredDays\":\""
                    + escape(volunteer.getPreferredDays()) + "\","
                    + "\"experience\":\"" + escape(volunteer.getExperience()) + "\","
                    + "\"availabilityStatus\":\""
                    + escape(volunteer.getAvailabilityStatus()) + "\""
                    + "}";

            res.getWriter().write(json);

        } catch (JwtException e) {

            sendError(res, HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid or expired token");

        } catch (Exception e) {

            e.printStackTrace();

            sendError(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Server error");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            String token = getToken(req);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (!"VOLUNTEER".equals(role)) {
                sendError(res, HttpServletResponse.SC_FORBIDDEN,
                        "Volunteer access only");
                return;
            }

            Volunteer volunteer = new Volunteer();

            volunteer.setUserId(userId);

            volunteer.setFullName(value(req, "fullName"));
            volunteer.setPhone(value(req, "phone"));
            volunteer.setEmail(value(req, "email"));

            volunteer.setAddress(value(req, "address"));
            volunteer.setCity(value(req, "city"));
            volunteer.setState(value(req, "state"));
            volunteer.setPincode(value(req, "pincode"));

            volunteer.setServiceArea(value(req, "serviceArea"));

            String dob = value(req, "dateOfBirth");

            if (!dob.isEmpty()) {
                volunteer.setDateOfBirth(Date.valueOf(dob));
            }

            volunteer.setSkills(value(req, "skills"));
            volunteer.setPreferredDays(value(req, "preferredDays"));
            volunteer.setExperience(value(req, "experience"));

            String availability = value(req, "availabilityStatus");

            if (availability.isEmpty()) {
                availability = "AVAILABLE";
            }

            if (!availability.equals("AVAILABLE")
                    && !availability.equals("UNAVAILABLE")) {

                sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                        "Invalid availability status");
                return;
            }

            volunteer.setAvailabilityStatus(availability);

            // Required field validation
            if (isEmpty(volunteer.getFullName())
                    || isEmpty(volunteer.getPhone())
                    || isEmpty(volunteer.getEmail())
                    || isEmpty(volunteer.getCity())
                    || isEmpty(volunteer.getState())
                    || isEmpty(volunteer.getPincode())
                    || isEmpty(volunteer.getServiceArea())
                    || isEmpty(volunteer.getSkills())
                    || isEmpty(volunteer.getPreferredDays())) {

                sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                        "Please fill all required fields");
                return;
            }

            if (!volunteer.getPhone().matches("[6-9][0-9]{9}")) {
                sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                        "Enter a valid 10-digit phone number");
                return;
            }

            if (!volunteer.getEmail().matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

                sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                        "Enter a valid email address");
                return;
            }

            if (!volunteer.getPincode().matches("[0-9]{6}")) {
                sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                        "Enter a valid 6-digit pincode");
                return;
            }

            boolean result = service.saveVolunteer(volunteer);

            if (result) {

                res.getWriter().write(
                        "{\"status\":\"success\","
                        + "\"message\":\"Volunteer profile saved successfully\"}");

            } else {

                sendError(res, HttpServletResponse.SC_CONFLICT,
                        "Profile could not be saved. Check whether this email is already registered.");
            }

        } catch (JwtException e) {

            sendError(res, HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid or expired token");

        } catch (IllegalArgumentException e) {

            sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid date. Please check your date of birth.");

        } catch (Exception e) {

            e.printStackTrace();

            sendError(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Server error");
        }
    }

    private String getToken(HttpServletRequest req) {

        String header = req.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            throw new JwtException("Token missing");
        }

        return header.substring(7);
    }

    private String value(HttpServletRequest req, String name) {

        String value = req.getParameter(name);

        return value == null ? "" : value.trim();
    }

    private boolean isEmpty(String value) {

        return value == null || value.trim().isEmpty();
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
                "{\"status\":\"error\","
                + "\"message\":\"" + escape(message) + "\"}");
    }
}
