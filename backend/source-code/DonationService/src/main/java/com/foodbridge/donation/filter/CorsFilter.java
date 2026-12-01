
package com.foodbridge.donation.filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

public class CorsFilter implements Filter {

    @Override
    public void init(FilterConfig config) throws ServletException {

        // Filter initialization
    }

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req =
                (HttpServletRequest) request;

        HttpServletResponse res =
                (HttpServletResponse) response;

        // Allow frontend origin
        res.setHeader("Access-Control-Allow-Origin",
                "http://localhost:5502");

        // Allow HTTP methods
        res.setHeader("Access-Control-Allow-Methods",
                "GET, POST, PUT, DELETE, OPTIONS");

        // Allow request headers
        res.setHeader("Access-Control-Allow-Headers",
                "Content-Type, Authorization");

        // Cache preflight response
        res.setHeader("Access-Control-Max-Age", "3600");

        // Handle OPTIONS request
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {

            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // Continue to servlet
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {

        // Filter cleanup
    }
}
