package com.karius.userservice.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

        @Size(max = 100)
        String name,

        @Size(max = 500)
        String avatar
) {
}