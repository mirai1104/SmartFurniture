package com.smartfurniture.backend.dto.product;

import com.smartfurniture.backend.entity.Product;
import java.math.BigDecimal;
import java.util.List;

public record ShopProduct(String code, String name, String image, String category,
                          List<String> rooms, String brand, BigDecimal price) {
    public static ShopProduct from(Product product) {
        return new ShopProduct(product.getCode(), product.getName(), product.getImage(),
                product.getCategory(), product.roomNames(), product.getBrand(), product.getPrice());
    }
}
