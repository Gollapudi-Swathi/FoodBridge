
package com.foodbridge.ngo.controller;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.ngo.model.NGO;
import com.foodbridge.ngo.service.NGOService;
import com.foodbridge.ngo.util.JwtUtil;

public class AcceptedDonationsServlet extends HttpServlet {

    private NGOService service = new NGOService();

    protected void doOptions(HttpServletRequest req,
                             HttpServletResponse res) {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    protected void doGet(HttpServletRequest req,
                         HttpServletResponse res)
                         throws ServletException, IOException {

        setHeaders(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            // 1. Get JWT token
            String authHeader = req.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                res.setStatus(401);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Token missing\"}");
                return;
            }

            String token = authHeader.substring(7);

            // 2. Validate token
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                res.setStatus(403);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Access denied\"}");
                return;
            }

            int userId = JwtUtil.getUserId(token);

            // 3. Get NGO profile
            NGO ngo = service.getNGOByUserId(userId);

            if (ngo == null) {
                res.setStatus(404);
                res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"NGO profile not found\"}");
                return;
            }

            int ngoId = ngo.getNgoId();

            // 4. Get accepted donation IDs
            List<Integer> donationIds =
                    service.getAcceptedDonationIds(ngoId);

            if (donationIds.isEmpty()) {
                res.getWriter().write("[]");
                return;
            }

            // 5. Convert donation IDs into comma-separated values
            StringBuilder ids = new StringBuilder();

            for (int i = 0; i < donationIds.size(); i++) {

                if (i > 0) {
                    ids.append(",");
                }

                ids.append(donationIds.get(i));
            }

            // 6. Connect to DonationService
            URL url = new URL(
                "http://localhost:8080/DonationService/acceptedDonations");

            HttpURLConnection con =
                    (HttpURLConnection) url.openConnection();

            con.setRequestMethod("POST");
            con.setDoOutput(true);
            con.setConnectTimeout(10000);
            con.setReadTimeout(15000);

            con.setRequestProperty(
                "Content-Type",
                "application/x-www-form-urlencoded");

            con.setRequestProperty(
                "Authorization",
                "Bearer " + token);

            // 7. Send accepted donation IDs
            String params = "donationIds=" +
                    URLEncoder.encode(ids.toString(), "UTF-8");

            try (OutputStream os = con.getOutputStream()) {
                os.write(params.getBytes(StandardCharsets.UTF_8));
            }

            // 8. Read DonationService response
            int statusCode = con.getResponseCode();

            BufferedReader br;

            if (statusCode >= 200 && statusCode < 300) {
                br = new BufferedReader(
                    new InputStreamReader(con.getInputStream(),
                                          StandardCharsets.UTF_8));
            } else {
                br = new BufferedReader(
                    new InputStreamReader(con.getErrorStream(),
                                          StandardCharsets.UTF_8));
            }

            StringBuilder response = new StringBuilder();
            String line;

            try (BufferedReader reader = br) {
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
            }

            con.disconnect();

            // 9. Return response to frontend
            res.setStatus(statusCode);
            res.getWriter().write(response.toString());

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(500);
            res.getWriter().write(
                "{\"status\":\"error\",\"message\":\"Unable to load accepted donations\"}");
        }
    }

    private void setHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin",
                      "http://localhost:5502");

        res.setHeader("Access-Control-Allow-Methods",
                      "GET, OPTIONS");

        res.setHeader("Access-Control-Allow-Headers",
                      "Content-Type, Authorization");
    }
}
