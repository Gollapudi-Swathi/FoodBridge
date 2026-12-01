
package com.foodbridge.donation.controller;

import java.io.IOException;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.foodbridge.donation.model.Donation;
import com.foodbridge.donation.service.DonationService;
import com.foodbridge.donation.util.JwtUtil;

public class AcceptedDonationsServlet extends HttpServlet {

    private DonationService service = new DonationService();

    private ObjectMapper mapper = new ObjectMapper();


    protected void doPost(HttpServletRequest req,
                          HttpServletResponse res)
                          throws ServletException, IOException {

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            // 1. Read JWT token
            String authHeader = req.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {

                res.setStatus(401);

                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Token missing\"}");

                return;
            }

            String token = authHeader.substring(7);


            // 2. Validate token and NGO role
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {

                res.setStatus(403);

                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Access denied\"}");

                return;
            }


            // 3. Receive accepted donation IDs
            String ids = req.getParameter("donationIds");

            List<Integer> donationIds = new ArrayList<>();

            if (ids != null && !ids.trim().isEmpty()) {

                for (String id : ids.split(",")) {

                    donationIds.add(Integer.parseInt(id.trim()));

                }
            }


            // 4. Retrieve donation details
            List<Donation> donations =
                    service.getAcceptedDonations(donationIds);


            // 5. Convert results to JSON
            List<Map<String, Object>> result = new ArrayList<>();

            for (Donation d : donations) {

                Map<String, Object> item = new HashMap<>();

                item.put("donationId", d.getDonationId());

                item.put("donorId", d.getDonorId());

                // Actual donor name from user_db
                item.put("donorName", d.getDonorName());

                item.put("foodName", d.getFoodName());

                item.put("foodType", d.getFoodType());

                item.put("description", d.getDescription());

                item.put("quantity", d.getQuantity());

                item.put("unit", d.getUnit());

                item.put("status", d.getStatus());

                item.put("createdAt", d.getCreatedAt());

                // Food safety deadline from food_details
                item.put("safeUntil", d.getSafeUntil());

                result.add(item);
            }


            // 6. Send JSON response
            res.getWriter().write(
                    mapper.writeValueAsString(result));


        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(500);

            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Unable to retrieve accepted donations\"}");

        }
    }
}
