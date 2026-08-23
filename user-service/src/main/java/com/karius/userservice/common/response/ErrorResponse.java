package com.karius.userservice.common.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ErrorResponse {

    private String code;

    private String message;

    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
}