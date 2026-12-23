package com.project.scanner.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.scanner.config.SecurityProperties;
import com.project.scanner.exception.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fixed-window rate limiter for /api/auth/** keyed by client IP, to slow down
 * credential stuffing and brute-force attempts.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private record Window(long startMillis, int count) {
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int limit;
    private final long windowMillis;
    private final ObjectMapper mapper;

    public AuthRateLimitFilter(SecurityProperties props, ObjectMapper mapper) {
        this.limit = props.rateLimit().authRequestsPerWindow();
        this.windowMillis = props.rateLimit().windowSeconds() * 1000L;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long now = System.currentTimeMillis();
        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMillis() >= windowMillis);
        }
        Window w = windows.compute(ClientIp.of(request), (ip, old) ->
                old == null || now - old.startMillis() >= windowMillis
                        ? new Window(now, 1)
                        : new Window(old.startMillis(), old.count() + 1));
        if (w.count() > limit) {
            long retryAfter = Math.max(1, (w.startMillis() + windowMillis - now) / 1000);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            mapper.writeValue(response.getOutputStream(), ErrorResponse.of(429, "Too Many Requests",
                    "Too many authentication attempts. Try again in " + retryAfter + " seconds.",
                    request.getRequestURI()));
            return;
        }
        chain.doFilter(request, response);
    }
}
