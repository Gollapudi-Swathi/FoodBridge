
package com.foodbridge.admin.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.foodbridge.admin.model.Admin;
import com.foodbridge.admin.service.AdminService;
import com.foodbridge.admin.util.AdminJwtUtil;

public class AdminLoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private AdminService adminService = new AdminService();

    private ObjectMapper mapper = new ObjectMapper();


    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> result = new HashMap<>();

        try {

            // Read JSON request
            StringBuilder json = new StringBuilder();

            BufferedReader reader = request.getReader();

            String line;

            while ((line = reader.readLine()) != null) {
                json.append(line);
            }

            JsonNode requestData = mapper.readTree(json.toString());

            String email = requestData.path("email").asText("").trim();

            String password = requestData.path("password").asText("");

            // Validate input
            if (email.isEmpty() || password.isEmpty()) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                result.put("status", "error");
                result.put("message", "Email and password are required.");

                mapper.writeValue(response.getWriter(), result);

                return;
            }

            // Authenticate admin
            Admin admin = adminService.authenticateAdmin(email, password);

            if (admin == null) {

                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

                result.put("status", "error");
                result.put("message",
                        "Invalid credentials or inactive admin account.");

                mapper.writeValue(response.getWriter(), result);

                return;
            }

            // Generate JWT
            String token = AdminJwtUtil.generateToken(
                    admin.getAdminId(),
                    admin.getEmail()
            );

            // Successful login response
            result.put("status", "success");
            result.put("message", "Admin login successful.");
            result.put("token", token);
            result.put("adminId", admin.getAdminId());
            result.put("fullName", admin.getFullName());
            result.put("email", admin.getEmail());
            result.put("role", "ADMIN");

            response.setStatus(HttpServletResponse.SC_OK);

            mapper.writeValue(response.getWriter(), result);

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            result.clear();
            result.put("status", "error");
            result.put("message", "Unable to process admin login.");

            mapper.writeValue(response.getWriter(), result);
        }
    }
}
