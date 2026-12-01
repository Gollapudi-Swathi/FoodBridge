package com.foodbridge.user.controller;

import java.io.IOException;
import java.io.PrintWriter;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.user.model.User;
import com.foodbridge.user.service.UserService;
import com.foodbridge.user.util.JwtUtil;

public class LoginServlet extends HttpServlet {

    public void doOptions(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

    	res.setHeader("Access-Control-Allow-Origin",
    	        "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
        res.setStatus(HttpServletResponse.SC_OK);
    }

    public void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

    	res.setHeader("Access-Control-Allow-Origin",
    	        "http://localhost:5502");
        res.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        UserService service = new UserService();
        User user = service.loginUser(email, password);

        PrintWriter out = res.getWriter();

        if (user != null) {

            String token = JwtUtil.generateToken(
                    user.getUserId(),
                    user.getRole()
            );

            out.print("{");
            out.print("\"status\":\"success\",");
            out.print("\"message\":\"Login successful\",");
            out.print("\"token\":\"" + token + "\",");
            out.print("\"userId\":" + user.getUserId() + ",");
            out.print("\"fullName\":\"" + user.getFullName() + "\",");
            out.print("\"role\":\"" + user.getRole() + "\"");
            out.print("}");

        } else {

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

            out.print("{");
            out.print("\"status\":\"failed\",");
            out.print("\"message\":\"Invalid email or password\"");
            out.print("}");
        }

        out.flush();
   

    }
}

