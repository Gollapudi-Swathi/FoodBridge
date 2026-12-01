
package com.foodbridge.donation.controller;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import io.jsonwebtoken.JwtException;

import com.foodbridge.donation.model.Donation;
import com.foodbridge.donation.model.FoodDetails;
import com.foodbridge.donation.model.PickupDetails;
import com.foodbridge.donation.service.DonationService;
import com.foodbridge.donation.util.UserDBConnection;
import com.foodbridge.donation.util.JwtUtil;

@MultipartConfig

public class AddDonationServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String FRONTEND_URL =
            "http://localhost:5502";

    private DonationService donationService = new DonationService();

    // CORS headers
    private void setHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin", FRONTEND_URL);
        res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");
    }

    // Send JSON response without JSONObject
    private void sendResponse(
            HttpServletResponse res,
            int statusCode,
            String status,
            String message) throws IOException {

        res.setStatus(statusCode);

        String safeMessage = message
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");

        String json = "{\"status\":\"" + status
                + "\",\"message\":\"" + safeMessage + "\"}";

        res.getWriter().write(json);
    }

    // Check empty values
    private boolean isEmpty(String value) {
        return value == null || value.trim().isEmpty();
    }

    // OPTIONS request
    @Override
    protected void doOptions(
            HttpServletRequest req,
            HttpServletResponse res) throws IOException {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    // POST request
    @Override
    protected void doPost(
            HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setHeaders(res);

        try {

            // 1. JWT authentication

            String authHeader = req.getHeader("Authorization");

            if (isEmpty(authHeader)
                    || !authHeader.startsWith("Bearer ")) {

                sendResponse(res, 401, "failed",
                        "Please login first");
                return;
            }

            String token = authHeader.substring(7);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (!"DONOR".equalsIgnoreCase(role)) {

                sendResponse(res, 403, "failed",
                        "Only donors can add donations");
                return;
            }

            // 2. Get donor ID from user_db

            int donorId = 0;

            String donorQuery =
                    "SELECT donor_id FROM donors WHERE user_id = ?";

            try (Connection con = UserDBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(donorQuery)) {

                ps.setInt(1, userId);

                try (ResultSet rs = ps.executeQuery()) {

                    if (rs.next()) {
                        donorId = rs.getInt("donor_id");
                    }
                }
            }

            if (donorId == 0) {

                sendResponse(res, 404, "failed",
                        "Donor profile not found");
                return;
            }

            // 3. Read food information

            String foodName = req.getParameter("foodName");
            String foodType = req.getParameter("foodType");
            String quantityValue = req.getParameter("quantity");
            String unit = req.getParameter("unit");
            String description = req.getParameter("description");

            if (isEmpty(foodName)) {
                sendResponse(res, 400, "failed", "Food name is required");
                return;
            }

            if (isEmpty(foodType)) {
                sendResponse(res, 400, "failed", "Food type is required");
                return;
            }

            if (isEmpty(quantityValue)) {
                sendResponse(res, 400, "failed", "Quantity is required");
                return;
            }

            if (isEmpty(unit)) {
                sendResponse(res, 400, "failed", "Unit is required");
                return;
            }

            foodName = foodName.trim();
            foodType = foodType.trim();
            unit = unit.trim();

            if (description != null) {
                description = description.trim();
            }

            double quantity;

            try {

                quantity = Double.parseDouble(quantityValue.trim());

                if (!Double.isFinite(quantity) || quantity <= 0) {
                    sendResponse(res, 400, "failed",
                            "Quantity must be greater than zero");
                    return;
                }

            } catch (NumberFormatException e) {

                sendResponse(res, 400, "failed",
                        "Please enter a valid quantity");
                return;
            }

            // 4. Read food safety information

            String preparedAtValue = req.getParameter("preparedAt");
            String safeUntilValue = req.getParameter("safeUntil");
            String storageType = req.getParameter("storageType");
            String packagingStatus =
                    req.getParameter("packagingStatus");

            if (isEmpty(preparedAtValue)
                    || isEmpty(safeUntilValue)
                    || isEmpty(storageType)
                    || isEmpty(packagingStatus)) {

                sendResponse(res, 400, "failed",
                        "Please fill all required food safety information");
                return;
            }

            LocalDateTime preparedAt;
            LocalDateTime safeUntil;

            try {

                preparedAt = LocalDateTime.parse(preparedAtValue);
                safeUntil = LocalDateTime.parse(safeUntilValue);

            } catch (DateTimeParseException e) {

                sendResponse(res, 400, "failed",
                        "Invalid food preparation or safe-until date");
                return;
            }

            if (!safeUntil.isAfter(preparedAt)) {

                sendResponse(res, 400, "failed",
                        "Safe until time must be after prepared time");
                return;
            }

            // 5. Read pickup information

            String address = req.getParameter("address");
            String city = req.getParameter("city");
            String pincode = req.getParameter("pincode");

            String availableFromValue =
                    req.getParameter("availableFrom");

            String availableUntilValue =
                    req.getParameter("availableUntil");

            String instructions = req.getParameter("instructions");

            if (isEmpty(address)
                    || isEmpty(city)
                    || isEmpty(pincode)
                    || isEmpty(availableFromValue)
                    || isEmpty(availableUntilValue)) {

                sendResponse(res, 400, "failed",
                        "Please fill all required pickup information");
                return;
            }

            address = address.trim();
            city = city.trim();
            pincode = pincode.trim();

            if (!pincode.matches("\\d{6}")) {

                sendResponse(res, 400, "failed",
                        "Please enter a valid 6-digit pincode");
                return;
            }

            LocalDateTime availableFrom;
            LocalDateTime availableUntil;

            try {

                availableFrom =
                        LocalDateTime.parse(availableFromValue);

                availableUntil =
                        LocalDateTime.parse(availableUntilValue);

            } catch (DateTimeParseException e) {

                sendResponse(res, 400, "failed",
                        "Invalid pickup date or time");
                return;
            }

            if (!availableUntil.isAfter(availableFrom)) {

                sendResponse(res, 400, "failed",
                        "Pickup end time must be after pickup start time");
                return;
            }

            if (availableUntil.isAfter(safeUntil)) {

                sendResponse(res, 400, "failed",
                        "Pickup must finish before the food safety deadline");
                return;
            }

            // 6. Create Donation model

            Donation donation = new Donation();

            donation.setDonorId(donorId);
            donation.setFoodName(foodName);
            donation.setFoodType(foodType);
            donation.setQuantity(quantity);
            donation.setUnit(unit);
            donation.setDescription(description);

            // 7. Create FoodDetails model

            FoodDetails food = new FoodDetails();

            food.setPreparedAt(Timestamp.valueOf(preparedAt));
            food.setSafeUntil(Timestamp.valueOf(safeUntil));
            food.setStorageType(storageType);
            food.setPackagingStatus(packagingStatus);

            // 8. Create PickupDetails model

            PickupDetails pickup = new PickupDetails();

            pickup.setAddress(address);
            pickup.setCity(city);
            pickup.setPincode(pincode);

            pickup.setAvailableFrom(
                    Timestamp.valueOf(availableFrom));

            pickup.setAvailableUntil(
                    Timestamp.valueOf(availableUntil));

            pickup.setInstructions(instructions);

            // 9. Save donation

            boolean saved = donationService.addDonation(
                    donation, food, pickup);

            if (saved) {

                sendResponse(res, 200, "success",
                        "Food donation added successfully");

            } else {

                sendResponse(res, 500, "failed",
                        "Unable to save donation");
            }

        } catch (JwtException | IllegalArgumentException e) {

            sendResponse(res, 401, "failed",
                    "Invalid or expired login session");

        } catch (Exception e) {

            e.printStackTrace();

            sendResponse(res, 500, "failed",
                    "Server error while adding donation");
        }
    }
}
