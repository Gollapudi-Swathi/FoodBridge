package com.foodbridge.user.controller;

import java.io.BufferedReader;
import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.JSONObject;

import com.foodbridge.user.service.UserService;
import com.foodbridge.user.util.AdminTokenUtil;


public class UpdateNGOStatusServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UserService service = new UserService();

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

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
                "{\"status\":\"error\",\"message\":\"Admin access only\"}"
            );
            return;
        }

        StringBuilder body = new StringBuilder();
        String line;

        try (BufferedReader reader = request.getReader()) {
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }
        }

        try {
            JSONObject data = new JSONObject(body.toString());

            int userId = data.getInt("userId");
            String status = data.getString("status");

            if (userId <= 0 ||
                (!"ACTIVE".equals(status) && !"INACTIVE".equals(status))) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Invalid NGO details\"}"
                );
                return;
            }

            boolean updated = service.updateNGOStatus(userId, status);

            JSONObject result = new JSONObject();

            if (updated) {
                result.put("status", "success");
                result.put("message", "NGO status updated successfully");
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                result.put("status", "error");
                result.put("message", "NGO not found or status unchanged");
            }

            response.getWriter().write(result.toString());

        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid request data\"}"
            );
        }
    }
}