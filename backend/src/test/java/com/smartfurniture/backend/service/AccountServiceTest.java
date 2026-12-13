package com.smartfurniture.backend.service;

import com.smartfurniture.backend.dto.auth.Account.*;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final AccountService service = new AccountService(users, encoder);
    private final String email = "test@example.com";

    @Test
    void editAddressesForBothRoles() {
        for (User.Role role : User.Role.values()) {
            User user = new User("An", email, "hash", role);
            when(users.findByEmail(email)).thenReturn(Optional.of(user));
            service.update(email, new Update(" An Nguyễn ", "0901234567", List.of(" Huế ", "Hà Nội")));
            assertEquals(new Profile("An Nguyễn", "0901234567", List.of("Huế", "Hà Nội"), true), service.get(email));
            service.update(email, new Update("An", "", List.of("Đà Nẵng")));
            assertEquals(List.of("Đà Nẵng"), service.get(email).addresses());
            service.update(email, new Update("An", "", List.of()));
            assertTrue(service.get(email).addresses().isEmpty());
        }
    }

    @Test
    void passwordRequiresBothChecks() {
        String hash = encoder.encode("oldPass");
        User user = new User("An", email, hash, User.Role.USER);
        when(users.findByEmail(email)).thenReturn(Optional.of(user));
        assertThrows(AuthException.class, () -> service.changePassword(email, new Password("wrong", "newPass", "newPass")));
        assertThrows(AuthException.class, () -> service.changePassword(email, new Password("oldPass", "newPass", "typo")));
        assertEquals(hash, user.getPasswordHash());
        service.changePassword(email, new Password("oldPass", "newPass", "newPass"));
        assertTrue(encoder.matches("newPass", user.getPasswordHash()));
    }
}
