
package com.foodbridge.admin.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.foodbridge.admin.util.AdminJwtUtil;


public class UpdateDonorStatusServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String USER_SERVICE_URL =
        "http://localhost:8080/UserService/updateDonorStatus";

    private ObjectMapper mapper = new ObjectMapper();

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

        // 1. Validate admin token

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Admin token required\"}");

            return;
        }

        String token = authHeader.substring(7);

        try {

            if (!"ADMIN".equals(AdminJwtUtil.getRole(token))) {

                response.setStatus(HttpServletResponse.SC_FORBIDDEN);

                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Admin access required\"}");

                return;
            }

        } catch (Exception e) {

            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid or expired admin token\"}");

            return;
        }

        // 2. Read request JSON

        JsonNode requestData;

        try {

            requestData = mapper.readTree(request.getReader());

            int userId = requestData.path("userId").asInt(0);

            String status = requestData.path("status").asText("");

            if (userId <= 0 ||
                    (!"ACTIVE".equalsIgnoreCase(status)
                    && !"INACTIVE".equalsIgnoreCase(status))) {

                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Invalid donor details\"}");

                return;
            }

        } catch (Exception e) {

            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);

            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid JSON request\"}");

            return;
        }

        // 3. Forward request to UserService

        HttpURLConnection con = null;

        try {

            URL url = new URL(USER_SERVICE_URL);

            con = (HttpURLConnection) url.openConnection();

            con.setRequestMethod("POST");

            con.setDoOutput(true);

            con.setConnectTimeout(10000);

            con.setReadTimeout(10000);

            con.setRequestProperty(
                "Content-Type", "application/json");

            con.setRequestProperty(
                "Authorization", "Bearer " + token);

            // Forward original JSON body
            byte[] body = mapper.writeValueAsBytes(requestData);

            try (OutputStream os = con.getOutputStream()) {
                os.write(body);
            }

            int statusCode = con.getResponseCode();

            InputStream stream =
                (statusCode >= 200 && statusCode < 400)
                ? con.getInputStream()
                : con.getErrorStream();

            StringBuilder result = new StringBuilder();

            if (stream != null) {

                try (BufferedReader reader =
                        new BufferedReader(
                            new InputStreamReader(stream, "UTF-8"))) {

                    String line;

                    while ((line = reader.readLine()) != null) {
                        result.append(line);
                    }
                }
            }

            response.setStatus(statusCode);

            response.getWriter().write(result.toString());

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                HttpServletResponse.SC_SERVICE_UNAVAILABLE);

            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"UserService is unavailable\"}");

        } finally {

            if (con != null) {
                con.disconnect();
            }
        }
    }
}
