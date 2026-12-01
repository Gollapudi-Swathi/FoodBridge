
package com.foodbridge.donation.controller;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.donation.model.Donation;
import com.foodbridge.donation.model.FoodDetails;
import com.foodbridge.donation.model.PickupDetails;
import com.foodbridge.donation.service.DonationService;
import com.foodbridge.donation.util.UserDBConnection;
import com.foodbridge.donation.util.JwtUtil;

import io.jsonwebtoken.JwtException;

public class UpdateDonationServlet extends HttpServlet {

    public void doOptions(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        res.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        res.setStatus(HttpServletResponse.SC_OK);
    }

    public void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        res.setHeader("Access-Control-Allow-Origin", "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {
            // 1. Validate JWT
            String authHeader = req.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.getWriter().print(
                    "{\"status\":\"failed\",\"message\":\"Please login first\"}");
                return;
            }

            String token = authHeader.substring(7);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (!"DONOR".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.getWriter().print(
                    "{\"status\":\"failed\",\"message\":\"Only donors can update donations\"}");
                return;
            }

            // 2. Find donor ID from user_db
            int donorId;

            String sql = "SELECT donor_id FROM donors WHERE user_id=?";

            try (Connection con = UserDBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, userId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        res.getWriter().print(
                            "{\"status\":\"failed\",\"message\":\"Donor profile not found\"}");
                        return;
                    }

                    donorId = rs.getInt("donor_id");
                }
            }

            // 3. Read donation ID
            int donationId = Integer.parseInt(
                req.getParameter("donationId"));

            // 4. Read donation details
            String foodName = req.getParameter("foodName");
            String foodType = req.getParameter("foodType");
            String description = req.getParameter("description");
            double quantity = Double.parseDouble(req.getParameter("quantity"));
            String unit = req.getParameter("unit");

            // 5. Read food details
            String preparedAt = req.getParameter("preparedAt");
            String safeUntil = req.getParameter("safeUntil");
            String storageType = req.getParameter("storageType");
            String packagingStatus = req.getParameter("packagingStatus");

            // 6. Read pickup details
            String address = req.getParameter("address");
            String city = req.getParameter("city");
            String pincode = req.getParameter("pincode");
            String availableFrom = req.getParameter("availableFrom");
            String availableUntil = req.getParameter("availableUntil");
            String instructions = req.getParameter("instructions");

            // 7. Validate required values and time order
            if (donationId <= 0 || foodName == null || foodName.trim().isEmpty()
                    || quantity <= 0 || !Double.isFinite(quantity)
                    || preparedAt == null || safeUntil == null
                    || availableFrom == null || availableUntil == null) {

                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                res.getWriter().print(
                    "{\"status\":\"failed\",\"message\":\"Please provide valid donation details\"}");
                return;
            }

            LocalDateTime prepared = LocalDateTime.parse(preparedAt);
            LocalDateTime safe = LocalDateTime.parse(safeUntil);
            LocalDateTime from = LocalDateTime.parse(availableFrom);
            LocalDateTime until = LocalDateTime.parse(availableUntil);

            if (!safe.isAfter(prepared) || !until.isAfter(from)) {
                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                res.getWriter().print(
                    "{\"status\":\"failed\",\"message\":\"Please check the food safety and pickup times\"}");
                return;
            }

            // 8. Create Donation object
            Donation donation = new Donation();
            donation.setDonorId(donorId);
            donation.setFoodName(foodName.trim());
            donation.setFoodType(foodType);
            donation.setDescription(description);
            donation.setQuantity(quantity);
            donation.setUnit(unit);

            // 9. Create FoodDetails object
            FoodDetails food = new FoodDetails();
            food.setPreparedAt(Timestamp.valueOf(prepared));
            food.setSafeUntil(Timestamp.valueOf(safe));
            food.setStorageType(storageType);
            food.setPackagingStatus(packagingStatus);

            // 10. Create PickupDetails object
            PickupDetails pickup = new PickupDetails();
            pickup.setAddress(address);
            pickup.setCity(city);
            pickup.setPincode(pincode);
            pickup.setAvailableFrom(Timestamp.valueOf(from));
            pickup.setAvailableUntil(Timestamp.valueOf(until));
            pickup.setInstructions(instructions);

            // 11. Update through DonationService
            DonationService service = new DonationService();

            boolean result = service.updateDonation(
                donationId, donorId, donation, food, pickup);

            if (result) {
                res.getWriter().print(
                    "{\"status\":\"success\",\"message\":\"Donation updated successfully\"}");
            } else {
                res.setStatus(HttpServletResponse.SC_CONFLICT);
                res.getWriter().print(
                    "{\"status\":\"failed\",\"message\":\"Donation could not be updated. It may not belong to you or may no longer be pending.\"}");
            }

        } catch (JwtException e) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().print(
                "{\"status\":\"failed\",\"message\":\"Invalid or expired login session\"}");

        } catch (NumberFormatException | java.time.format.DateTimeParseException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            res.getWriter().print(
                "{\"status\":\"failed\",\"message\":\"Invalid donation ID, quantity or date/time\"}");

        } catch (Exception e) {
            e.printStackTrace();
            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            res.getWriter().print(
                "{\"status\":\"failed\",\"message\":\"Something went wrong while updating donation\"}");
        }
    }
}
