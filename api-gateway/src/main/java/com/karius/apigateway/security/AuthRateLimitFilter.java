package com.karius.apigateway.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000L;
    private static final int MAX_TRACKED_CLIENTS = 10_000;

    private final Map<String, RateWindow> windows = new ConcurrentHashMap<>();
    private final int loginLimit;
    private final int registerLimit;
    private final int refreshLimit;
    private final Clock clock;

    @Autowired
    public AuthRateLimitFilter(
            @Value("${security.rate-limit.login-per-minute:10}") int loginLimit,
            @Value("${security.rate-limit.register-per-minute:5}") int registerLimit,
            @Value("${security.rate-limit.refresh-per-minute:30}") int refreshLimit
    ) {
        this(loginLimit, registerLimit, refreshLimit, Clock.systemUTC());
    }

    AuthRateLimitFilter(
            int loginLimit,
            int registerLimit,
            int refreshLimit,
            Clock clock
    ) {
        this.loginLimit = loginLimit;
        this.registerLimit = registerLimit;
        this.refreshLimit = refreshLimit;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || limitFor(request.getRequestURI()) == 0;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        long now = clock.millis();
        String key = request.getRemoteAddr() + ":" + request.getRequestURI();
        int limit = limitFor(request.getRequestURI());

        RateWindow window = windows.compute(key, (ignored, current) -> {
            if (current == null || current.expiresAt() <= now) {
                return new RateWindow(1, now + WINDOW_MILLIS);
            }
            return new RateWindow(current.count() + 1, current.expiresAt());
        });

        if (windows.size() > MAX_TRACKED_CLIENTS) {
            windows.entrySet().removeIf(entry -> entry.getValue().expiresAt() <= now);
        }

        if (window.count() > limit) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Retry-After", "60");
            response.getWriter().write("""
                    {"code":"AUTH_009","message":"Too many authentication requests"}
                    """);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private int limitFor(String path) {
        return switch (path) {
            case "/auth/login" -> loginLimit;
            case "/auth/register" -> registerLimit;
            case "/auth/refresh-token" -> refreshLimit;
            default -> 0;
        };
    }

    private record RateWindow(int count, long expiresAt) {
    }
}
