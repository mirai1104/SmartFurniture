package com.smartfurniture.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "sales_orders", indexes = @Index(columnList = "placed_at"))
@lombok.Getter
public class SalesOrder {
    public enum Method { COD }
    private String buyer;
    private String recipient;
    private String phone;
    @Column(length = 500)
    private String deliveryAddress;
    private String productCode;
    private String productName;
    private String selectedColor;
    private String selectedSize;
    private String selectedPower;
    private Integer units;
    private Long subtotal;
    private Long total;
    private String voucher;
    @Enumerated(EnumType.STRING)
    private Method paymentMethod;
    private Boolean paid;

    protected SalesOrder() {}

    public SalesOrder(String buyer, String recipient, String phone, String address, Product product,
                      String color, String size, BigDecimal power, int units, long subtotal,
                      long total, String voucher, Method method, LocalDateTime now) {
        this.buyer = buyer;
        this.recipient = recipient.strip();
        this.phone = phone;
        deliveryAddress = address.strip();
        productCode = product.getCode();
        productName = product.getName();
        selectedColor = color;
        selectedSize = size;
        selectedPower = power == null ? null : power.toPlainString();
        this.units = units;
        this.subtotal = subtotal;
        this.total = total;
        this.voucher = voucher;
        paymentMethod = method;
        paid = total == 0;
        placedAt = now;
        status = Status.PENDING;
        amounts.put(product.roomNames().getFirst(), BigDecimal.valueOf(total));
    }

    public enum Status { PENDING, SUCCESS, CANCELLED, RETURNED }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Store business time in Asia/Ho_Chi_Minh.
    @Column(name = "placed_at", nullable = false)
    private LocalDateTime placedAt;

    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Status status;

    // Allocate each line's net amount once, even for multi-room products.
    @ElementCollection
    @CollectionTable(name = "sales_order_rooms", joinColumns = @JoinColumn(name = "order_id"))
    @MapKeyColumn(name = "room")
    @Column(name = "amount", nullable = false, precision = 19, scale = 0)
    private Map<String, BigDecimal> amounts = new HashMap<>();
}
