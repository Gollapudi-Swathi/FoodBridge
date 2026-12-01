package com.foodbridge.admin.filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import com.foodbridge.admin.util.AdminJwtUtil;

public class AdminAuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig)
            throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        res.setContentType("application/json");
        res.setCharacterEncoding("UTF-8");

        String authorization = req.getHeader("Authorization");

        if (authorization == null ||
                !authorization.startsWith("Bearer ")) {

            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Authorization token required.\"}");
            return;
        }

        try {
            String token = authorization.substring(7);

            String role = AdminJwtUtil.getRole(token);

            if (!"ADMIN".equals(role)) {
                res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                res.getWriter().write(
                        "{\"status\":\"error\",\"message\":\"Admin access only.\"}");
                return;
            }

            AdminJwtUtil.validateToken(token);

            chain.doFilter(request, response);

        } catch (Exception e) {
            res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            res.getWriter().write(
                    "{\"status\":\"error\",\"message\":\"Invalid or expired token.\"}");
        }
    }

    @Override
    public void destroy() {
    }
}