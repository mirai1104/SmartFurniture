package com.smartfurniture.backend;

import com.smartfurniture.backend.dto.auth.LoginRequest;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.repository.UserRepository;
import com.smartfurniture.backend.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OwnerAccessTests {
    private final MockMvc mvc;
    private final AuthService auth;
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Autowired
    OwnerAccessTests(MockMvc mvc, AuthService auth, UserRepository users, PasswordEncoder encoder) {
        this.mvc = mvc;
        this.auth = auth;
        this.users = users;
        this.encoder = encoder;
    }

    @Test
    void adminCanOpenBothManagementPagesAfterLogin() throws Exception {
        String email = UUID.randomUUID() + "@example.org";
        String password = UUID.randomUUID().toString();
        users.saveAndFlush(new User("Test Admin", email, encoder.encode(password), User.Role.ADMIN));
        var session = auth.login(new LoginRequest(email, password));
        for (String endpoint : new String[]{"/api/v1/products", "/api/v1/catalog"}) {
            mvc.perform(get(endpoint).header("Authorization", "Bearer " + session.accessToken()))
                    .andExpect(status().isOk());
        }
    }
}
