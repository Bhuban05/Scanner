package com.example.Scanner.security.ratelimit;

import com.example.Scanner.security.ClientIp;
import com.example.Scanner.security.handler.ErrorResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Applies the RateLimiter to /api/auth/** to slow down password guessing. */
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final ErrorResponseWriter errorWriter;

    public AuthRateLimitFilter(RateLimiter rateLimiter, ErrorResponseWriter errorWriter) {
        this.rateLimiter = rateLimiter;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        RateLimiter.Decision decision = rateLimiter.tryAcquire(ClientIp.of(request));
        if (!decision.allowed()) {
            response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
            errorWriter.write(request, response, 429, "Too Many Requests",
                    "Too many authentication attempts. Try again in " + decision.retryAfterSeconds() + " seconds.");
            return;
        }
        chain.doFilter(request, response);
    }
}
