package com.karius.userservice.common.exception;

import com.karius.userservice.common.response.ErrorResponse;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler(new ObjectMapper());

    @Test
    void preservesFeignStatusAndErrorBody() {
        Request request = Request.create(
                Request.HttpMethod.GET,
                "http://auth-service/internal/users/unknown",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null
        );
        Response response = Response.builder()
                .status(HttpStatus.NOT_FOUND.value())
                .reason("Not Found")
                .request(request)
                .headers(Map.of())
                .body(
                        "{\"code\":\"AUTH_002\",\"message\":\"User not found\"}",
                        StandardCharsets.UTF_8
                )
                .build();
        FeignException exception = FeignException.errorStatus(
                "AuthServiceClient#getUser",
                response
        );

        ResponseEntity<ErrorResponse> result =
                handler.handleFeignException(exception);

        assertEquals(HttpStatus.NOT_FOUND, result.getStatusCode());
        assertNotNull(result.getBody());
        assertEquals("AUTH_002", result.getBody().getCode());
        assertEquals("User not found", result.getBody().getMessage());
    }
}
