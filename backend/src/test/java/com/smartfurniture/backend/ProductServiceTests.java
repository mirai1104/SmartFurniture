package com.smartfurniture.backend;

import com.smartfurniture.backend.dto.product.ProductRequest;
import com.smartfurniture.backend.entity.Product;
import com.smartfurniture.backend.service.ProductService;
import com.smartfurniture.backend.service.CatalogService;
import com.smartfurniture.backend.entity.CatalogItem.Kind;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;
import com.smartfurniture.backend.entity.ProductColor;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ProductServiceTests {
    private final ProductService service;
    private final EntityManager em;
    private final jakarta.validation.Validator validator;

    private final CatalogService catalog;
    private CatalogService.Item category;
    private CatalogService.Item room;

    @BeforeEach
    void setupCatalog() {
        category = catalog.create(Kind.CATEGORY, "Ghế " + UUID.randomUUID());
        room = catalog.create(Kind.ROOM, "Phòng ăn " + UUID.randomUUID());
    }

    @Test
    void catalogLifecycle() {
        for (var item : java.util.List.of(category, room)) {
            assertTrue(item.code().startsWith(item.kind() == Kind.CATEGORY ? "LSP" : "KG"));
            var renamed = catalog.update(item.kind(), item.id(), item.name() + " mới");
            assertEquals(item.code(), renamed.code());
            assertTrue(catalog.list().contains(renamed));
            catalog.delete(item.kind(), item.id());
            assertFalse(catalog.list().contains(renamed));
        }
    }

    @Test
    void renameUpdatesProductsAndDeletionIsBlocked() {
        var product = service.create(request(null, 1));
        var renamed = catalog.update(Kind.ROOM, room.id(), room.name() + " mới");
        em.clear();
        assertEquals(renamed.name(), em.find(Product.class, product.id()).getRoom());
        var error = assertThrows(ResponseStatusException.class, () -> catalog.delete(Kind.ROOM, room.id()));
        assertEquals(409, error.getStatusCode().value());
    }

    @Autowired
    ProductServiceTests(ProductService service, EntityManager em, CatalogService catalog,
                        jakarta.validation.Validator validator) {
        this.validator = validator;
        this.catalog = catalog;
        this.service = service;
        this.em = em;
    }

    private ProductRequest request(String code, int quantity) {
        return request(code, quantity, List.of(room.name()));
    }

    @Test
    void multipleRoomsSurviveRenameAndEdit() {
        var second = catalog.create(Kind.ROOM, "Phòng khách " + UUID.randomUUID());
        var created = service.create(request(null, 1, List.of(room.name(), second.name())));
        var renamed = catalog.update(Kind.ROOM, second.id(), second.name() + " mới");
        em.clear();
        assertEquals(List.of(room.name(), renamed.name()), em.find(Product.class, created.id()).roomNames());
        service.update(created.id(), request(created.code(), 1));
        em.clear();
        assertEquals(List.of(room.name()), em.find(Product.class, created.id()).roomNames());
        catalog.delete(Kind.ROOM, second.id());
    }

    @Test
    void cannotDeleteSecondaryRoom() {
        var second = catalog.create(Kind.ROOM, "Bếp " + UUID.randomUUID());
        service.create(request(null, 1, List.of(room.name(), second.name())));
        assertThrows(ResponseStatusException.class, () -> catalog.delete(Kind.ROOM, second.id()));
    }

    @Test
    void readsLegacyRoom() {
        var created = service.create(request(null, 1));
        em.createNativeQuery("delete from product_rooms where product_id = ?1")
                .setParameter(1, created.id()).executeUpdate();
        em.clear();
        assertEquals(List.of(room.name()), em.find(Product.class, created.id()).roomNames());
    }

    private ProductRequest request(String code, int quantity, List<String> rooms) {
        return new ProductRequest(code, "Ghế gỗ", List.of(
                new ProductColor("Nâu", "https://example.org/chair.jpg"),
                new ProductColor("Trắng", "https://example.org/white.jpg")),
                List.of("45 cm", "60 cm"), List.of(), category.name(),
                rooms, "Smart", "Ghế tựa", "Gỗ", "Việt Nam", quantity, BigDecimal.TEN, 12);
    }

    @Test
    void createUpdateAndHide() {
        var created = service.create(request(null, 2));
        String code = created.code();
        assertTrue(code.matches("SP[0-9]{6,}"));
        assertEquals(Product.Status.ACTIVE, created.status());
        // Simulate an earlier save even on servers with second-precision timestamps.
        em.createNativeQuery("UPDATE products SET updated_at = updated_at - INTERVAL 1 DAY WHERE id = ?1")
                .setParameter(1, created.id()).executeUpdate();
        em.clear();
        var previous = em.find(Product.class, created.id()).getUpdatedAt();
        service.update(created.id(), request(code, 3));
        em.clear();
        var updated = em.find(Product.class, created.id());
        assertEquals(3, updated.getQuantity());
        assertTrue(updated.getUpdatedAt().isAfter(previous));
        service.hide(created.id());
        em.clear();
        var hidden = service.list().stream().filter(p -> p.id().equals(created.id())).findFirst().orElseThrow();
        assertEquals(Product.Status.INACTIVE, hidden.status());
        assertEquals(code, hidden.code());
        assertEquals(created.colors(), hidden.colors());
        assertEquals(created.sizes(), hidden.sizes());
        assertEquals(hidden.colors().getFirst().image(), hidden.image());
        assertFalse(service.storefront().stream().anyMatch(p -> p.code().equals(code)));

        var restored = service.show(created.id());
        em.clear();
        assertEquals(Product.Status.ACTIVE, restored.status());
        assertEquals(hidden.quantity(), restored.quantity());
        assertTrue(service.storefront().stream().anyMatch(p -> p.code().equals(code)));
        assertEquals(Product.Status.ACTIVE, em.find(Product.class, created.id()).getStatus());
    }

    @Test
    void rejectsCodeChange() {
        var created = service.create(request(null, 2));
        var error = assertThrows(ResponseStatusException.class,
                () -> service.update(created.id(), request("changed", 1)));
        assertEquals(400, error.getStatusCode().value());
    }

    @Test
    void generatesDifferentCodes() {
        var input = request("manual", 1);
        var first = service.create(input);
        assertNotEquals("manual", first.code());
        assertNotEquals(first.code(), service.create(input).code());
    }

    private ProductRequest lamp(List<BigDecimal> powers) {
        return new ProductRequest(null, "Đèn đọc sách", request(null, 1).colors(), List.of(), powers,
                category.name(), List.of(room.name()), "Smart", "Đèn bàn", "Gỗ", "Việt Nam", 1, BigDecimal.TEN, 12);
    }

    @Test
    void lampPowersAndCategoryChange() {
        var original = service.create(request(null, 2));
        category = catalog.create(Kind.CATEGORY, "Đèn bàn " + UUID.randomUUID());
        service.update(original.id(), lamp(List.of(BigDecimal.TEN, new BigDecimal("12.5"))));
        em.clear();
        var saved = em.find(Product.class, original.id());
        assertTrue(saved.getSizes().isEmpty());
        assertEquals(2, saved.getPowers().size());
        assertEquals(12.5, saved.getPowers().getLast().doubleValue());
        assertThrows(ResponseStatusException.class,
                () -> catalog.update(Kind.CATEGORY, category.id(), "Bàn gỗ"));
    }

    @Test
    void rejectsDuplicateWatts() {
        category = catalog.create(Kind.CATEGORY, "Đèn " + UUID.randomUUID());
        assertThrows(ResponseStatusException.class,
                () -> service.create(lamp(List.of(BigDecimal.TEN, new BigDecimal("10.0")))));
    }

    @Test
    void validatesNestedColorsAndPower() {
        assertTrue(validator.validate(request(null, 1)).isEmpty());
        var invalid = new ProductRequest(null, "Đèn", List.of(new ProductColor("Trắng", "ftp://example.org/a")),
                List.of(), List.of(BigDecimal.ZERO), "Đèn", List.of(room.name()), "Smart",
                "Đèn bàn", "Gỗ", "Việt Nam", 1, BigDecimal.TEN, 12);
        var violations = validator.validate(invalid);
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().endsWith(".image")));
        assertTrue(violations.stream().anyMatch(v -> v.getPropertyPath().toString().startsWith("powers")));
    }

    @Test
    void rejectsRepeatedColors() {
        var input = new ProductRequest(null, "Ghế", List.of(
                new ProductColor("Nâu", "https://example.org/a"),
                new ProductColor(" nâu ", "https://example.org/b")),
                List.of("60 cm"), List.of(), category.name(), List.of(room.name()), "Smart",
                "Ghế tựa", "Gỗ", "Việt Nam", 1, BigDecimal.TEN, 12);
        assertThrows(ResponseStatusException.class, () -> service.create(input));
    }

    @Test
    void rejectsWrongAttributes() {
        assertThrows(ResponseStatusException.class, () -> service.create(lamp(List.of(BigDecimal.TEN))));
    }
}
