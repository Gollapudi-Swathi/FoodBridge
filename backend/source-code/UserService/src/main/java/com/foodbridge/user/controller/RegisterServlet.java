package com.foodbridge.user.controller;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.user.model.User;
import com.foodbridge.user.model.Donor;
import com.foodbridge.user.model.UserAddress;
import com.foodbridge.user.service.UserService;


public class RegisterServlet extends HttpServlet {

    public void doPost(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {

        // Get registration details from HTML form
        String name = req.getParameter("fullName");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String phone = req.getParameter("phone");
        String role = req.getParameter("role");

        // Get address details
        String address = req.getParameter("address");
        String city = req.getParameter("city");
        String state = req.getParameter("state");
        String pincode = req.getParameter("pincode");

        // Get donor details
        String donorType = req.getParameter("donorType");
        String organizationName = req.getParameter("organizationName");

        // Create User object
        User user = new User();

        user.setFullName(name);
        user.setEmail(email);
        user.setPassword(password);
        user.setPhone(phone);
        user.setRole(role);

        // Create UserAddress object
        UserAddress userAddress = new UserAddress();

        userAddress.setAddress(address);
        userAddress.setCity(city);
        userAddress.setState(state);
        userAddress.setPincode(pincode);

        // Create Donor object
        Donor donor = null;

        if ("DONOR".equalsIgnoreCase(role)) {

            donor = new Donor();

            donor.setDonorType(donorType);
            donor.setOrganizationName(organizationName);
        }

        // Call UserService
        UserService service = new UserService();

        boolean result = service.registerUser(user, userAddress, donor);

        if (result) {

            res.sendRedirect("http://localhost:5502/login.html?status=success");

        } else {

            res.sendRedirect("http://localhost:5502/register.html?status=failed");
        }
    }
}
