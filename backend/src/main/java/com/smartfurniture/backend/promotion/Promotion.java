package com.smartfurniture.backend.promotion;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "promotions")
class Promotion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, unique = true, length = 32)
    String code;

    @Column(nullable = false, length = 120)
    String name;

    int discountPercent;
    long minimumOrder;
    int usageLimit;
    int usedCount;

    @Column(nullable = false)
    LocalDate startsOn;
    @Column(nullable = false)
    LocalDate expiresOn;

    boolean available(LocalDate today) {
        return !today.isBefore(startsOn) && !today.isAfter(expiresOn) && usedCount < usageLimit;
    }
}
