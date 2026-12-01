package com.foodbridge.user.controller;
import com.foodbridge.user.util.AdminTokenUtil;
import java.io.BufferedReader;
import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.JSONObject;

import com.foodbridge.user.service.UserService;


public class UpdateDonorStatusServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UserService service = new UserService();

    @Override
    protected void doOptions(HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Methods",
                "POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        response.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest request,
            HttpServletResponse response)
            throws ServletException, IOException {

        response.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Admin token missing\"}"
            );
            return;
        }

        String token = authHeader.substring(7);

        if (!AdminTokenUtil.isAdmin(token)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Unauthorized access. Admin only.\"}"
            );
            return;
        }

        try {

            StringBuilder json = new StringBuilder();
            String line;

            BufferedReader reader = request.getReader();

            while ((line = reader.readLine()) != null) {
                json.append(line);
            }

            JSONObject data = new JSONObject(json.toString());

            int userId = data.getInt("userId");
            String status = data.getString("status");

            if (!status.equalsIgnoreCase("ACTIVE")
                    && !status.equalsIgnoreCase("INACTIVE")) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Invalid account status\"}");

                return;
            }

            boolean updated =
                    service.updateDonorStatus(userId, status);

            JSONObject result = new JSONObject();

            if (updated) {

                result.put("status", "success");
                result.put("message", "Donor status updated successfully");

                response.setStatus(HttpServletResponse.SC_OK);

            } else {

                result.put("status", "error");
                result.put("message", "Donor not found or status unchanged");

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            }

            response.getWriter().write(result.toString());

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Unable to update donor status\"}");
        }
    }
}