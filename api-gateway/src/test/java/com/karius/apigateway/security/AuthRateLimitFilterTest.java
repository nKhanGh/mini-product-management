package com.karius.apigateway.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthRateLimitFilterTest {

    @Test
    void rejectsRequestsAboveConfiguredLimit() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(
                2,
                2,
                2,
                Clock.fixed(Instant.parse("2026-08-24T00:00:00Z"), ZoneOffset.UTC)
        );

        assertEquals(200, execute(filter).getStatus());
        assertEquals(200, execute(filter).getStatus());

        MockHttpServletResponse rejected = execute(filter);
        assertEquals(429, rejected.getStatus());
        assertEquals("60", rejected.getHeader("Retry-After"));
    }

    private MockHttpServletResponse execute(AuthRateLimitFilter filter)
            throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(
                "POST",
                "/auth/login"
        );
        request.setRemoteAddr("192.0.2.10");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
