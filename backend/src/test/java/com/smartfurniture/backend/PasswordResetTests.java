package com.smartfurniture.backend;

import com.smartfurniture.backend.dto.auth.ResetPasswordRequest;
import com.smartfurniture.backend.entity.PasswordResetToken;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.repository.PasswordResetTokenRepository;
import com.smartfurniture.backend.repository.UserRepository;
import com.smartfurniture.backend.service.AuthService;
import com.smartfurniture.backend.dto.auth.ForgotPasswordRequest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.mockito.ArgumentCaptor;
import java.util.regex.Pattern;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PasswordResetTests {
    @MockitoBean JavaMailSender mail;
    @Autowired AuthService auth;
    @Autowired UserRepository users;
    @Autowired PasswordResetTokenRepository tokens;
    @Autowired BCryptPasswordEncoder encoder;
    @Autowired EntityManager entityManager;

    @Test
    void rejectsExpiredCode() {
        String email = UUID.randomUUID() + "@example.com";
        tokens.save(new PasswordResetToken(email, "123456", LocalDateTime.now().minusMinutes(1)));
        var request = new ResetPasswordRequest(email, "123456", "after-reset");
        var error = assertThrows(AuthException.class, () -> auth.resetPassword(request));
        assertEquals("Mã OTP không hợp lệ hoặc đã hết hạn", error.getMessage());
    }

    @Test
    void changesPasswordOnlyOnce() {
        String email = UUID.randomUUID() + "@example.com";
        users.save(new User("Test", email, encoder.encode("before"), User.Role.USER));
        auth.requestPasswordReset(new ForgotPasswordRequest(email));
        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        org.mockito.Mockito.verify(mail).send(message.capture());
        assertArrayEquals(new String[]{email}, message.getValue().getTo());
        var otp = Pattern.compile("[0-9]{6}").matcher(message.getValue().getText());
        assertTrue(otp.find());
        var request = new ResetPasswordRequest(email, otp.group(), "after-reset");
        assertEquals("Đặt lại mật khẩu thành công", auth.resetPassword(request).message());
        entityManager.flush();
        entityManager.clear();
        assertTrue(encoder.matches(request.newPassword(), users.findByEmail(email).orElseThrow().getPasswordHash()));
        assertThrows(AuthException.class, () -> auth.resetPassword(request));
    }
}
