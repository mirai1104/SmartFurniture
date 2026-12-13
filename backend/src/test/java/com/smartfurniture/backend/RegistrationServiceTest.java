package com.smartfurniture.backend;

import com.smartfurniture.backend.dto.auth.Registration.*;
import com.smartfurniture.backend.entity.User;
import com.smartfurniture.backend.exception.AuthException;
import com.smartfurniture.backend.repository.UserRepository;
import com.smartfurniture.backend.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.smartfurniture.backend.service.OtpMailService;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistrationServiceTest {
    private final UserRepository users = mock(UserRepository.class);
    private final JavaMailSender mail = mock(JavaMailSender.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final RegistrationService service = new RegistrationService(users, encoder,
            new OtpMailService(mail, "shop@example.com"));
    private final Identity identity = new Identity("test@example.com", "test");

    @Test
    void conflictPreventsDelivery() {
        when(users.existsByEmailOrUsername(identity.email(), identity.username())).thenReturn(true);
        AuthException error = assertThrows(AuthException.class, () -> service.requestOtp(identity));
        assertEquals(HttpStatus.CONFLICT, error.getStatus());
        verifyNoInteractions(mail);
    }

    @Test
    void requiresVerificationAndConsumesTokenOnce() {
        String email = identity.email();
        service.requestOtp(identity);
        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        var otp = Pattern.compile("[0-9]{6}").matcher(message.getValue().getText());
        assertTrue(otp.find());
        assertThrows(AuthException.class, () -> service.create(new Account(email, otp.group(), "pass", "pass")));
        assertThrows(AuthException.class, () -> service.verify(new Verification(email, "000000")));
        var verification = new Verification(email, otp.group());
        String token = service.verify(verification).registrationToken();
        assertThrows(AuthException.class, () -> service.verify(verification));
        assertThrows(AuthException.class, () -> service.create(new Account(email, token, "pass", "other")));
        var account = new Account(email, token, "pass", "pass");
        service.create(account);
        assertThrows(AuthException.class, () -> service.create(account));
        var saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        User user = saved.getValue();
        assertEquals(identity.username(), user.getUsername());
        assertEquals(User.Role.USER, user.getRole());
        assertEquals(User.AuthProvider.LOCAL, user.getAuthProvider());
        assertTrue(encoder.matches("pass", user.getPasswordHash()));
    }
}
