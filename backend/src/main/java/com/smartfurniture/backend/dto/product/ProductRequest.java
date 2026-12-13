package com.smartfurniture.backend.dto.product;

import com.smartfurniture.backend.entity.ProductColor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.math.BigDecimal;

public record ProductRequest(
        @Size(max = 64) String code,
        @NotBlank @Size(max = 255) String name,
        @NotEmpty List<@NotNull @Valid ProductColor> colors,
        @NotNull List<@NotBlank @Size(max = 120) String> sizes,
        @NotNull List<@NotNull @Positive @Digits(integer = 8, fraction = 3) BigDecimal> powers,
        @NotBlank @Size(max = 120) String category,
        @NotEmpty List<@NotBlank @Size(max = 120) String> rooms,
        @NotBlank @Size(max = 120) String brand,
        @NotBlank @Size(max = 4000) String description,
        @NotBlank @Size(max = 255) String material,
        @NotBlank @Size(max = 120) String origin,
        @NotNull @PositiveOrZero Integer quantity,
        @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal price,
        @NotNull @PositiveOrZero Integer warrantyMonths
) {
    public ProductRequest {
        if (code != null) code = code.strip();
    }
}
