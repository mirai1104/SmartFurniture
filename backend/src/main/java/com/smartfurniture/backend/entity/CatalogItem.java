package com.smartfurniture.backend.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "catalog_items", uniqueConstraints = @UniqueConstraint(columnNames = {"kind", "name"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CatalogItem {
    public enum Kind { CATEGORY, ROOM }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private Kind kind;

    @Column(nullable = false, length = 120)
    private String name;

    public CatalogItem(Kind kind, String name) {
        this.kind = kind;
        this.name = name;
    }

    public void rename(String name) {
        this.name = name;
    }
}
