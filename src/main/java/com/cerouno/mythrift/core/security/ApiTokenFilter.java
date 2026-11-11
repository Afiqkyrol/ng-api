package com.cerouno.mythrift.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Every request needs a valid login token ("Authorization: Bearer ..."), except signing in itself. Without one the API
 * answers 401, so nothing in it (stories, the AI, the game) can be used by someone who isn't signed in.
 */
@Component
public class ApiTokenFilter extends OncePerRequestFilter {

    private static final Set<String> OPEN = Set.of("/auth/login", "/error");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod()) || OPEN.contains(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (SecurityAuth.AuthorizeToken(request)) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"message\":\"Error\",\"data\":null,\"detailMessage\":\"Please sign in again.\"}");
    }
}
