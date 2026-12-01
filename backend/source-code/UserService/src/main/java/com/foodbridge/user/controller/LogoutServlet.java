
package com.foodbridge.user.controller;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;


public class LogoutServlet extends HttpServlet {

    public void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        // Get existing session
        HttpSession session = req.getSession(false);

        // Check whether session exists
        if (session != null) {

            // Destroy session
            session.invalidate();
        }

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        PrintWriter out = res.getWriter();

        out.println("{");
        out.println("\"status\":\"success\",");
        out.println("\"message\":\"Logout successful\"");
        out.println("}");
    }
}
