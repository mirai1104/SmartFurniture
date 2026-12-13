package com.smartfurniture.backend.service;

import com.smartfurniture.backend.dto.product.ProductRequest;
import com.smartfurniture.backend.dto.product.ProductResponse;
import com.smartfurniture.backend.dto.product.ShopProduct;
import com.smartfurniture.backend.dto.product.ShopProductDetail;
import com.smartfurniture.backend.entity.Product;
import com.smartfurniture.backend.entity.CatalogItem.Kind;
import com.smartfurniture.backend.entity.CatalogItem;
import com.smartfurniture.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import com.smartfurniture.backend.entity.ProductCodeCounter;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.Locale;
import java.text.Normalizer;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {
    private final ProductRepository products;
    private final CatalogService catalog;

    private final EntityManager em;

    private static String key(String value) {
        return Normalizer.normalize(value.strip(), Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }

    private List<CatalogItem> validate(ProductRequest request) {
        boolean lamp = Product.isLamp(request.category());
        boolean validOptions = lamp ? request.sizes().isEmpty() && !request.powers().isEmpty()
                : !request.sizes().isEmpty() && request.powers().isEmpty();
        if (!validOptions) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Đèn cần công suất, các loại sản phẩm khác cần kích thước.");
        }
        if (request.colors().stream().map(c -> key(c.name())).distinct().count() != request.colors().size()
                || request.sizes().stream().map(ProductService::key).distinct().count() != request.sizes().size()
                || request.powers().stream().map(BigDecimal::stripTrailingZeros).distinct().count() != request.powers().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Màu sắc, kích thước hoặc công suất bị trùng.");
        }
        catalog.requireSelection(Kind.CATEGORY, request.category());
        if (request.rooms().isEmpty() || request.rooms().stream().map(String::strip).distinct().count() != request.rooms().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chọn ít nhất một không gian và không chọn trùng.");
        }
        return request.rooms().stream().map(name -> catalog.requireSelection(Kind.ROOM, name)).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> list() {
        return products.findAll(Sort.by("id").descending()).stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ShopProduct> storefront() {
        return products.findByStatusOrderByIdDesc(Product.Status.ACTIVE).stream()
                .map(ShopProduct::from).toList();
    }

    @Transactional(readOnly = true)
    public ShopProductDetail storefrontDetail(String code) {
        return products.findByCodeAndStatus(code, Product.Status.ACTIVE)
                .map(ShopProductDetail::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm."));
    }

    public ProductResponse create(ProductRequest request) {
        var rooms = validate(request);
        // Lock the counter until commit, including when two requests create the first product.
        em.createNativeQuery("INSERT INTO product_code_counter (id, last_number) VALUES (1, 0) ON DUPLICATE KEY UPDATE id = 1")
                .executeUpdate();
        var counter = (ProductCodeCounter) em.createNativeQuery(
                "SELECT * FROM product_code_counter WHERE id = 1 FOR UPDATE", ProductCodeCounter.class)
                .getSingleResult();
        String code;
        do {
            code = counter.next();
        } while (products.existsByCode(code));
        return ProductResponse.from(products.saveAndFlush(new Product(code, request, rooms)));
    }

    public ProductResponse update(long id, ProductRequest request) {
        var rooms = validate(request);
        Product product = find(id);
        if (request.code() != null && !product.getCode().equals(request.code())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Không thể thay đổi mã sản phẩm.");
        }
        product.update(request, rooms);
        products.flush();
        return ProductResponse.from(product);
    }

    public ProductResponse hide(long id) {
        Product product = find(id);
        product.hide();
        products.flush();
        return ProductResponse.from(product);
    }

    public ProductResponse show(long id) {
        Product product = find(id);
        product.show();
        products.flush();
        return ProductResponse.from(product);
    }

    private Product find(long id) {
        return products.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm."));
    }
}
