
package com.foodbridge.ngo.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.regex.Pattern;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.ngo.model.NGO;
import com.foodbridge.ngo.service.NGOService;
import com.foodbridge.ngo.util.JwtUtil;

public class NGOProfileServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String VOLUNTEER_ASSIGNMENTS_URL =
        "http://localhost:8080/AssignmentService/volunteerAssignments";

    NGOService service = new NGOService();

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

        PrintWriter out = res.getWriter();

        try {

            String token = getToken(req);

            String role = JwtUtil.getRole(token);

            NGO ngo = null;

            // NGO retrieves their own profile
            if ("NGO".equals(role)) {

                int userId = JwtUtil.getUserId(token);

                ngo = service.getNGOByUserId(userId);

            }

            // Volunteer retrieves the NGO assigned to their task
            else if ("VOLUNTEER".equals(role)) {

                String ngoIdValue = req.getParameter("ngoId");

                if (ngoIdValue == null || ngoIdValue.trim().isEmpty()) {

                    res.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                    out.print("{\"status\":\"error\","
                            + "\"message\":\"NGO ID is required\"}");

                    return;
                }

                int ngoId = Integer.parseInt(ngoIdValue);

                if (ngoId <= 0) {

                    res.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                    out.print("{\"status\":\"error\","
                            + "\"message\":\"Invalid NGO ID\"}");

                    return;
                }

                // Verify that this NGO is assigned to the volunteer
                if (!isAssignedNGO(token, ngoId)) {

                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);

                    out.print("{\"status\":\"error\","
                            + "\"message\":\"This NGO is not assigned to you\"}");

                    return;
                }

                ngo = service.getNGOById(ngoId);

            } else {

                res.setStatus(HttpServletResponse.SC_FORBIDDEN);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"Access denied\"}");

                return;
            }

            if (ngo == null) {

                res.setStatus(HttpServletResponse.SC_NOT_FOUND);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"NGO profile not found\"}");

                return;
            }

            sendNGOProfile(out, ngo);

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            out.print("{\"status\":\"error\","
                    + "\"message\":\"Invalid or expired token\"}");
        }
    }


    // Verify NGO belongs to one of the volunteer's assignments
    private boolean isAssignedNGO(String token, int ngoId)
            throws IOException {

        URL url = new URL(VOLUNTEER_ASSIGNMENTS_URL);

        HttpURLConnection con =
                (HttpURLConnection) url.openConnection();

        con.setRequestMethod("GET");

        con.setRequestProperty(
                "Authorization", "Bearer " + token);

        con.setConnectTimeout(10000);
        con.setReadTimeout(10000);

        int status = con.getResponseCode();

        BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        status >= 200 && status < 300
                                ? con.getInputStream()
                                : con.getErrorStream()
                )
        );

        StringBuilder result = new StringBuilder();

        String line;

        while ((line = reader.readLine()) != null) {
            result.append(line);
        }

        reader.close();
        con.disconnect();

        if (status < 200 || status >= 300) {
            return false;
        }

        String regex =
                "\"ngoId\"\\s*:\\s*" + ngoId + "\\s*(,|})";

        return Pattern.compile(regex)
                .matcher(result.toString())
                .find();
    }


    // Return NGO information as JSON
    private void sendNGOProfile(PrintWriter out, NGO ngo) {

        out.print("{"
                + "\"status\":\"success\","
                + "\"ngoId\":" + ngo.getNgoId() + ","
                + "\"organizationName\":\""
                + escapeJSON(ngo.getOrganizationName()) + "\","
                + "\"registrationNumber\":\""
                + escapeJSON(ngo.getRegistrationNumber()) + "\","
                + "\"contactPerson\":\""
                + escapeJSON(ngo.getContactPerson()) + "\","
                + "\"phone\":\""
                + escapeJSON(ngo.getPhone()) + "\","
                + "\"address\":\""
                + escapeJSON(ngo.getAddress()) + "\","
                + "\"city\":\""
                + escapeJSON(ngo.getCity()) + "\","
                + "\"state\":\""
                + escapeJSON(ngo.getState()) + "\","
                + "\"pincode\":\""
                + escapeJSON(ngo.getPincode()) + "\","
                + "\"verificationStatus\":\""
                + escapeJSON(ngo.getVerificationStatus()) + "\""
                + "}");
    }


    @Override
    protected void doPost(HttpServletRequest req,
            HttpServletResponse res)
            throws ServletException, IOException {

        setHeaders(res);

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        PrintWriter out = res.getWriter();

        try {

            String token = getToken(req);

            int userId = JwtUtil.getUserId(token);
            String role = JwtUtil.getRole(token);

            if (!"NGO".equals(role)) {

                res.setStatus(HttpServletResponse.SC_FORBIDDEN);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"NGO access only\"}");

                return;
            }

            NGO ngo = new NGO();

            ngo.setUserId(userId);

            ngo.setOrganizationName(
                    req.getParameter("organizationName"));

            ngo.setRegistrationNumber(
                    req.getParameter("registrationNumber"));

            ngo.setContactPerson(
                    req.getParameter("contactPerson"));

            ngo.setPhone(req.getParameter("phone"));

            ngo.setAddress(req.getParameter("address"));

            ngo.setCity(req.getParameter("city"));

            ngo.setState(req.getParameter("state"));

            ngo.setPincode(req.getParameter("pincode"));

            if (ngo.getOrganizationName() == null
                    || ngo.getOrganizationName().trim().isEmpty()
                    || ngo.getCity() == null
                    || ngo.getCity().trim().isEmpty()) {

                res.setStatus(HttpServletResponse.SC_BAD_REQUEST);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"Required fields are missing\"}");

                return;
            }

            NGO existingNGO = service.getNGOByUserId(userId);

            boolean result;

            if (existingNGO == null) {

                result = service.registerNGO(ngo);

            } else {

                result = service.updateNGO(ngo);
            }

            if (result) {

                res.setStatus(HttpServletResponse.SC_OK);

                out.print("{\"status\":\"success\","
                        + "\"message\":\"NGO profile saved successfully\"}");

            } else {

                res.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

                out.print("{\"status\":\"error\","
                        + "\"message\":\"Unable to save NGO profile\"}");
            }

        } catch (Exception e) {

            e.printStackTrace();

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            out.print("{\"status\":\"error\","
                    + "\"message\":\"Invalid or expired token\"}");
        }
    }


    private String getToken(HttpServletRequest req) {

        String header = req.getHeader("Authorization");

        if (header == null || !header.startsWith("Bearer ")) {
            throw new RuntimeException("Token missing");
        }

        return header.substring(7);
    }


    private void setHeaders(HttpServletResponse res) {

        res.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");

        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        res.setHeader("Access-Control-Allow-Methods",
                "GET, POST, OPTIONS");
    }


    private String escapeJSON(String value) {

        if (value == null) {
            return "";
        }

        return value.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
