
package com.foodbridge.user.controller;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.json.JSONArray;
import org.json.JSONObject;

import com.foodbridge.user.service.UserService;
import com.foodbridge.user.util.AdminTokenUtil;

@WebServlet("/getAllVolunteers")
public class GetAllVolunteersServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private UserService service = new UserService();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            JSONObject error = new JSONObject();
            error.put("status", "error");
            error.put("message", "Authorization token is required.");

            response.getWriter().write(error.toString());
            return;
        }

        String token = authHeader.substring(7);

        if (!AdminTokenUtil.isAdmin(token)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);

            JSONObject error = new JSONObject();
            error.put("status", "error");
            error.put("message", "Admin access required.");

            response.getWriter().write(error.toString());
            return;
        }

        try {
            List<Map<String, Object>> volunteers =
                    service.getAllVolunteers();

            JSONArray volunteerArray = new JSONArray(volunteers);

            JSONObject result = new JSONObject();
            result.put("status", "success");
            result.put("volunteers", volunteerArray);

            response.getWriter().write(result.toString());

        } catch (Exception e) {

            e.printStackTrace();

            response.setStatus(
                HttpServletResponse.SC_INTERNAL_SERVER_ERROR
            );

            JSONObject error = new JSONObject();
            error.put("status", "error");
            error.put("message", "Unable to retrieve volunteers.");

            response.getWriter().write(error.toString());
        }
    }
}
