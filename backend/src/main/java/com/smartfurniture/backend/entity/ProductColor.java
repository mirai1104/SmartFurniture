package com.smartfurniture.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

@Embeddable
public record ProductColor(
        @NotBlank @Size(max = 120) @Column(nullable = false, length = 120) String name,
        @NotBlank @Size(max = 2048) @URL @Pattern(regexp = "https?://[^/\\s]+\\S*")
        @Column(nullable = false, length = 2048) String image
) {
    public ProductColor {
        if (name != null) name = name.strip();
        if (image != null) image = image.strip();
    }
}
