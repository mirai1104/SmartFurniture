package com.smartfurniture.backend.service;

import com.smartfurniture.backend.dto.auth.Account.*;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AccountService {
    private final UserRepository users;
    private final BCryptPasswordEncoder encoder;

    private User find(String email) {
        return users.findByEmail(email).orElseThrow(() ->
                new AuthException(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập lại."));
    }

    private Profile profile(User user) {
        return new Profile(user.getFullName(), user.getPhone(), List.copyOf(user.getAddresses()),
                user.getPasswordHash() != null);
    }

    @Transactional(readOnly = true)
    public Profile get(String email) {
        return profile(find(email));
    }

    public Profile update(String email, Update data) {
        User user = find(email);
        user.updateProfile(data.fullName().strip(), data.phone(),
                data.addresses().stream().map(String::strip).toList());
        return profile(user);
    }

    public void changePassword(String email, Password data) {
        if (!data.newPassword().equals(data.confirmPassword())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Mật khẩu nhập lại không khớp.");
        }
        if (data.newPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Mật khẩu mới vượt quá 72 byte.");
        }
        User user = find(email);
        if (user.getPasswordHash() == null || data.currentPassword().getBytes(StandardCharsets.UTF_8).length > 72
                || !encoder.matches(data.currentPassword(), user.getPasswordHash())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Mật khẩu hiện tại không đúng.");
        }
        user.changePasswordHash(encoder.encode(data.newPassword()));
    }
}
