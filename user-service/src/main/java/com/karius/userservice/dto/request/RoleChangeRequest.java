package com.karius.userservice.dto.request;

import com.karius.userservice.enums.UserRole;
import com.karius.userservice.enums.RoleOperation;
import jakarta.validation.constraints.NotNull;

public record RoleChangeRequest(

        @NotNull
        UserRole role,

        @NotNull
        RoleOperation operation
) {
}