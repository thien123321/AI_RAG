package com.cloneai.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 8, max = 120) String password,
            @NotBlank @Size(max = 255) String fullName
    ) {
    }

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {
    }

    public record AuthResponse(
            String accessToken,
            MeResponse user
    ) {
    }

    public record MeResponse(
            java.util.UUID id,
            String email,
            String fullName
    ) {
    }
}

