package com.smartfurniture.backend.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;

@Entity
@Table(name = "product_code_counter")
public class ProductCodeCounter {
    @Id
    private int id;
    private long lastNumber;

    public String next() {
        return String.format(Locale.ROOT, "SP%06d", ++lastNumber);
    }
}
