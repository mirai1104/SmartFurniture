package com.smartfurniture.backend.dto.product;

import com.smartfurniture.backend.entity.Product;
import com.smartfurniture.backend.entity.ProductColor;
import java.util.List;
import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id, String code, String name, String image, String category, String room, List<String> rooms,
        String brand, String description, String material, String origin, int quantity,
        BigDecimal price, int warrantyMonths, Product.Status status, Instant createdAt, Instant updatedAt,
        List<ProductColor> colors, List<String> sizes, List<BigDecimal> powers
) {
    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getCode(), p.getName(), p.getImage(), p.getCategory(),
                p.getRoom(), p.roomNames(), p.getBrand(), p.getDescription(), p.getMaterial(), p.getOrigin(),
                p.getQuantity(), p.getPrice(), p.getWarrantyMonths(), p.getStatus(),
                p.getCreatedAt(), p.getUpdatedAt(), List.copyOf(p.getColors()),
                List.copyOf(p.getSizes()), List.copyOf(p.getPowers()));
    }
}
