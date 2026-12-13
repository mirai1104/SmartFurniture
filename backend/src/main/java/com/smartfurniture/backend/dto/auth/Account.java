package com.smartfurniture.backend.dto.auth;

import jakarta.validation.constraints.*;
import java.util.List;

public final class Account {
    private Account() {}

    public record Profile(String fullName, String phone, List<String> addresses, boolean hasPassword) {}

    public record Update(@NotBlank @Size(max = 255) String fullName,
                         @NotNull @Pattern(regexp = "(?:[+]?[0-9]{9,15})?") String phone,
                         @NotNull List<@NotBlank @Size(max = 500) String> addresses) {}

    public record Password(@NotBlank String currentPassword,
                           @NotBlank @Size(min = 6) String newPassword,
                           @NotBlank String confirmPassword) {}
}
