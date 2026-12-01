package com.foodbridge.admin.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.admin.util.AdminJwtUtil;


public class ManageNGOsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        response.setHeader("Access-Control-Allow-Methods", "GET, OPTIONS");

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Admin token missing\"}"
            );
            return;
        }

        String token = authHeader.substring(7);

        try {
            if (!"ADMIN".equals(AdminJwtUtil.getRole(token))) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Admin access only\"}"
                );
                return;
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Invalid or expired token\"}"
            );
            return;
        }

        HttpURLConnection con = null;

        try {
            URL url = new URL(
                "http://localhost:8080/UserService/getAllNGOs"
            );

            con = (HttpURLConnection) url.openConnection();
            con.setRequestMethod("GET");
            con.setRequestProperty("Authorization", "Bearer " + token);

            int statusCode = con.getResponseCode();

            BufferedReader br = new BufferedReader(
                new InputStreamReader(
                    statusCode >= 200 && statusCode < 300
                        ? con.getInputStream()
                        : con.getErrorStream()
                )
            );

            StringBuilder result = new StringBuilder();
            String line;

            while ((line = br.readLine()) != null) {
                result.append(line);
            }

            br.close();

            response.setStatus(statusCode);
            response.getWriter().write(result.toString());

        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Unable to fetch NGOs\"}"
            );
        } finally {
            if (con != null) {
                con.disconnect();
            }
        }
    }
}