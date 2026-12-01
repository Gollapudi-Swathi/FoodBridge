
package com.foodbridge.ngo.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.ngo.util.JwtUtil;

public class ViewDonationsServlet extends HttpServlet {

    @Override
    protected void doOptions(HttpServletRequest req,
            HttpServletResponse res) throws IOException {

        setHeaders(res);
        res.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doGet(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setHeaders(res);
        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        try {

            // Get JWT token
            String header = req.getHeader("Authorization");

            if (header == null || !header.startsWith("Bearer ")) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"Token missing\"}");
                return;
            }

            String token = header.substring(7);

            // Validate NGO role
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.getWriter().print(
                        "{\"status\":\"error\",\"message\":\"NGO access only\"}");
                return;
            }

            // Connect to DonationService API
            URL url = new URL(
                    "http://localhost:8080/DonationService/availableDonations");

            HttpURLConnection con =
                    (HttpURLConnection) url.openConnection();

            con.setRequestMethod("GET");
            con.setRequestProperty("Authorization", "Bearer " + token);
            con.setRequestProperty("Accept", "application/json");
            con.setConnectTimeout(5000);
            con.setReadTimeout(10000);

            int responseCode = con.getResponseCode();

            BufferedReader br;

            if (responseCode >= 200 && responseCode < 300) {
                br = new BufferedReader(
                        new InputStreamReader(con.getInputStream()));
            } else {
                br = new BufferedReader(
                        new InputStreamReader(con.getErrorStream()));
            }

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = br.readLine()) != null) {
                response.append(line);
            }

            br.close();
            con.disconnect();

            res.setStatus(responseCode);
            res.getWriter().print(response.toString());

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

            res.getWriter().print(
                    "{\"status\":\"error\","
                    + "\"message\":\"Unable to retrieve donations\"}");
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
