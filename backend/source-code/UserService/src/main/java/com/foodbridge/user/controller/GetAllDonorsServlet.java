package com.foodbridge.user.controller;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import com.foodbridge.user.util.AdminTokenUtil;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.user.service.UserService;

import org.json.JSONArray;
import org.json.JSONObject;


public class GetAllDonorsServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UserService service = new UserService();

    @Override
    protected void doOptions(HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        response.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");
        response.setHeader("Access-Control-Allow-Methods",
                "GET, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        response.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest request,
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

            List<Map<String, Object>> donors = service.getAllDonors();

            JSONArray array = new JSONArray();

            for (Map<String, Object> donor : donors) {

                JSONObject obj = new JSONObject();

                obj.put("userId", donor.get("userId"));
                obj.put("fullName", donor.get("fullName"));
                obj.put("email", donor.get("email"));
                obj.put("phone", donor.get("phone"));
                obj.put("accountStatus", donor.get("accountStatus"));
                obj.put("createdAt",
                        String.valueOf(donor.get("createdAt")));

                array.put(obj);
            }

            JSONObject result = new JSONObject();

            result.put("status", "success");
            result.put("donors", array);

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(result.toString());

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            response.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Unable to fetch donors\"}");
        }
    }
}