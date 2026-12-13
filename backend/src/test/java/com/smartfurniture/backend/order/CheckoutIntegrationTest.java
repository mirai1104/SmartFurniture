package com.smartfurniture.backend.order;

import com.smartfurniture.backend.dto.auth.LoginRequest;
import com.smartfurniture.backend.dto.product.ProductRequest;
import com.smartfurniture.backend.entity.*;
import com.smartfurniture.backend.repository.UserRepository;
import com.smartfurniture.backend.service.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CheckoutIntegrationTest {
    @Test
    void checkout(@Autowired MockMvc mvc, @Autowired UserRepository users, @Autowired PasswordEncoder encoder,
                  @Autowired AuthService auth, @Autowired CatalogService catalog, @Autowired ProductService products,
                  @Autowired EntityManager db, @Autowired com.smartfurniture.backend.promotion.PromotionService promotions) throws Exception {
        var today = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        String voucher = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        promotions.save(null, new com.smartfurniture.backend.promotion.PromotionService.Input(
                voucher, "Test", 10, 100000, 1, today, today.plusDays(1)));
        String email = UUID.randomUUID() + "@example.org";
        String password = UUID.randomUUID().toString();
        users.saveAndFlush(new User("Test", email, encoder.encode(password), User.Role.USER));
        String authorization = "Bearer " + auth.login(new LoginRequest(email, password)).accessToken();
        var category = catalog.create(CatalogItem.Kind.CATEGORY, "Ghế " + UUID.randomUUID());
        var room = catalog.create(CatalogItem.Kind.ROOM, "Phòng ăn " + UUID.randomUUID());
        var product = products.create(new ProductRequest(null, "Ghế gỗ",
                List.of(new ProductColor("Nâu", "https://example.org/chair.jpg")),
                List.of("45 cm"), List.of(), category.name(), List.of(room.name()), "Smart", "Ghế tựa",
                "Gỗ", "Việt Nam", 2, BigDecimal.valueOf(50000), 12));
        products.show(product.id());
        db.flush();
        db.clear();
        mvc.perform(get("/api/v1/account").header("Authorization", authorization)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/orders/quote").param("code", product.code()).param("quantity", "2")
                .header("Authorization", authorization)).andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotal").value(100000));
        mvc.perform(post("/api/v1/orders").header("Authorization", authorization).contentType("application/json")
                .content("""
                        {"code":"%s","quantity":2,"color":"Nâu","size":"45 cm","recipient":"An",
                        "phone":"0900000000","address":"Hà Nội","method":"COD","voucher":"%s","total":90000}
                        """.formatted(product.code(), voucher))).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber()).andExpect(jsonPath("$.total").value(90000));
        db.flush();
    }
}
