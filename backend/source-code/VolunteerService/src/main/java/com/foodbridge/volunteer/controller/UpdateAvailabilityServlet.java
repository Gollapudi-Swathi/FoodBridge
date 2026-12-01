
package com.foodbridge.volunteer.controller;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.volunteer.service.VolunteerService;
import com.foodbridge.volunteer.util.JwtUtil;

public class UpdateAvailabilityServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private VolunteerService service = new VolunteerService();

    @Override
    protected void doOptions(HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        response.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response) throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String token = request.getHeader("Authorization");

        if (token == null || !token.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Missing token\"}");
            return;
        }

        try {
            token = token.substring(7);

            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"NGO access only\"}");
                return;
            }

            int volunteerId = Integer.parseInt(
                request.getParameter("volunteerId"));

            // NGO assignment can only mark a volunteer unavailable.
            boolean updated = service.updateAvailability(
                volunteerId, "UNAVAILABLE");

            if (updated) {
                response.getWriter().write(
                    "{\"status\":\"success\",\"message\":\"Volunteer availability updated\"}");
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Volunteer not found\"}");
            }

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Unable to update availability\"}");
        }
    }
}
