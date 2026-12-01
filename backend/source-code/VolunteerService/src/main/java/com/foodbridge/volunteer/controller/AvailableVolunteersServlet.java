package com.foodbridge.volunteer.controller;

import java.io.IOException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.volunteer.model.Volunteer;
import com.foodbridge.volunteer.service.VolunteerService;
import com.foodbridge.volunteer.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class AvailableVolunteersServlet extends HttpServlet {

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

            // 1. Get JWT token
            String header = req.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Token missing\"}"
                );
                return;
            }

            String token = header.substring(7);

            // 2. Verify token
            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            // Only NGO can view available volunteers
            if (!"NGO".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Only NGOs can view available volunteers\"}"
                );
                return;
            }

            // 3. Retrieve available volunteers
            List<Volunteer> volunteers =
                    service.getAvailableVolunteers();

            // 4. Prepare JSON response
            StringBuilder json = new StringBuilder();

            json.append("{\"status\":\"success\",\"volunteers\":[");

            for (int i = 0; i < volunteers.size(); i++) {

                Volunteer v = volunteers.get(i);

                if (i > 0) {
                    json.append(",");
                }

                json.append("{")
                    .append("\"volunteerId\":").append(v.getVolunteerId()).append(",")
                    .append("\"fullName\":\"").append(escape(v.getFullName())).append("\",")
                    .append("\"phone\":\"").append(escape(v.getPhone())).append("\",")
                    .append("\"email\":\"").append(escape(v.getEmail())).append("\",")
                    .append("\"city\":\"").append(escape(v.getCity())).append("\",")
                    .append("\"serviceArea\":\"").append(escape(v.getServiceArea())).append("\",")
                    .append("\"availabilityStatus\":\"")
                    .append(escape(v.getAvailabilityStatus())).append("\"")
                    .append("}");
            }

            json.append("]}");

            res.setStatus(HttpServletResponse.SC_OK);
            res.getWriter().write(json.toString());

        } catch (JwtException e) {

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid or expired token\"}"
            );

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Server error\"}"
            );
        }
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
}