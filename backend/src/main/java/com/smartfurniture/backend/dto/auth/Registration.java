package com.smartfurniture.backend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

public final class Registration {
    private Registration() {}

    public record Identity(@NotBlank @Email @Size(max = 255) String email,
                           @NotBlank @Size(max = 255) String username) {
        public Identity {
            email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
            username = username == null ? null : username.strip();
        }
    }

    public record Verification(@NotBlank @Email String email,
                               @NotBlank @Pattern(regexp = "[0-9]{6}") String otpCode) {}

    public record Verified(String registrationToken) {}

    public record Account(@NotBlank @Email String email, @NotBlank String registrationToken,
                          @NotBlank String password, @NotBlank String confirmPassword) {}
}
