
package com.foodbridge.ngo.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.ngo.model.NGO;
import com.foodbridge.ngo.model.DonationDecision;
import com.foodbridge.ngo.service.NGOService;
import com.foodbridge.ngo.util.JwtUtil;

public class DonationDecisionServlet extends HttpServlet {

    NGOService service = new NGOService();

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res) throws IOException {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setHeaders(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            // 1. Validate JWT token
            String header = req.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"Token missing\"}");
                return;
            }

            String token = header.substring(7);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"NGO access only\"}");
                return;
            }

            // 2. Find the logged-in NGO
            NGO ngo = service.getNGOByUserId(userId);

            if (ngo == null) {
                res.setStatus(HttpServletResponse.SC_NOT_FOUND);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"NGO profile not found\"}");
                return;
            }

            // 3. Get donation information
            String id = req.getParameter("donationId");
            String decisionValue = req.getParameter("decision");
            String remarks = req.getParameter("remarks");

            if (id == null || !id.matches("[1-9][0-9]*")) {
                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"Invalid donation ID\"}");
                return;
            }

            if (!"ACCEPTED".equals(decisionValue)
                    && !"REJECTED".equals(decisionValue)) {

                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"Invalid decision\"}");
                return;
            }

            int donationId = Integer.parseInt(id);

            // 4. If accepted, update DonationService first
            if ("ACCEPTED".equals(decisionValue)) {

                URL url = new URL(
                        "http://localhost:8080/DonationService/updateDonationStatus");

                HttpURLConnection con =
                        (HttpURLConnection) url.openConnection();

                con.setRequestMethod("POST");
                con.setDoOutput(true);
                con.setConnectTimeout(5000);
                con.setReadTimeout(10000);

                con.setRequestProperty(
                        "Authorization", "Bearer " + token);

                con.setRequestProperty(
                        "Content-Type",
                        "application/x-www-form-urlencoded");

                String data = "donationId="
                        + URLEncoder.encode(
                                id, StandardCharsets.UTF_8.name())
                        + "&decision=ACCEPTED";

                try (OutputStream os = con.getOutputStream()) {
                    os.write(data.getBytes(StandardCharsets.UTF_8));
                }

                int responseCode = con.getResponseCode();

                if (responseCode != HttpServletResponse.SC_OK) {

                    con.disconnect();

                    res.setStatus(responseCode);
                    res.getWriter().print(
                            "{\"status\":\"error\","
                            + "\"message\":\"Donation could not be accepted\"}");
                    return;
                }

                con.disconnect();
            }

            // 5. Save the decision in NGO database
            DonationDecision decision = new DonationDecision();

            decision.setDonationId(donationId);
            decision.setNgoId(ngo.getNgoId());
            decision.setDecision(decisionValue);
            decision.setRemarks(remarks);

            boolean result = service.saveDonationDecision(decision);

            if (result) {

                res.getWriter().print(
                        "{\"status\":\"success\","
                        + "\"message\":\"Donation decision saved successfully\"}");

            } else {

                res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

                res.getWriter().print(
                        "{\"status\":\"error\","
                        + "\"message\":\"Unable to save donation decision\"}");
            }

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            res.getWriter().print(
                    "{\"status\":\"error\","
                    + "\"message\":\"Invalid token or request failed\"}");
        }
    }

    private void setHeaders(HttpServletResponse res) {

    	res.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Methods",
                "POST, OPTIONS");

        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");
    }
}
