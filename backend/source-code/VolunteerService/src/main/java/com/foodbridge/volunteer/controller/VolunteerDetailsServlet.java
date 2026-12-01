
package com.foodbridge.volunteer.controller;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.volunteer.model.Volunteer;
import com.foodbridge.volunteer.service.VolunteerService;
import com.foodbridge.volunteer.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class VolunteerDetailsServlet extends HttpServlet {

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

            String header = req.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                sendError(res, HttpServletResponse.SC_UNAUTHORIZED,
                        "Token missing");
                return;
            }

            String token = header.substring(7);

            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                sendError(res, HttpServletResponse.SC_FORBIDDEN,
                        "NGO access only");
                return;
            }

            String idValue = req.getParameter("volunteerId");

            if (idValue == null || idValue.trim().isEmpty()) {
                sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                        "Volunteer ID is required");
                return;
            }

            int volunteerId = Integer.parseInt(idValue);

            Volunteer volunteer = service.getVolunteerById(volunteerId);

            if (volunteer == null) {
                sendError(res, HttpServletResponse.SC_NOT_FOUND,
                        "Volunteer not found");
                return;
            }

            String json = "{"
                    + "\"status\":\"success\","
                    + "\"volunteerId\":" + volunteer.getVolunteerId() + ","
                    + "\"fullName\":\"" + escape(volunteer.getFullName()) + "\","
                    + "\"phone\":\"" + escape(volunteer.getPhone()) + "\","
                    + "\"city\":\"" + escape(volunteer.getCity()) + "\","
                    + "\"serviceArea\":\"" + escape(volunteer.getServiceArea()) + "\","
                    + "\"availabilityStatus\":\""
                    + escape(volunteer.getAvailabilityStatus()) + "\""
                    + "}";

            res.getWriter().write(json);

        } catch (JwtException e) {

            sendError(res, HttpServletResponse.SC_UNAUTHORIZED,
                    "Invalid or expired token");

        } catch (NumberFormatException e) {

            sendError(res, HttpServletResponse.SC_BAD_REQUEST,
                    "Invalid volunteer ID");

        } catch (Exception e) {

            e.printStackTrace();

            sendError(res, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Server error");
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
                "{\"status\":\"error\",\"message\":\""
                + escape(message) + "\"}");
    }
}
