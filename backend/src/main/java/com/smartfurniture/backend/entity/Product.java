package com.smartfurniture.backend.entity;

import com.smartfurniture.backend.dto.product.ProductRequest;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "products")
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {
    public enum Status { ACTIVE, INACTIVE }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false, length = 64)
    private String code;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false, length = 2048)
    private String image;
    @Column(nullable = false)
    private String category;
    @Column(nullable = false)
    private String room;

    @ManyToMany @BatchSize(size = 50)
    @JoinTable(name = "product_rooms", joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "room_id"))
    @OrderColumn(name = "position_index")
    private List<CatalogItem> rooms = new ArrayList<>();

    public List<String> roomNames() {
        // Products saved before multi-room support only have the original column.
        return rooms.isEmpty() ? List.of(room) : rooms.stream().map(CatalogItem::getName).toList();
    }

    @Column(nullable = false)
    private String brand;
    @Column(nullable = false, length = 4000)
    private String description;
    @Column(nullable = false)
    private String material;
    @Column(nullable = false)
    private String origin;
    private int quantity;

    public void adjustStock(int delta) {
        quantity = Math.addExact(quantity, delta);
    }
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal price;
    private int warrantyMonths;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;
    @CreationTimestamp @Column(updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    private Instant updatedAt;

    @ElementCollection @BatchSize(size = 50)
    @CollectionTable(name = "product_colors", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position_index")
    private List<ProductColor> colors = new ArrayList<>();

    @ElementCollection @BatchSize(size = 50)
    @CollectionTable(name = "product_sizes", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position_index")
    @Column(name = "size_label", nullable = false, length = 120)
    private List<String> sizes = new ArrayList<>();

    @ElementCollection @BatchSize(size = 50)
    @CollectionTable(name = "product_powers", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position_index")
    @Column(name = "watts", nullable = false, precision = 11, scale = 3)
    private List<BigDecimal> powers = new ArrayList<>();

    public static boolean isLamp(String category) {
        String name = category.strip().toLowerCase(java.util.Locale.ROOT);
        return name.equals("đèn") || name.startsWith("đèn ");
    }

    public Product(String code, ProductRequest request, List<CatalogItem> selectedRooms) {
        this.code = code;
        update(request, selectedRooms);
    }

    public void update(ProductRequest request, List<CatalogItem> selectedRooms) {
        name = request.name().strip();
        colors.clear();
        colors.addAll(request.colors());
        image = colors.getFirst().image();
        sizes.clear();
        request.sizes().stream().map(String::strip).forEach(sizes::add);
        powers.clear();
        powers.addAll(request.powers());
        updatedAt = Instant.now();
        category = request.category().strip();
        rooms.clear();
        rooms.addAll(selectedRooms);
        room = rooms.getFirst().getName();
        brand = request.brand().strip();
        description = request.description().strip();
        material = request.material().strip();
        origin = request.origin().strip();
        quantity = request.quantity();
        price = request.price();
        warrantyMonths = request.warrantyMonths();
    }

    public void show() {
        status = Status.ACTIVE;
    }

    public void hide() {
        status = Status.INACTIVE;
    }
}
