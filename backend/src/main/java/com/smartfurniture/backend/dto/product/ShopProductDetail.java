package com.smartfurniture.backend.dto.product;

import com.smartfurniture.backend.entity.Product;
import com.smartfurniture.backend.entity.ProductColor;
import java.math.BigDecimal;
import java.util.List;

public record ShopProductDetail(
        ShopProduct product, String description, String material, String origin,
        boolean inStock, int quantity, int warrantyMonths, List<ProductColor> colors,
        List<String> sizes, List<BigDecimal> powers
) {
    public static ShopProductDetail from(Product p) {
        return new ShopProductDetail(ShopProduct.from(p), p.getDescription(), p.getMaterial(),
                p.getOrigin(), p.getQuantity() > 0, p.getQuantity(), p.getWarrantyMonths(), List.copyOf(p.getColors()),
                List.copyOf(p.getSizes()), List.copyOf(p.getPowers()));
    }
}
