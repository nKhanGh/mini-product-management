package com.karius.authservice.dto.request;

import com.karius.authservice.enums.RoleOperation;
import com.karius.authservice.enums.UserRole;
import jakarta.validation.constraints.NotNull;

public record RoleChangeRequest(

        @NotNull
        UserRole role,

        @NotNull
        RoleOperation operation
) {
}
